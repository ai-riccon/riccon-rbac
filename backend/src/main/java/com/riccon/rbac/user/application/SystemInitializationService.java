package com.riccon.rbac.user.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.auth.api.CredentialAdminApi;
import com.riccon.rbac.dept.api.DeptRootApi;
import com.riccon.rbac.dept.api.DeptRootInfo;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.BuiltinRoleInfo;
import com.riccon.rbac.role.api.RoleAssignmentApi;
import com.riccon.rbac.user.api.SystemInitCommand;
import com.riccon.rbac.user.api.SystemInitResult;
import com.riccon.rbac.user.api.SystemInitializationApi;
import com.riccon.rbac.user.domain.UserAccount;
import com.riccon.rbac.user.domain.UserAccountRepository;
import com.riccon.rbac.user.domain.UserEnableStatus;
import com.riccon.rbac.user.domain.UserInitMarkerRepository;
import com.riccon.rbac.user.domain.UserRoleRepository;

/**
 * IF-USER-09 实现：以 user_init_marker 唯一标记保证系统初始化仅执行一次。
 */
@Service
public class SystemInitializationService implements SystemInitializationApi {

    static final String MARKER_CODE = "SYSTEM_INIT";
    private static final int MAX_NAME_LENGTH = 64;

    private final UserInitMarkerRepository markerRepository;
    private final UserAccountRepository userAccountRepository;
    private final UserRoleRepository userRoleRepository;
    private final DeptRootApi deptRootApi;
    private final RoleAssignmentApi roleAssignmentApi;
    private final CredentialAdminApi credentialAdminApi;
    private final Clock clock;

    public SystemInitializationService(
            UserInitMarkerRepository markerRepository,
            UserAccountRepository userAccountRepository,
            UserRoleRepository userRoleRepository,
            DeptRootApi deptRootApi,
            RoleAssignmentApi roleAssignmentApi,
            CredentialAdminApi credentialAdminApi,
            Clock clock) {
        this.markerRepository = markerRepository;
        this.userAccountRepository = userAccountRepository;
        this.userRoleRepository = userRoleRepository;
        this.deptRootApi = deptRootApi;
        this.roleAssignmentApi = roleAssignmentApi;
        this.credentialAdminApi = credentialAdminApi;
        this.clock = clock;
    }

    @Override
    @Transactional
    public SystemInitResult initialize(SystemInitCommand command) {
        if (markerRepository.existsByMarkerCode(MARKER_CODE)) {
            DeptRootInfo root = deptRootApi.ensureRootDepartment(null);
            BuiltinRoleInfo role = roleAssignmentApi.ensureBuiltinRole();
            long adminId = userAccountRepository.findInitialAdmin().map(UserAccount::id).orElse(0L);
            return new SystemInitResult(root.deptId(), role.roleId(), adminId, false);
        }
        if (command == null
                || command.adminLoginAccount() == null
                || command.adminLoginAccount().isBlank()
                || command.adminLoginAccount().length() > MAX_NAME_LENGTH
                || command.adminRealName() == null
                || command.adminRealName().isBlank()
                || command.adminRealName().length() > MAX_NAME_LENGTH
                || command.initialPassword() == null
                || command.initialPassword().isEmpty()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        if (userAccountRepository.findActiveByLoginAccount(command.adminLoginAccount()).isPresent()) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        DeptRootInfo root = deptRootApi.ensureRootDepartment(command.rootDeptName());
        BuiltinRoleInfo role = roleAssignmentApi.ensureBuiltinRole();
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        UserAccount draft = new UserAccount(
                0L,
                command.adminLoginAccount(),
                command.adminRealName(),
                root.deptId(),
                UserEnableStatus.ENABLED,
                true,
                0,
                now,
                now);
        long adminId = userAccountRepository.insert(draft);
        userRoleRepository.replaceRoles(adminId, List.of(role.roleId()), now);
        credentialAdminApi.createCredential(adminId, command.initialPassword());
        markerRepository.insert(MARKER_CODE, now);
        return new SystemInitResult(root.deptId(), role.roleId(), adminId, true);
    }
}
