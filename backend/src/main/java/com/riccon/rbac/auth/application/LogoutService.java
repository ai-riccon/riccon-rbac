package com.riccon.rbac.auth.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.riccon.rbac.audit.api.AuditConstants;
import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.audit.api.LoginLogCommand;
import com.riccon.rbac.auth.domain.AuthSession;
import com.riccon.rbac.auth.domain.SessionRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.AuthContext;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 退出登录应用服务：同一 MySQL 本地事务将会话置为 LOGOUT 并写退出登录日志，提交后清理 Redis 索引。
 */
@Service
public class LogoutService {

    private final SessionRepository sessionRepository;
    private final AuditWriter auditWriter;
    private final SessionCleanupService sessionCleanupService;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public LogoutService(
            SessionRepository sessionRepository,
            AuditWriter auditWriter,
            SessionCleanupService sessionCleanupService,
            Clock clock,
            PlatformTransactionManager transactionManager) {
        this.sessionRepository = sessionRepository;
        this.auditWriter = auditWriter;
        this.sessionCleanupService = sessionCleanupService;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * 退出当前会话并记录退出登录日志，Redis 清理失败不阻断已提交的退出成功响应。
     */
    public void logout(AuthContext context, String sourceIp) {
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS);
        List<AuthSession> invalidated = transactionTemplate.execute(status -> {
            Optional<AuthSession> sessionOptional = sessionRepository.findByTokenDigest(context.tokenDigest());
            if (sessionOptional.isEmpty()) {
                throw new BusinessException(ApiErrorCode.COMMON_UNAUTHORIZED);
            }
            AuthSession session = sessionOptional.get();
            if (session.sessionStatus() != AuthSession.STATUS_ACTIVE || session.invalidTime() != null) {
                throw new BusinessException(ApiErrorCode.COMMON_UNAUTHORIZED);
            }
            int updated = sessionRepository.updateStatus(
                    session.id(), session.version(), AuthSession.STATUS_LOGOUT, now);
            if (updated == 0) {
                throw new BusinessException(ApiErrorCode.COMMON_UNAUTHORIZED);
            }
            auditWriter.writeLoginLog(new LoginLogCommand(
                    now,
                    context.loginAccount(),
                    AuditConstants.LOGIN_EVENT_LOGOUT,
                    sourceIp,
                    AuditConstants.RESULT_SUCCESS,
                    "",
                    0L,
                    ""));
            return List.of(session);
        });
        sessionCleanupService.cleanupAfterCommit(invalidated);
    }
}
