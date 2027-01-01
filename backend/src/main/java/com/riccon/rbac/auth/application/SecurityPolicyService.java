package com.riccon.rbac.auth.application;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.auth.domain.SavedSecurityPolicy;
import com.riccon.rbac.auth.domain.SecurityPolicy;
import com.riccon.rbac.auth.domain.SecurityPolicyRepository;
import com.riccon.rbac.auth.domain.SecurityPolicyRuleException;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 安全策略应用服务：查询当前生效策略与版本；全量保存 9 项策略并执行领域校验、version 乐观锁、
 * 幂等重放与成功/失败操作审计（成功审计同事务，失败审计独立事务重试）。
 */
@Service
public class SecurityPolicyService {

    private static final String INTERFACE_CODE = "IF-AUTH-07";

    private final SecurityPolicyRepository securityPolicyRepository;
    private final SecurityPolicyProvider securityPolicyProvider;
    private final IdempotencyService idempotencyService;
    private final SecurityPolicyAuditLogger auditLogger;

    public SecurityPolicyService(
            SecurityPolicyRepository securityPolicyRepository,
            SecurityPolicyProvider securityPolicyProvider,
            IdempotencyService idempotencyService,
            SecurityPolicyAuditLogger auditLogger) {
        this.securityPolicyRepository = securityPolicyRepository;
        this.securityPolicyProvider = securityPolicyProvider;
        this.idempotencyService = idempotencyService;
        this.auditLogger = auditLogger;
    }

    /**
     * 查询安全策略当前值 9 项与 version，未保存过的策略项按系统默认值返回。
     */
    public SecurityPolicyView getSecurityPolicy() {
        return securityPolicyProvider.currentPolicyView();
    }

    /**
     * 更新安全策略：校验参数合法性、按 version 乐观锁全量保存 9 项并记录变更前后值审计。
     */
    public IdempotencyResult<SecurityPolicyView> updateSecurityPolicy(
            AuthContext operator,
            String sourceIp,
            SecurityPolicyUpdateCommand command,
            String idempotencyKey) {
        try {
            IdempotencyResult<SecurityPolicyIdempotentSnapshot> result = idempotencyService.execute(
                    INTERFACE_CODE,
                    idempotencyKey,
                    operator.userId(),
                    fingerprint(command),
                    SecurityPolicyIdempotentSnapshot.class,
                    () -> performUpdate(operator, sourceIp, command));
            return new IdempotencyResult<>(result.data().toView(), result.replay());
        } catch (RuntimeException exception) {
            RuntimeException propagated = translate(exception);
            auditLogger.recordFailure(
                    operator,
                    sourceIp,
                    AuditConstants.OPERATION_UPDATE_SECURITY_POLICY,
                    failureReason(propagated));
            throw propagated;
        }
    }

    private SecurityPolicyIdempotentSnapshot performUpdate(
            AuthContext operator, String sourceIp, SecurityPolicyUpdateCommand command) {
        SecurityPolicy candidate = new SecurityPolicy(
                command.passwordMinLength(),
                command.passwordMaxLength(),
                command.passwordRequiredCategories(),
                command.passwordExpireDays(),
                command.sessionIdleMinutes(),
                command.sessionAbsoluteHours(),
                command.captchaExpireMinutes(),
                command.loginFailThreshold(),
                command.loginLockMinutes());
        candidate.ensureValid();

        SavedSecurityPolicy saved = securityPolicyRepository.loadSavedState();
        int currentVersion = saved.isEmpty() ? 0 : saved.version();
        if (command.version() != currentVersion) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        int newVersion = currentVersion + 1;
        for (Map.Entry<String, Integer> entry : candidate.toPolicyValues().entrySet()) {
            String policyKey = entry.getKey();
            int policyValue = entry.getValue();
            if (saved.values().containsKey(policyKey)) {
                if (!securityPolicyRepository.updateValue(policyKey, policyValue, currentVersion)) {
                    throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
                }
            } else {
                try {
                    if (!securityPolicyRepository.insertValue(policyKey, policyValue, newVersion)) {
                        throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
                    }
                } catch (DuplicateKeyException exception) {
                    throw new BusinessException(
                            ApiErrorCode.COMMON_CONFLICT, ApiErrorCode.COMMON_CONFLICT.getMessage(), exception);
                }
            }
        }
        SecurityPolicy previous = securityPolicyProvider.resolveSavedState(saved);
        auditLogger.recordSuccess(
                operator,
                sourceIp,
                AuditConstants.OPERATION_UPDATE_SECURITY_POLICY,
                previous,
                currentVersion,
                candidate,
                newVersion);
        return SecurityPolicyIdempotentSnapshot.from(SecurityPolicyView.from(candidate, newVersion));
    }

    private Map<String, Object> fingerprint(SecurityPolicyUpdateCommand command) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("minLength", command.passwordMinLength());
        payload.put("maxLength", command.passwordMaxLength());
        payload.put("requiredCategories", command.passwordRequiredCategories());
        payload.put("expireDays", command.passwordExpireDays());
        payload.put("idleMinutes", command.sessionIdleMinutes());
        payload.put("absoluteHours", command.sessionAbsoluteHours());
        payload.put("codeExpireMinutes", command.captchaExpireMinutes());
        payload.put("failThreshold", command.loginFailThreshold());
        payload.put("lockMinutes", command.loginLockMinutes());
        payload.put("version", command.version());
        return payload;
    }

    static RuntimeException translate(RuntimeException exception) {
        if (exception instanceof SecurityPolicyRuleException ruleException) {
            return new SecurityPolicyOperationException(ruleException.getMessage(), ruleException);
        }
        return exception;
    }

    private String failureReason(RuntimeException exception) {
        if (exception instanceof SecurityPolicyOperationException
                || exception instanceof BusinessException) {
            String message = exception.getMessage();
            return message == null || message.isBlank() ? "请求处理失败" : message;
        }
        return "系统内部错误";
    }

    /**
     * 安全策略保存命令：由接口层将请求体字段转换为应用层入参。
     */
    public record SecurityPolicyUpdateCommand(
            int passwordMinLength,
            int passwordMaxLength,
            int passwordRequiredCategories,
            int passwordExpireDays,
            int sessionIdleMinutes,
            int sessionAbsoluteHours,
            int captchaExpireMinutes,
            int loginFailThreshold,
            int loginLockMinutes,
            int version) {
    }
}
