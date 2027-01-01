package com.riccon.rbac.audit.application.writer;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.riccon.rbac.audit.api.AuditWriter;
import com.riccon.rbac.audit.api.LoginLogCommand;
import com.riccon.rbac.audit.api.OperationLogCommand;

/**
 * 审计写入内核：生成雪花主键、过滤敏感片段并按调用方事务边界加入或开启事务。
 */
@Service
public class AuditWriterImpl implements AuditWriter {

    private static final int ACCOUNT_MAX_LENGTH = 64;
    private static final int SOURCE_IP_MAX_LENGTH = 64;
    private static final int FAILURE_REASON_MAX_LENGTH = 500;
    private static final int TARGET_ID_MAX_LENGTH = 64;
    private static final int TARGET_NAME_MAX_LENGTH = 128;
    private static final int SNAPSHOT_MAX_LENGTH = 4000;

    private final LoginLogMapper loginLogMapper;
    private final OperationLogMapper operationLogMapper;
    private final Clock clock;

    public AuditWriterImpl(
            LoginLogMapper loginLogMapper, OperationLogMapper operationLogMapper, Clock clock) {
        this.loginLogMapper = loginLogMapper;
        this.operationLogMapper = operationLogMapper;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void writeLoginLog(LoginLogCommand command) {
        LocalDateTime operateTime = command.operateTime() != null
                ? command.operateTime()
                : LocalDateTime.now(clock);
        loginLogMapper.insert(
                IdWorker.getId(),
                operateTime,
                SensitiveDataSanitizer.sanitize(command.loginAccount(), ACCOUNT_MAX_LENGTH),
                command.eventType(),
                SensitiveDataSanitizer.sanitize(command.sourceIp(), SOURCE_IP_MAX_LENGTH),
                command.resultStatus(),
                SensitiveDataSanitizer.sanitize(command.failureReason(), FAILURE_REASON_MAX_LENGTH),
                command.operatorId(),
                SensitiveDataSanitizer.sanitize(command.operatorAccount(), ACCOUNT_MAX_LENGTH));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void writeOperationLog(OperationLogCommand command) {
        LocalDateTime operateTime = command.operateTime() != null
                ? command.operateTime()
                : LocalDateTime.now(clock);
        operationLogMapper.insert(
                IdWorker.getId(),
                operateTime,
                command.operatorId(),
                SensitiveDataSanitizer.sanitize(command.operatorAccount(), ACCOUNT_MAX_LENGTH),
                SensitiveDataSanitizer.sanitize(command.sourceIp(), SOURCE_IP_MAX_LENGTH),
                command.moduleType(),
                command.operationType(),
                command.targetType(),
                SensitiveDataSanitizer.sanitize(command.targetId(), TARGET_ID_MAX_LENGTH),
                SensitiveDataSanitizer.sanitize(command.targetName(), TARGET_NAME_MAX_LENGTH),
                command.resultStatus(),
                SensitiveDataSanitizer.sanitize(command.changeBefore(), SNAPSHOT_MAX_LENGTH),
                SensitiveDataSanitizer.sanitize(command.changeAfter(), SNAPSHOT_MAX_LENGTH),
                SensitiveDataSanitizer.sanitize(command.extraInfo(), SNAPSHOT_MAX_LENGTH),
                SensitiveDataSanitizer.sanitize(command.failureReason(), FAILURE_REASON_MAX_LENGTH));
    }
}
