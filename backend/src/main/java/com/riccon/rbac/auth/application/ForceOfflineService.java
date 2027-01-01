package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.audit.api.LoginLogCommand;
import com.riccon.rbac.audit.api.OperationLogCommand;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionRepository;
import com.riccon.rbac.platform.application.IdempotencyResult;
import com.riccon.rbac.platform.application.IdempotencyService;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;
import com.riccon.rbac.user.api.UserAccessInfo;
import com.riccon.rbac.user.api.UserQueryApi;

/**
 * 按用户强制下线应用服务：同一 MySQL 本地事务失效全部 ACTIVE 会话并写登录日志与操作审计，
 * 提交后清理 Redis 活跃索引并保留幂等重放语义。
 */
@Service
public class ForceOfflineService {

    private static final String INTERFACE_CODE = "IF-AUTH-05";
    private static final int MAX_USER_ID_LENGTH = 64;

    private final UserQueryApi userQueryApi;
    private final SessionRepository sessionRepository;
    private final AuditWriter auditWriter;
    private final SessionCleanupService sessionCleanupService;
    private final IdempotencyService idempotencyService;
    private final Clock clock;

    public ForceOfflineService(
            UserQueryApi userQueryApi,
            SessionRepository sessionRepository,
            AuditWriter auditWriter,
            SessionCleanupService sessionCleanupService,
            IdempotencyService idempotencyService,
            Clock clock) {
        this.userQueryApi = userQueryApi;
        this.sessionRepository = sessionRepository;
        this.auditWriter = auditWriter;
        this.sessionCleanupService = sessionCleanupService;
        this.idempotencyService = idempotencyService;
        this.clock = clock;
    }

    /**
     * 按目标用户标识强制其全部在线会话下线，返回失效数量与是否幂等重放。
     */
    public IdempotencyResult<ForceOfflineView> forceOffline(
            long operatorId,
            String operatorAccount,
            String targetUserIdText,
            String idempotencyKey,
            String sourceIp) {
        long targetUserId = parseTargetUserId(targetUserIdText);
        List<AuthSession> cleanupTargets = new ArrayList<>();
        IdempotencyResult<ForceOfflineView> result = idempotencyService.execute(
                INTERFACE_CODE,
                idempotencyKey,
                operatorId,
                Map.of("userId", String.valueOf(targetUserId)),
                ForceOfflineView.class,
                () -> performForceOffline(
                        operatorId, operatorAccount, targetUserId, sourceIp, cleanupTargets));
        if (!result.replay()) {
            sessionCleanupService.cleanupAfterCommit(cleanupTargets);
        }
        return result;
    }

    private long parseTargetUserId(String targetUserIdText) {
        if (targetUserIdText == null || targetUserIdText.isBlank()) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        String trimmed = targetUserIdText.trim();
        if (trimmed.length() > MAX_USER_ID_LENGTH) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ApiErrorCode.COMMON_INVALID_PARAM);
        }
    }

    private ForceOfflineView performForceOffline(
            long operatorId,
            String operatorAccount,
            long targetUserId,
            String sourceIp,
            List<AuthSession> cleanupTargets) {
        Optional<UserAccessInfo> targetOptional = userQueryApi.findAccessByUserId(targetUserId);
        if (targetOptional.isEmpty()) {
            throw new BusinessException(ApiErrorCode.COMMON_NOT_FOUND);
        }
        UserAccessInfo target = targetOptional.get();
        List<AuthSession> activeSessions = sessionRepository.findActiveByUserIdForUpdate(targetUserId);
        if (activeSessions.isEmpty()) {
            throw new BusinessException(ApiErrorCode.COMMON_NOT_FOUND);
        }
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        List<AuthSession> invalidatedSessions = new ArrayList<>();
        for (AuthSession session : activeSessions) {
            int updated = sessionRepository.updateStatus(
                    session.id(), session.version(), AuthSession.STATUS_FORCED_OFFLINE, now);
            if (updated == 1) {
                invalidatedSessions.add(session);
            }
        }
        if (invalidatedSessions.isEmpty()) {
            throw new BusinessException(ApiErrorCode.COMMON_CONFLICT);
        }
        auditWriter.writeLoginLog(new LoginLogCommand(
                now,
                target.loginAccount(),
                AuditConstants.LOGIN_EVENT_FORCE_LOGOUT,
                sourceIp,
                AuditConstants.RESULT_SUCCESS,
                "",
                operatorId,
                operatorAccount));
        auditWriter.writeOperationLog(new OperationLogCommand(
                now,
                operatorId,
                operatorAccount,
                sourceIp,
                AuditConstants.MODULE_AUTH,
                AuditConstants.OPERATION_FORCE_LOGOUT,
                AuditConstants.TARGET_USER,
                String.valueOf(targetUserId),
                target.realName(),
                AuditConstants.RESULT_SUCCESS,
                "",
                "{\"sessionStatus\":\"FORCED_OFFLINE\",\"invalidatedSessionCount\":"
                        + invalidatedSessions.size() + "}",
                "",
                ""));
        cleanupTargets.addAll(invalidatedSessions);
        return new ForceOfflineView(String.valueOf(targetUserId), invalidatedSessions.size());
    }
}
