package com.riccon.rbac.user.application;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.role.api.DataScopeApi;
import com.riccon.rbac.role.api.PermissionCheckService;
import com.riccon.rbac.user.domain.UserAccount;
import com.riccon.rbac.user.domain.UserAccountRepository;

/**
 * 查看用户完整信息应用服务：权限、存在性、数据范围校验后先独立事务审计成功再返回明文。
 */
@Service
public class UserFullInfoService {

    private static final String PERMISSION_SENSITIVE = "sys:sensitive-data:view";

    private final UserAccountRepository userAccountRepository;
    private final DataScopeApi dataScopeApi;
    private final PermissionCheckService permissionCheckService;
    private final UserAuditLogger auditLogger;

    public UserFullInfoService(
            UserAccountRepository userAccountRepository,
            DataScopeApi dataScopeApi,
            PermissionCheckService permissionCheckService,
            UserAuditLogger auditLogger) {
        this.userAccountRepository = userAccountRepository;
        this.dataScopeApi = dataScopeApi;
        this.permissionCheckService = permissionCheckService;
        this.auditLogger = auditLogger;
    }

    /**
     * 注意：本方法不包整体事务，以便成功审计使用独立事务并在审计失败时失败关闭。
     */
    public UserFullInfoView viewFullInfo(AuthContext operator, String sourceIp, String userIdText) {
        long userId = UserRequestParser.parseUserId(userIdText);
        if (!permissionCheckService.hasPermission(operator.userId(), PERMISSION_SENSITIVE)) {
            auditLogger.recordFullInfoFailure(
                    operator, sourceIp, String.valueOf(userId), "", "无权限");
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        Optional<UserAccount> optional = userAccountRepository.findActiveById(userId);
        if (optional.isEmpty()) {
            auditLogger.recordFullInfoFailure(
                    operator, sourceIp, String.valueOf(userId), "", "资源不存在");
            throw new BusinessException(ApiErrorCode.COMMON_NOT_FOUND);
        }
        UserAccount account = optional.get();
        String targetName = auditLogger.targetName(account);
        if (!dataScopeApi.allows(operator.userId(), account.deptId(), account.id())) {
            auditLogger.recordFullInfoFailure(
                    operator, sourceIp, String.valueOf(userId), targetName, "无权限");
            throw new BusinessException(ApiErrorCode.COMMON_FORBIDDEN);
        }
        auditLogger.recordFullInfoSuccess(operator, sourceIp, account.id(), targetName);
        return new UserFullInfoView(
                String.valueOf(account.id()), account.loginAccount(), account.realName());
    }
}
