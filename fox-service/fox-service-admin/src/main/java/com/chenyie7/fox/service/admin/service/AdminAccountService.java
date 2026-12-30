package com.chenyie7.fox.service.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.validation.ResourcePathValidator;
import com.chenyie7.fox.service.admin.constant.AdminConstants;
import com.chenyie7.fox.service.admin.dto.AdminAccountQuery;
import com.chenyie7.fox.service.admin.dto.AdminAssignRoleRequest;
import com.chenyie7.fox.service.admin.dto.AdminCreateRequest;
import com.chenyie7.fox.service.admin.dto.AdminResetPasswordRequest;
import com.chenyie7.fox.service.admin.dto.AdminUpdateRequest;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.entity.AdminRole;
import com.chenyie7.fox.service.admin.entity.Role;
import com.chenyie7.fox.service.admin.exception.AdminErrorCode;
import com.chenyie7.fox.service.admin.mapper.AdminMapper;
import com.chenyie7.fox.service.admin.mapper.AdminRoleMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMapper;
import com.chenyie7.fox.service.admin.security.AdminAccessGuard;
import com.chenyie7.fox.service.admin.security.AdminSessionManager;
import com.chenyie7.fox.framework.transaction.AfterCommitExecutor;
import com.chenyie7.fox.service.admin.vo.AccountVO;
import com.chenyie7.fox.framework.query.PageVO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理员账号管理服务：查询、创建、修改、启停、重置密码与角色分配。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAccountService {

    private final AdminMapper adminMapper;

    private final RoleMapper roleMapper;

    private final AdminRoleMapper adminRoleMapper;

    private final AdminPermissionService adminPermissionService;

    private final AdminAccessGuard adminAccessGuard;

    private final AdminSessionManager adminSessionManager;

    private final AvatarProperties avatarProperties;

    private final AvatarUrlResolver avatarUrlResolver;

    /**
     * 分页查询管理员列表，支持按用户名/昵称模糊搜索与状态过滤。
     */
    public PageVO<AccountVO> list(AdminAccountQuery query) {
        AdminAccountQuery actualQuery = query == null ? new AdminAccountQuery() : query;
        Page<Admin> page = actualQuery.toPage();
        LambdaQueryWrapper<Admin> wrapper = Wrappers.<Admin>lambdaQuery();
        String keyword = actualQuery.getKeyword();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String normalizedKeyword = keyword.trim();
            wrapper.and(w -> w.likeRight(Admin::getUsername, normalizedKeyword)
                    .or()
                    .likeRight(Admin::getNickname, normalizedKeyword));
        }
        Integer status = actualQuery.getStatus();
        if (status != null) {
            wrapper.eq(Admin::getStatus, status);
        }
        wrapper.orderByDesc(Admin::getCreateTime).orderByDesc(Admin::getId);
        Page<Admin> result = adminMapper.selectPage(page, wrapper);
        List<Admin> records = result == null || result.getRecords() == null
                ? Collections.emptyList()
                : result.getRecords();
        long total = result == null ? 0L : result.getTotal();
        return PageVO.of(toAccountVOs(records), total, page.getCurrent(), page.getSize());
    }

    /**
     * 查询管理员详情。
     */
    public AccountVO detail(Long id) {
        Admin admin = requireAdmin(id);
        adminAccessGuard.requireCanOperateAdmin(id);
        return toAccountVOs(Collections.singletonList(admin)).get(0);
    }

    /**
     * 创建管理员。
     */
    @Transactional(rollbackFor = Exception.class)
    public AccountVO create(AdminCreateRequest request) {
        String username = request.getUsername().trim();
        if (username.isEmpty()) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "用户名不能为空");
        }
        Admin existing = adminMapper.selectOne(Wrappers.<Admin>lambdaQuery()
                .eq(Admin::getUsername, username));
        if (existing != null) {
            throw new BizException(AdminErrorCode.ADMIN_USERNAME_EXISTS);
        }
        List<Long> roleIds = distinctIds(request.getRoleIds());
        Map<Long, Role> roleMap = loadRolesByIds(roleIds);
        if (containsSuperAdminRole(roleMap) && !adminAccessGuard.isCurrentSuperAdmin()) {
            throw new BizException(CommonErrorCode.FORBIDDEN, "无权分配超级管理员角色");
        }
        checkGrantableRoles(roleIds);
        Admin admin = new Admin();
        admin.setUsername(username);
        admin.setPassword(BCrypt.hashpw(request.getPassword(), BCrypt.gensalt()));
        String nickname = request.getNickname() == null ? "" : request.getNickname().trim();
        admin.setNickname(nickname.isEmpty() ? username : nickname);
        admin.setAvatarUrl(resolveAvatarForCreate(request.getAvatarUrl()));
        admin.setStatus(AdminConstants.ENABLED);
        try {
            adminMapper.insert(admin);
        } catch (DuplicateKeyException ex) {
            throw new BizException(AdminErrorCode.ADMIN_USERNAME_EXISTS);
        }
        saveAdminRoles(admin.getId(), roleIds);
        AccountVO vo = AccountVO.from(admin, avatarUrlResolver.resolve(admin.getAvatarUrl()));
        fillRoles(vo, roleIds, roleMap);
        return vo;
    }

    /**
     * 更新管理员资料（昵称、头像）。
     */
    public AccountVO update(AdminUpdateRequest request) {
        Admin admin = requireAdmin(request.getId());
        adminAccessGuard.requireCanOperateAdmin(admin.getId());
        Admin update = new Admin();
        update.setId(admin.getId());
        boolean changed = false;
        if (request.getNickname() != null) {
            String nickname = request.getNickname().trim();
            if (nickname.isEmpty()) {
                throw new BizException(CommonErrorCode.BAD_REQUEST, "昵称不能为空");
            }
            admin.setNickname(nickname);
            update.setNickname(nickname);
            changed = true;
        }
        if (request.getAvatarUrl() != null && !request.getAvatarUrl().trim().isEmpty()) {
            String avatarUrl = request.getAvatarUrl().trim();
            requireValidAvatarPath(avatarUrl);
            admin.setAvatarUrl(avatarUrl);
            update.setAvatarUrl(avatarUrl);
            changed = true;
        }
        if (changed) {
            adminMapper.updateById(update);
        }
        return toAccountVOs(Collections.singletonList(admin)).get(0);
    }

    /**
     * 启用管理员。
     */
    public void enable(Long id) {
        Admin admin = requireAdmin(id);
        adminAccessGuard.requireCanOperateAdmin(admin.getId());
        Admin update = new Admin();
        update.setId(id);
        update.setStatus(AdminConstants.ENABLED);
        adminMapper.updateById(update);
        adminPermissionService.evictCache(id);
    }

    /**
     * 禁用管理员：不能禁用自己，不能禁用最后一个启用的超管；禁用后清理缓存并踢下线。
     */
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long id) {
        Admin admin = requireAdmin(id);
        Long actorId = adminAccessGuard.currentAdminId();
        if (id.equals(actorId)) {
            throw new BizException(CommonErrorCode.FORBIDDEN, "不能禁用自己");
        }
        adminAccessGuard.requireCanOperateAdmin(id);
        if (isEnabled(admin.getStatus())
                && adminAccessGuard.isSuperAdmin(id)
                && countEnabledSuperAdmins() <= AdminConstants.MIN_ENABLED_SUPER_ADMIN_COUNT) {
            throw new BizException(CommonErrorCode.FORBIDDEN, "不能禁用最后一个启用的超级管理员");
        }
        Admin update = new Admin();
        update.setId(id);
        update.setStatus(AdminConstants.DISABLED);
        adminMapper.updateById(update);
        adminPermissionService.evictCache(id);
        AfterCommitExecutor.execute(() -> kickoutQuietly(id));
    }

    /**
     * 重置管理员密码。
     */
    public void resetPassword(AdminResetPasswordRequest request) {
        Admin admin = requireAdmin(request.getId());
        adminAccessGuard.requireCanOperateAdmin(admin.getId());
        Admin update = new Admin();
        update.setId(admin.getId());
        update.setPassword(BCrypt.hashpw(request.getNewPassword(), BCrypt.gensalt()));
        adminMapper.updateById(update);
    }

    /**
     * 给管理员分配角色。
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignRole(AdminAssignRoleRequest request) {
        Long adminId = request.getAdminId();
        Admin admin = requireAdmin(adminId);
        Long actorId = adminAccessGuard.currentAdminId();
        boolean actorSuperAdmin = adminAccessGuard.isCurrentSuperAdmin();
        if (!actorSuperAdmin) {
            if (adminId.equals(actorId)) {
                throw new BizException(CommonErrorCode.FORBIDDEN, "不能修改自己的角色分配");
            }
            adminAccessGuard.requireCanOperateAdmin(adminId);
        }
        List<Long> roleIds = distinctIds(request.getRoleIds());
        Map<Long, Role> roleMap = loadRolesByIds(roleIds);
        boolean grantingSuperAdmin = containsSuperAdminRole(roleMap);
        if (!actorSuperAdmin && grantingSuperAdmin) {
            throw new BizException(CommonErrorCode.FORBIDDEN, "无权分配超级管理员角色");
        }
        checkGrantableRoles(roleIds);
        boolean targetIsEnabledSuperAdmin = isEnabled(admin.getStatus())
                && adminAccessGuard.isSuperAdmin(adminId);
        if (targetIsEnabledSuperAdmin && !grantingSuperAdmin
                && countEnabledSuperAdmins() <= AdminConstants.MIN_ENABLED_SUPER_ADMIN_COUNT) {
            throw new BizException(CommonErrorCode.FORBIDDEN, "不能移除最后一个启用的超级管理员");
        }
        adminRoleMapper.delete(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getAdminId, adminId));
        saveAdminRoles(adminId, roleIds);
        adminPermissionService.evictCache(adminId);
    }

    private Admin requireAdmin(Long id) {
        if (id == null) {
            throw new BizException(AdminErrorCode.ADMIN_NOT_FOUND);
        }
        Admin admin = adminMapper.selectById(id);
        if (admin == null) {
            throw new BizException(AdminErrorCode.ADMIN_NOT_FOUND);
        }
        return admin;
    }

    private List<AccountVO> toAccountVOs(List<Admin> admins) {
        List<AccountVO> vos = new ArrayList<>(admins == null ? 0 : admins.size());
        if (admins == null || admins.isEmpty()) {
            return vos;
        }
        List<Long> adminIds = new ArrayList<>(admins.size());
        for (Admin admin : admins) {
            if (admin == null) {
                continue;
            }
            vos.add(AccountVO.from(admin, avatarUrlResolver.resolve(admin.getAvatarUrl())));
            if (admin.getId() != null) {
                adminIds.add(admin.getId());
            }
        }
        if (adminIds.isEmpty()) {
            return vos;
        }
        Map<Long, List<Long>> adminRoleIds = new HashMap<>(admins.size() * 2);
        Set<Long> roleIds = new LinkedHashSet<>(admins.size() * 2);
        List<AdminRole> links = adminRoleMapper.selectList(Wrappers.<AdminRole>lambdaQuery()
                .in(AdminRole::getAdminId, adminIds));
        if (links != null) {
            for (AdminRole link : links) {
                if (link == null || link.getAdminId() == null || link.getRoleId() == null) {
                    continue;
                }
                adminRoleIds.computeIfAbsent(link.getAdminId(), key -> new ArrayList<>(4))
                        .add(link.getRoleId());
                roleIds.add(link.getRoleId());
            }
        }
        Map<Long, Role> roleMap = new LinkedHashMap<>(roleIds.size() * 2);
        if (!roleIds.isEmpty()) {
            List<Role> roles = roleMapper.selectBatchIds(roleIds);
            if (roles != null) {
                for (Role role : roles) {
                    if (role != null && role.getId() != null) {
                        roleMap.put(role.getId(), role);
                    }
                }
            }
        }
        for (AccountVO vo : vos) {
            List<Long> ids = adminRoleIds.get(vo.getId());
            if (ids != null) {
                fillRoles(vo, ids, roleMap);
            }
        }
        return vos;
    }

    private void fillRoles(AccountVO vo, List<Long> roleIds, Map<Long, Role> roleMap) {
        for (Long roleId : roleIds) {
            if (roleId == null || vo.getRoleIds().contains(roleId)) {
                continue;
            }
            vo.getRoleIds().add(roleId);
            Role role = roleMap.get(roleId);
            if (role != null) {
                if (role.getRoleCode() != null) {
                    vo.getRoleCodes().add(role.getRoleCode());
                }
                if (role.getRoleName() != null) {
                    vo.getRoleNames().add(role.getRoleName());
                }
            }
        }
    }

    private String resolveAvatarForCreate(String avatarUrl) {
        String normalized = StringUtils.trimToNull(avatarUrl);
        if (normalized == null) {
            return avatarProperties.getDefaultPath();
        }
        requireValidAvatarPath(normalized);
        return normalized;
    }

    private static void requireValidAvatarPath(String avatarUrl) {
        if (!ResourcePathValidator.isValid(avatarUrl)) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, ResourcePathValidator.INVALID_PATH_MESSAGE);
        }
    }

    private Map<Long, Role> loadRolesByIds(List<Long> roleIds) {
        Map<Long, Role> roleMap = new LinkedHashMap<>(roleIds.size() * 2);
        if (roleIds.isEmpty()) {
            return roleMap;
        }
        List<Role> roles = roleMapper.selectBatchIds(roleIds);
        if (roles != null) {
            for (Role role : roles) {
                if (role != null && role.getId() != null) {
                    roleMap.put(role.getId(), role);
                }
            }
        }
        for (Long roleId : roleIds) {
            if (!roleMap.containsKey(roleId)) {
                throw new BizException(AdminErrorCode.ROLE_NOT_FOUND);
            }
        }
        return roleMap;
    }

    private boolean containsSuperAdminRole(Map<Long, Role> roleMap) {
        for (Role role : roleMap.values()) {
            if (AdminConstants.SUPER_ADMIN_ROLE_CODE.equals(role.getRoleCode())) {
                return true;
            }
        }
        return false;
    }

    private void checkGrantableRoles(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        if (adminAccessGuard.isCurrentSuperAdmin()) {
            return;
        }
        Long actorId = adminAccessGuard.currentAdminId();
        Set<String> ownedPerms = new HashSet<>(adminPermissionService.getPermissionCodes(actorId));
        List<String> rolePerms = adminPermissionService.getPermissionCodesByRoleIds(roleIds);
        if (rolePerms == null) {
            return;
        }
        for (String perm : rolePerms) {
            if (perm != null && !perm.trim().isEmpty() && !ownedPerms.contains(perm.trim())) {
                throw new BizException(CommonErrorCode.FORBIDDEN, "无权分配包含未拥有权限的角色: " + perm.trim());
            }
        }
    }

    private void kickoutQuietly(Long adminId) {
        try {
            adminSessionManager.kickout(adminId);
        } catch (RuntimeException ex) {
            log.error("kickout disabled admin failed, adminId={}", adminId, ex);
        }
    }

    private void saveAdminRoles(Long adminId, List<Long> roleIds) {
        if (roleIds.isEmpty()) {
            return;
        }
        List<AdminRole> links = new ArrayList<>(roleIds.size());
        for (Long roleId : roleIds) {
            AdminRole link = new AdminRole();
            link.setAdminId(adminId);
            link.setRoleId(roleId);
            links.add(link);
        }
        adminRoleMapper.insert(links);
    }

    private int countEnabledSuperAdmins() {
        Role superAdminRole = roleMapper.selectOne(Wrappers.<Role>lambdaQuery()
                .eq(Role::getRoleCode, AdminConstants.SUPER_ADMIN_ROLE_CODE)
                .last("FOR UPDATE"));
        if (superAdminRole == null || superAdminRole.getId() == null) {
            return 0;
        }
        List<AdminRole> links = adminRoleMapper.selectList(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getRoleId, superAdminRole.getId()));
        if (links == null || links.isEmpty()) {
            return 0;
        }
        Set<Long> adminIds = new LinkedHashSet<>(links.size());
        for (AdminRole link : links) {
            if (link != null && link.getAdminId() != null) {
                adminIds.add(link.getAdminId());
            }
        }
        if (adminIds.isEmpty()) {
            return 0;
        }
        List<Admin> admins = adminMapper.selectBatchIds(adminIds);
        if (admins == null) {
            return 0;
        }
        int count = 0;
        for (Admin admin : admins) {
            if (admin != null && isEnabled(admin.getStatus())) {
                count++;
            }
        }
        return count;
    }

    private static List<Long> distinctIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        if (ids.size() > AdminConstants.MAX_BATCH_SIZE) {
            throw new BizException(CommonErrorCode.BAD_REQUEST,
                    "角色数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个");
        }
        Set<Long> distinct = new LinkedHashSet<>(ids.size());
        for (Long id : ids) {
            if (id == null) {
                throw new BizException(AdminErrorCode.ROLE_NOT_FOUND);
            }
            distinct.add(id);
        }
        return new ArrayList<>(distinct);
    }

    private static boolean isEnabled(Integer status) {
        return status != null && status == AdminConstants.ENABLED;
    }
}
