package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.riccon.rbac.auth.api.PasswordPolicyApi;
import com.riccon.rbac.auth.api.SessionInvalidationApi;
import com.riccon.rbac.auth.api.SessionInvalidationResult;
import com.riccon.rbac.auth.domain.Credential;
import com.riccon.rbac.auth.domain.CredentialRepository;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 修改本人密码应用服务（API-RBAC-001-08）：按原密码匹配、两次新密码一致、当前策略复杂度顺序校验，
 * 成功后在同一事务内更新凭证与强制改密标记、失效其他会话并写审计，幂等指纹排除全部密码字段。
 */
@Service
public class PasswordChangeService {

    private static final String INTERFACE_CODE = "IF-AUTH-08";
    private static final int MAX_PASSWORD_LENGTH = 128;

    private final CredentialRepository credentialRepository;
    private final PasswordPolicyApi passwordPolicyApi;
    private final SessionInvalidationApi sessionInvalidationApi;
    private final IdempotencyService idempotencyService;
    private final PasswordChangeAuditLogger auditLogger;
    private final Clock clock;

    public PasswordChangeService(
            CredentialRepository credentialRepository,
            PasswordPolicyApi passwordPolicyApi,
            SessionInvalidationApi sessionInvalidationApi,
            IdempotencyService idempotencyService,
            PasswordChangeAuditLogger auditLogger,
            Clock clock) {
        this.credentialRepository = credentialRepository;
        this.passwordPolicyApi = passwordPolicyApi;
        this.sessionInvalidationApi = sessionInvalidationApi;
        this.idempotencyService = idempotencyService;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    /**
     * 修改当前认证用户本人密码：在幂等事务内执行校验与写入，成功后保持当前会话并失效其他在线会话，
     * 失败不回写凭证并写入失败操作审计；同键同参重放不再次改密，跨用户复用同键返回 100006。
     *
     * @param operator 当前会话认证上下文
     * @param sourceIp 请求来源地址
     * @param oldPassword 原密码明文，仅当次校验使用
     * @param newPassword 新密码明文，仅当次校验与散列使用
     * @param confirmPassword 确认新密码明文，仅当次一致性校验使用
     * @param idempotencyKey 幂等键，缺失或长度非法返回 100001
     * @return 幂等执行结果，data 固定为 null，replay 表示重放首次响应
     */
    public IdempotencyResult<Void> changeOwnPassword(
            AuthContext operator,
            String sourceIp,
            String oldPassword,
            String newPassword,
            String confirmPassword,
            String idempotencyKey) {
        try {
            return idempotencyService.execute(
                    INTERFACE_CODE,
                    idempotencyKey,
                    operator.userId(),
                    passwordFreeFingerprint(),
                    Void.class,
                    () -> {
                        executePasswordChange(operator, sourceIp, oldPassword, newPassword, confirmPassword);
                        return null;
                    });
        } catch (RuntimeException exception) {
            auditLogger.recordFailure(operator, sourceIp, failureReason(exception));
            throw exception;
        }
    }

    /**
     * 密码字段全部排除出幂等指纹：固定使用空载荷，指纹仅包含接口标识与认证用户标识摘要。
     */
    private Map<String, Object> passwordFreeFingerprint() {
        return Map.of();
    }

    private void executePasswordChange(
            AuthContext operator,
            String sourceIp,
            String oldPassword,
            String newPassword,
            String confirmPassword) {
        requirePresent(oldPassword, newPassword, confirmPassword);
        Credential credential = credentialRepository.findByUserId(operator.userId())
                .orElseThrow(() -> new BusinessException(ApiErrorCode.COMMON_UNAUTHORIZED));
        if (!passwordPolicyApi.matchesPassword(oldPassword, credential.passwordHash())) {
            throw PasswordChangeOperationException.oldPasswordMismatch();
        }
        if (!newPassword.equals(confirmPassword)) {
            throw PasswordChangeOperationException.confirmPasswordMismatch();
        }
        passwordPolicyApi.validatePassword(newPassword);
        String newHash = passwordPolicyApi.hashPassword(newPassword);
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        boolean updated = credentialRepository.updatePassword(
                credential.id(), credential.version(), newHash, now, false);
        if (!updated) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        SessionInvalidationResult invalidation =
                sessionInvalidationApi.invalidateUserSessions(operator.userId(), operator.tokenDigest());
        auditLogger.recordSuccess(operator, sourceIp, invalidation.invalidatedCount());
    }

    private void requirePresent(String oldPassword, String newPassword, String confirmPassword) {
        if (oldPassword == null || oldPassword.isEmpty() || oldPassword.length() > MAX_PASSWORD_LENGTH
                || newPassword == null || newPassword.isEmpty() || newPassword.length() > MAX_PASSWORD_LENGTH
                || confirmPassword == null || confirmPassword.isEmpty()
                || confirmPassword.length() > MAX_PASSWORD_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    private String failureReason(RuntimeException exception) {
        if (exception instanceof BusinessException businessException) {
            return businessException.getMessage();
        }
        if (exception instanceof PasswordChangeOperationException operationException) {
            return operationException.getMessage();
        }
        return "修改密码失败";
    }
}
