package com.chenyie7.fox.service.file.api;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.file.constant.FileUploadStatus;
import com.chenyie7.fox.service.file.entity.FileUploadTask;
import com.chenyie7.fox.service.file.exception.FileErrorCodeEnum;
import com.chenyie7.fox.service.file.mapper.FileUploadTaskMapper;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 文件模块跨模块接口实现。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
@Service
@RequiredArgsConstructor
public class FileApiImpl implements FileApi {

    private final FileUploadTaskMapper taskMapper;

    @Override
    public CompletedFileVO getCompletedFile(Long userId, String fileNo, String scene) {
        if (userId == null || !StringUtils.hasText(fileNo)) {
            throw new BizException(FileErrorCodeEnum.FILE_NOT_FOUND);
        }
        FileUploadTask task = taskMapper.selectByFileNo(fileNo.trim());
        if (task == null || !Objects.equals(task.getUserId(), userId)) {
            throw new BizException(FileErrorCodeEnum.FILE_NOT_FOUND);
        }
        if (scene == null || !Objects.equals(scene, task.getScene())) {
            throw new BizException(FileErrorCodeEnum.SCENE_MISMATCH);
        }
        if (task.getStatus() == null || task.getStatus() != FileUploadStatus.COMPLETED) {
            throw new BizException(FileErrorCodeEnum.FILE_NOT_COMPLETED);
        }
        CompletedFileVO vo = new CompletedFileVO();
        vo.setFileNo(task.getFileNo());
        vo.setStoragePath(task.getStoragePath());
        vo.setContentType(task.getContentType());
        vo.setFileSize(task.getFileSize() == null ? 0L : task.getFileSize());
        return vo;
    }
}
