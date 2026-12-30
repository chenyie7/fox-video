package com.chenyie7.fox.service.file.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.storage.StorageException;
import com.chenyie7.fox.framework.storage.StorageObjectInfo;
import com.chenyie7.fox.framework.storage.StoragePart;
import com.chenyie7.fox.framework.storage.StorageService;
import com.chenyie7.fox.framework.validation.ResourcePathValidator;
import com.chenyie7.fox.service.file.config.FileUploadProperties;
import com.chenyie7.fox.service.file.constant.FileUploadStatus;
import com.chenyie7.fox.service.file.dto.CompletePartRequest;
import com.chenyie7.fox.service.file.dto.CompleteUploadRequest;
import com.chenyie7.fox.service.file.dto.InitUploadRequest;
import com.chenyie7.fox.service.file.dto.SignPartsRequest;
import com.chenyie7.fox.service.file.entity.FileUploadTask;
import com.chenyie7.fox.service.file.exception.FileErrorCodeEnum;
import com.chenyie7.fox.service.file.mapper.FileUploadTaskMapper;
import com.chenyie7.fox.service.file.vo.CompleteUploadVO;
import com.chenyie7.fox.service.file.vo.InitUploadVO;
import com.chenyie7.fox.service.file.vo.SignedPartVO;
import com.chenyie7.fox.service.file.vo.SignPartsVO;
import com.chenyie7.fox.service.file.vo.UploadedPartVO;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 文件分片上传服务实现：客户端拿预签名地址直传对象存储，
 * 后端只维护上传任务与状态流转。
 * <p>
 * 对外使用业务编号 {@code fileNo}，不向用户端暴露数据库主键；
 * 状态更新使用乐观锁版本号。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadServiceImpl implements FileUploadService {

    private static final long PART_SIZE_UNIT = 1024L * 1024L;

    private static final int TYPE_DETECT_PREFIX_BYTES = 64 * 1024;

    private static final int MAX_FILE_NAME_LENGTH = 255;

    private static final int FIRST_PART_NUMBER = 1;

    private static final int DEFAULT_TARGET_PART_COUNT = 1000;

    private static final int DEFAULT_MAX_PARTS_PER_REQUEST = 1000;

    private static final int MAX_OPTIMISTIC_LOCK_ATTEMPTS = 3;

    private static final String NO_SUCH_UPLOAD = "NoSuchUpload";

    private final FileUploadTaskMapper taskMapper;

    private final StorageService storageService;

    private final FileTypeDetector fileTypeDetector;

    private final FileUploadProperties properties;

    private final SnowflakeId snowflakeId;

    private final FileNoGenerator fileNoGenerator;

    private final Clock clock;

    @Override
    public InitUploadVO initUpload(Long userId, InitUploadRequest request) {
        Objects.requireNonNull(request, "request 不能为空");
        LocalDateTime now = LocalDateTime.now(clock);
        String scene = normalizeScene(request.getScene());
        FileUploadProperties.ScenePolicy policy = findScenePolicy(scene);
        if (policy == null) {
            throw new BizException(FileErrorCodeEnum.SCENE_NOT_SUPPORTED);
        }
        String fileName = extractBaseName(request.getFileName());
        String extension = extractExtension(fileName);
        if (!containsIgnoreCase(policy.getExtensions(), extension)) {
            throw new BizException(FileErrorCodeEnum.EXTENSION_NOT_ALLOWED);
        }
        String contentType = resolveCanonicalContentType(extension);
        if (contentType == null) {
            throw new BizException(FileErrorCodeEnum.EXTENSION_NOT_ALLOWED);
        }
        long size = request.getSize() == null ? 0L : request.getSize();
        if (size <= 0) {
            throw new BizException(FileErrorCodeEnum.FILE_SIZE_INVALID);
        }
        if (policy.getMaxSize() != null && size > policy.getMaxSize().toBytes()) {
            throw new BizException(FileErrorCodeEnum.FILE_TOO_LARGE);
        }
        long partSize = calculatePartSize(size);
        int partCount = calculatePartCount(size, partSize);
        long taskId = snowflakeId.generate();
        String fileNo = fileNoGenerator.generate();
        String storagePath = buildStoragePath(scene, now, fileNo, extension);

        String uploadId;
        try {
            uploadId = storageService.createMultipartUpload(storagePath, contentType);
        } catch (StorageException e) {
            log.warn("创建分片上传失败, scene={}, fileSize={}", scene, size, e);
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }

        FileUploadTask task = new FileUploadTask();
        task.setId(taskId);
        task.setFileNo(fileNo);
        task.setUserId(userId);
        task.setScene(scene);
        task.setFileName(fileName);
        task.setContentType(contentType);
        task.setFileSize(size);
        task.setStoragePath(storagePath);
        task.setUploadId(uploadId);
        task.setPartSize(partSize);
        task.setPartCount(partCount);
        task.setStatus(FileUploadStatus.UPLOADING);
        task.setExpireTime(now.plus(properties.getTaskExpire()));
        task.setVersion(0);
        try {
            taskMapper.insert(task);
        } catch (RuntimeException e) {
            abortMultipartQuietly(storagePath, uploadId);
            throw e;
        }

        InitUploadVO vo = new InitUploadVO();
        vo.setFileNo(fileNo);
        vo.setPartSize(partSize);
        vo.setPartCount(partCount);
        return vo;
    }

    @Override
    public SignPartsVO signParts(Long userId, SignPartsRequest request) {
        Objects.requireNonNull(request, "request 不能为空");
        FileUploadTask task = requireUploadableTask(userId, request.getFileNo());
        List<Integer> partNumbers = request.getPartNumbers();
        validateRequestedPartNumbers(partNumbers, task.getPartCount());
        Duration signExpire = properties.getSignExpire();
        List<SignedPartVO> signedParts = new ArrayList<>(partNumbers.size());
        try {
            for (Integer partNumber : partNumbers) {
                String uploadUrl = storageService.presignUploadPart(
                        task.getStoragePath(), task.getUploadId(), partNumber, signExpire);
                SignedPartVO signedPart = new SignedPartVO();
                signedPart.setPartNumber(partNumber);
                signedPart.setUploadUrl(uploadUrl);
                signedParts.add(signedPart);
            }
        } catch (StorageException e) {
            log.warn("生成分片上传地址失败, fileNo={}", task.getFileNo(), e);
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }
        SignPartsVO vo = new SignPartsVO();
        vo.setParts(signedParts);
        vo.setExpiresInSeconds(signExpire.getSeconds());
        return vo;
    }

    @Override
    public List<UploadedPartVO> listParts(Long userId, String fileNo) {
        FileUploadTask task = requireUploadableTask(userId, fileNo);
        List<StoragePart> storageParts;
        try {
            storageParts = storageService.listParts(task.getStoragePath(), task.getUploadId());
        } catch (StorageException e) {
            log.warn("查询已上传分片失败, fileNo={}", task.getFileNo(), e);
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }
        List<StoragePart> sourceParts = storageParts == null ? Collections.emptyList() : storageParts;
        List<StoragePart> sortedParts = new ArrayList<>(sourceParts);
        sortedParts.sort(Comparator.comparingInt(StoragePart::getPartNumber));
        List<UploadedPartVO> result = new ArrayList<>(sortedParts.size());
        for (StoragePart storagePart : sortedParts) {
            UploadedPartVO part = new UploadedPartVO();
            part.setPartNumber(storagePart.getPartNumber());
            part.setEtag(storagePart.getEtag());
            part.setSize(storagePart.getSize() == null ? 0L : storagePart.getSize());
            result.add(part);
        }
        return result;
    }

    @Override
    public CompleteUploadVO completeUpload(Long userId, CompleteUploadRequest request) {
        Objects.requireNonNull(request, "request 不能为空");
        FileUploadTask task = requireOwnedTask(userId, request.getFileNo());
        Integer status = task.getStatus();
        if (status != null && status == FileUploadStatus.COMPLETED) {
            return buildCompleteResult(task);
        }
        if (status == null) {
            throw new BizException(FileErrorCodeEnum.TASK_STATUS_INVALID);
        }
        if (status == FileUploadStatus.CANCELLED) {
            throw new BizException(FileErrorCodeEnum.TASK_CANCELLED);
        }
        if (status == FileUploadStatus.FAILED) {
            throw new BizException(FileErrorCodeEnum.TASK_FAILED);
        }
        if (status != FileUploadStatus.UPLOADING) {
            throw new BizException(FileErrorCodeEnum.TASK_STATUS_INVALID);
        }
        if (isExpired(task, LocalDateTime.now(clock))) {
            throw new BizException(FileErrorCodeEnum.TASK_EXPIRED);
        }

        Map<Integer, String> submittedParts = validateCompleteParts(request.getParts(), task.getPartCount());
        List<StoragePart> uploadedParts = loadActualParts(task);
        Map<Integer, StoragePart> actualParts = new HashMap<>(uploadedParts.size() + 1);
        for (StoragePart actualPart : uploadedParts) {
            actualParts.put(actualPart.getPartNumber(), actualPart);
        }
        Integer partCount = task.getPartCount();
        int totalParts = partCount == null ? 0 : partCount;
        List<StoragePart> partsToComplete = new ArrayList<>(totalParts);
        for (int partNumber = FIRST_PART_NUMBER; partNumber <= totalParts; partNumber++) {
            StoragePart actualPart = actualParts.get(partNumber);
            if (actualPart == null) {
                throw new BizException(FileErrorCodeEnum.PARTS_INCOMPLETE,
                        "分片 " + partNumber + " 尚未上传");
            }
            String submittedEtag = submittedParts.get(partNumber);
            if (!normalizeEtag(submittedEtag).equalsIgnoreCase(normalizeEtag(actualPart.getEtag()))) {
                throw new BizException(FileErrorCodeEnum.PART_ETAG_MISMATCH,
                        "分片 " + partNumber + " 的 ETag 不匹配");
            }
            partsToComplete.add(actualPart);
        }

        try {
            storageService.completeMultipartUpload(task.getStoragePath(), task.getUploadId(), partsToComplete);
        } catch (StorageException e) {
            return resolveCompleteStorageFailure(task, e);
        }

        StorageObjectInfo objectInfo;
        try {
            objectInfo = storageService.statObject(task.getStoragePath());
        } catch (StorageException e) {
            log.warn("合并后查询对象信息失败, fileNo={}", task.getFileNo(), e);
            markFailed(task);
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }
        if (objectInfo == null || objectInfo.getSize() == null || task.getFileSize() == null
                || objectInfo.getSize().longValue() != task.getFileSize().longValue()) {
            markFailed(task);
            throw new BizException(FileErrorCodeEnum.FILE_SIZE_MISMATCH);
        }
        byte[] prefix;
        try {
            prefix = storageService.readObjectPrefix(task.getStoragePath(), TYPE_DETECT_PREFIX_BYTES);
        } catch (StorageException e) {
            log.warn("合并后读取对象内容失败, fileNo={}", task.getFileNo(), e);
            markFailed(task);
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }
        String extension = extractExtension(task.getFileName());
        String detectedContentType = normalizeContentType(fileTypeDetector.detect(prefix));
        List<String> allowedContentTypes = findAllowedContentTypes(extension);
        if (!containsIgnoreCase(allowedContentTypes, detectedContentType)) {
            log.warn("文件实际类型与扩展名不匹配, fileNo={}, extension={}, detectedContentType={}",
                    task.getFileNo(), extension, detectedContentType);
            markFailed(task);
            throw new BizException(FileErrorCodeEnum.CONTENT_TYPE_MISMATCH);
        }

        if (!transitionStatus(task, FileUploadStatus.UPLOADING, FileUploadStatus.COMPLETED)) {
            return resolveCompleteConflict(task);
        }
        task.setStatus(FileUploadStatus.COMPLETED);
        return buildCompleteResult(task);
    }

    @Override
    public void abortUpload(Long userId, String fileNo) {
        FileUploadTask task = requireOwnedTask(userId, fileNo);
        Integer status = task.getStatus();
        if (status != null && status == FileUploadStatus.CANCELLED) {
            return;
        }
        if (status == null) {
            throw new BizException(FileErrorCodeEnum.TASK_STATUS_INVALID);
        }
        if (status == FileUploadStatus.COMPLETED) {
            throw new BizException(FileErrorCodeEnum.TASK_COMPLETED);
        }
        if (status == FileUploadStatus.FAILED) {
            throw new BizException(FileErrorCodeEnum.TASK_FAILED);
        }
        if (status != FileUploadStatus.UPLOADING) {
            throw new BizException(FileErrorCodeEnum.TASK_STATUS_INVALID);
        }
        try {
            storageService.abortMultipartUpload(task.getStoragePath(), task.getUploadId());
        } catch (StorageException e) {
            if (!e.isErrorCode(NO_SUCH_UPLOAD)) {
                log.warn("取消分片上传失败, fileNo={}", task.getFileNo(), e);
                throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
            }
        }
        if (!transitionStatus(task, FileUploadStatus.UPLOADING, FileUploadStatus.CANCELLED)) {
            resolveAbortConflict(task);
        }
    }

    private FileUploadTask requireUploadableTask(Long userId, String fileNo) {
        FileUploadTask task = requireOwnedTask(userId, fileNo);
        Integer status = task.getStatus();
        if (status == null) {
            throw new BizException(FileErrorCodeEnum.TASK_STATUS_INVALID);
        }
        if (status == FileUploadStatus.COMPLETED) {
            throw new BizException(FileErrorCodeEnum.TASK_COMPLETED);
        }
        if (status == FileUploadStatus.CANCELLED) {
            throw new BizException(FileErrorCodeEnum.TASK_CANCELLED);
        }
        if (status == FileUploadStatus.FAILED) {
            throw new BizException(FileErrorCodeEnum.TASK_FAILED);
        }
        if (status != FileUploadStatus.UPLOADING) {
            throw new BizException(FileErrorCodeEnum.TASK_STATUS_INVALID);
        }
        if (isExpired(task, LocalDateTime.now(clock))) {
            throw new BizException(FileErrorCodeEnum.TASK_EXPIRED);
        }
        return task;
    }

    private FileUploadTask requireOwnedTask(Long userId, String fileNo) {
        if (!StringUtils.hasText(fileNo)) {
            throw new BizException(FileErrorCodeEnum.TASK_NOT_FOUND);
        }
        FileUploadTask task = taskMapper.selectByFileNo(fileNo.trim());
        if (task == null) {
            throw new BizException(FileErrorCodeEnum.TASK_NOT_FOUND);
        }
        if (!Objects.equals(task.getUserId(), userId)) {
            throw new BizException(FileErrorCodeEnum.TASK_FORBIDDEN);
        }
        return task;
    }

    private boolean isExpired(FileUploadTask task, LocalDateTime now) {
        LocalDateTime expireTime = task.getExpireTime();
        return expireTime == null || now.isAfter(expireTime) || now.isEqual(expireTime);
    }

    private void validateRequestedPartNumbers(List<Integer> partNumbers, Integer partCount) {
        if (partNumbers == null || partNumbers.isEmpty()) {
            throw new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER, "分片号列表不能为空");
        }
        int maxParts = maxPartsPerRequest();
        if (partNumbers.size() > maxParts) {
            throw new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER,
                    "单次最多签名 " + maxParts + " 个分片");
        }
        int totalParts = partCount == null ? 0 : partCount;
        Set<Integer> seen = new HashSet<>(partNumbers.size());
        for (Integer partNumber : partNumbers) {
            if (partNumber == null || partNumber < FIRST_PART_NUMBER || partNumber > totalParts) {
                throw new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER);
            }
            if (!seen.add(partNumber)) {
                throw new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER, "分片号不能重复");
            }
        }
    }

    private Map<Integer, String> validateCompleteParts(List<CompletePartRequest> parts, Integer partCount) {
        if (parts == null || parts.isEmpty()) {
            throw new BizException(FileErrorCodeEnum.PARTS_INCOMPLETE, "合并请求缺少分片");
        }
        int maxParts = maxPartsPerRequest();
        if (parts.size() > maxParts) {
            throw new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER,
                    "单次最多提交 " + maxParts + " 个分片");
        }
        int totalParts = partCount == null ? 0 : partCount;
        Map<Integer, String> submitted = new LinkedHashMap<>(parts.size() * 2);
        for (CompletePartRequest part : parts) {
            if (part == null || part.getPartNumber() == null) {
                throw new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER, "分片号不能为空");
            }
            int partNumber = part.getPartNumber();
            if (partNumber < FIRST_PART_NUMBER || partNumber > totalParts) {
                throw new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER);
            }
            if (submitted.containsKey(partNumber)) {
                throw new BizException(FileErrorCodeEnum.INVALID_PART_NUMBER, "分片号不能重复");
            }
            String etag = part.getEtag();
            if (!StringUtils.hasText(etag)) {
                throw new BizException(FileErrorCodeEnum.PART_ETAG_MISMATCH, "分片 ETag 不能为空");
            }
            submitted.put(partNumber, etag);
        }
        if (submitted.size() != totalParts) {
            StringBuilder missing = new StringBuilder(totalParts * 2);
            for (int partNumber = FIRST_PART_NUMBER; partNumber <= totalParts; partNumber++) {
                if (!submitted.containsKey(partNumber)) {
                    if (missing.length() > 0) {
                        missing.append(",");
                    }
                    missing.append(partNumber);
                }
            }
            throw new BizException(FileErrorCodeEnum.PARTS_INCOMPLETE,
                    "缺少分片: " + missing);
        }
        return submitted;
    }

    private List<StoragePart> loadActualParts(FileUploadTask task) {
        try {
            List<StoragePart> actualParts = storageService.listParts(task.getStoragePath(), task.getUploadId());
            return actualParts == null ? Collections.emptyList() : actualParts;
        } catch (StorageException e) {
            if (e.isErrorCode(NO_SUCH_UPLOAD)) {
                throw new BizException(FileErrorCodeEnum.PARTS_INCOMPLETE, "上传会话不存在或已失效");
            }
            log.warn("查询已上传分片失败, fileNo={}", task.getFileNo(), e);
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }
    }

    private CompleteUploadVO buildCompleteResult(FileUploadTask task) {
        String resourcePath = buildResourcePath(task);
        String accessUrl;
        try {
            accessUrl = storageService.presignGetUrl(task.getStoragePath(), properties.getAccessUrlExpire());
        } catch (StorageException e) {
            log.warn("生成临时访问地址失败, fileNo={}", task.getFileNo(), e);
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }
        CompleteUploadVO vo = new CompleteUploadVO();
        vo.setFileNo(task.getFileNo());
        vo.setResourcePath(resourcePath);
        vo.setAccessUrl(accessUrl);
        return vo;
    }

    private String buildResourcePath(FileUploadTask task) {
        String storagePath = task.getStoragePath();
        if (!StringUtils.hasText(storagePath)) {
            log.warn("上传任务存储路径为空, fileNo={}", task.getFileNo());
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }
        String resourcePath = "/" + storagePath;
        if (!ResourcePathValidator.isValid(resourcePath)) {
            log.warn("上传任务存储路径不符合资源相对路径规范, fileNo={}, storagePath={}",
                    task.getFileNo(), storagePath);
            throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
        }
        return resourcePath;
    }

    /**
     * 使用乐观锁版本号推进任务状态，冲突时重新读取并重试，最多重试 3 次。
     *
     * @return 状态推进成功返回 true；目标状态已不是期望的源状态时返回 false
     */
    private boolean transitionStatus(FileUploadTask task, int expectedStatus, int targetStatus) {
        FileUploadTask current = task;
        for (int attempt = 0; attempt < MAX_OPTIMISTIC_LOCK_ATTEMPTS; attempt++) {
            FileUploadTask update = new FileUploadTask();
            update.setId(current.getId());
            update.setStatus(targetStatus);
            update.setVersion(current.getVersion());
            if (taskMapper.updateById(update) > 0) {
                return true;
            }
            FileUploadTask latest = taskMapper.selectById(current.getId());
            if (latest == null || latest.getStatus() == null || latest.getStatus() != expectedStatus) {
                return false;
            }
            current = latest;
        }
        return false;
    }

    private void markFailed(FileUploadTask task) {
        if (transitionStatus(task, FileUploadStatus.UPLOADING, FileUploadStatus.FAILED)) {
            removeObjectQuietly(task.getStoragePath());
            return;
        }
        FileUploadTask latest = taskMapper.selectById(task.getId());
        if (latest != null && latest.getStatus() != null
                && latest.getStatus() == FileUploadStatus.CANCELLED) {
            removeObjectQuietly(task.getStoragePath());
        }
    }

    private CompleteUploadVO resolveCompleteConflict(FileUploadTask task) {
        FileUploadTask latest = taskMapper.selectById(task.getId());
        Integer latestStatus = latest == null ? null : latest.getStatus();
        if (latestStatus != null && latestStatus == FileUploadStatus.COMPLETED) {
            return buildCompleteResult(latest);
        }
        if (latestStatus != null && latestStatus == FileUploadStatus.CANCELLED) {
            removeObjectQuietly(task.getStoragePath());
            throw new BizException(FileErrorCodeEnum.TASK_CANCELLED);
        }
        if (latestStatus != null && latestStatus == FileUploadStatus.FAILED) {
            throw new BizException(FileErrorCodeEnum.TASK_FAILED);
        }
        throw new BizException(FileErrorCodeEnum.TASK_STATUS_INVALID);
    }

    private CompleteUploadVO resolveCompleteStorageFailure(FileUploadTask task, StorageException e) {
        FileUploadTask latest = taskMapper.selectById(task.getId());
        Integer latestStatus = latest == null ? null : latest.getStatus();
        if (latestStatus != null && latestStatus == FileUploadStatus.COMPLETED) {
            return buildCompleteResult(latest);
        }
        if (latestStatus != null && latestStatus == FileUploadStatus.CANCELLED) {
            throw new BizException(FileErrorCodeEnum.TASK_CANCELLED);
        }
        log.warn("合并分片失败, fileNo={}", task.getFileNo(), e);
        throw new BizException(FileErrorCodeEnum.STORAGE_ERROR);
    }

    private void resolveAbortConflict(FileUploadTask task) {
        FileUploadTask latest = taskMapper.selectById(task.getId());
        Integer latestStatus = latest == null ? null : latest.getStatus();
        if (latestStatus != null && latestStatus == FileUploadStatus.CANCELLED) {
            return;
        }
        if (latestStatus != null && latestStatus == FileUploadStatus.COMPLETED) {
            throw new BizException(FileErrorCodeEnum.TASK_COMPLETED);
        }
        if (latestStatus != null && latestStatus == FileUploadStatus.FAILED) {
            throw new BizException(FileErrorCodeEnum.TASK_FAILED);
        }
        throw new BizException(FileErrorCodeEnum.TASK_STATUS_INVALID);
    }

    private void abortMultipartQuietly(String storagePath, String uploadId) {
        try {
            storageService.abortMultipartUpload(storagePath, uploadId);
        } catch (RuntimeException e) {
            log.warn("清理已创建的分片上传失败", e);
        }
    }

    private void removeObjectQuietly(String storagePath) {
        try {
            storageService.removeObject(storagePath);
        } catch (RuntimeException e) {
            log.warn("清理已合并对象失败", e);
        }
    }

    private String normalizeScene(String scene) {
        if (scene == null) {
            return "";
        }
        return scene.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 查找场景配置，未匹配到场景时返回 null。
     */
    private FileUploadProperties.ScenePolicy findScenePolicy(String scene) {
        if (scene == null || properties.getScenes() == null) {
            return null;
        }
        for (Map.Entry<String, FileUploadProperties.ScenePolicy> entry : properties.getScenes().entrySet()) {
            if (entry.getKey() != null && entry.getKey().trim().equalsIgnoreCase(scene)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private List<String> findAllowedContentTypes(String extension) {
        if (extension == null || properties.getExtensionContentTypes() == null) {
            return Collections.emptyList();
        }
        for (Map.Entry<String, List<String>> entry : properties.getExtensionContentTypes().entrySet()) {
            if (entry.getKey() != null && entry.getKey().trim().equalsIgnoreCase(extension)) {
                return entry.getValue() == null ? Collections.emptyList() : entry.getValue();
            }
        }
        return Collections.emptyList();
    }

    private String resolveCanonicalContentType(String extension) {
        List<String> allowedContentTypes = findAllowedContentTypes(extension);
        for (String contentType : allowedContentTypes) {
            if (StringUtils.hasText(contentType)) {
                return normalizeContentType(contentType);
            }
        }
        return null;
    }

    private String extractBaseName(String fileName) {
        if (!StringUtils.hasText(fileName)) {
            throw new BizException(FileErrorCodeEnum.FILE_NAME_INVALID);
        }
        String trimmed = fileName.trim();
        int slash = Math.max(trimmed.lastIndexOf('/'), trimmed.lastIndexOf('\\'));
        String baseName = slash >= 0 ? trimmed.substring(slash + 1) : trimmed;
        if (!StringUtils.hasText(baseName) || baseName.length() > MAX_FILE_NAME_LENGTH) {
            throw new BizException(FileErrorCodeEnum.FILE_NAME_INVALID);
        }
        return baseName;
    }

    private String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            throw new BizException(FileErrorCodeEnum.EXTENSION_NOT_ALLOWED);
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        String normalized = contentType.trim().toLowerCase(Locale.ROOT);
        int semicolon = normalized.indexOf(';');
        if (semicolon >= 0) {
            normalized = normalized.substring(0, semicolon).trim();
        }
        return normalized;
    }

    private boolean containsIgnoreCase(List<String> values, String target) {
        if (values == null || target == null) {
            return false;
        }
        for (String value : values) {
            if (value != null && value.trim().equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    private long calculatePartSize(long fileSize) {
        long targetParts = Math.max(1L, targetPartCount());
        long perPartBytes = ceilDiv(fileSize, targetParts);
        long roundedToMb = ceilDiv(perPartBytes, PART_SIZE_UNIT) * PART_SIZE_UNIT;
        long min = properties.getMinPartSize().toBytes();
        long max = properties.getMaxPartSize().toBytes();
        return Math.max(min, Math.min(max, roundedToMb));
    }

    private int calculatePartCount(long fileSize, long partSize) {
        long count = ceilDiv(fileSize, partSize);
        if (count > Integer.MAX_VALUE) {
            throw new BizException(FileErrorCodeEnum.FILE_TOO_LARGE);
        }
        return (int) Math.max(1L, count);
    }

    private int targetPartCount() {
        Integer configured = properties.getTargetPartCount();
        return configured == null || configured <= 0 ? DEFAULT_TARGET_PART_COUNT : configured;
    }

    private int maxPartsPerRequest() {
        Integer configured = properties.getMaxPartsPerRequest();
        return configured == null || configured <= 0 ? DEFAULT_MAX_PARTS_PER_REQUEST : configured;
    }

    private long ceilDiv(long dividend, long divisor) {
        return dividend / divisor + (dividend % divisor == 0 ? 0L : 1L);
    }

    private String buildStoragePath(String scene, LocalDateTime now, String fileNo, String extension) {
        String yearMonth = String.format(Locale.ROOT, "%04d/%02d", now.getYear(), now.getMonthValue());
        return scene + "/" + yearMonth + "/" + fileNo + "." + extension;
    }

    private String normalizeEtag(String etag) {
        if (etag == null) {
            return "";
        }
        String value = etag.trim();
        if (value.length() >= 2 && (value.startsWith("W/") || value.startsWith("w/"))) {
            value = value.substring(2).trim();
        }
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        return value;
    }
}
