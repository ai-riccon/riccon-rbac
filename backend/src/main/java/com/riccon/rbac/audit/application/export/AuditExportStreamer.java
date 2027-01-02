package com.riccon.rbac.audit.application.export;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.dao.QueryTimeoutException;
import org.springframework.stereotype.Component;

import com.riccon.rbac.audit.application.query.AuditLogViewAssembler;
import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditLoginLogFilter;
import com.riccon.rbac.audit.domain.AuditLoginLogRepository;
import com.riccon.rbac.audit.domain.AuditOperationLog;
import com.riccon.rbac.audit.domain.AuditOperationLogFilter;
import com.riccon.rbac.audit.domain.AuditOperationLogRepository;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 审计导出流式写出器：按 (operateTime, id) 复合游标每批 200 条查询并写出 CSV，
 * 每批按剩余时间设置 JDBC 查询超时且短查询释放连接；总时长超过 300 秒、查询超时或写出异常时
 * 中止并抛出可审计原因。
 */
@Component
public class AuditExportStreamer {

    private static final int BATCH_SIZE = 200;
    private static final Duration EXPORT_TIMEOUT = Duration.ofSeconds(300);
    private static final long MILLIS_PER_SECOND = 1000L;
    private static final String CSV_CONTENT_TYPE = "text/csv; charset=UTF-8";
    private static final String LINE_SEPARATOR = "\r\n";

    private final AuditOperationLogRepository operationLogRepository;
    private final AuditLoginLogRepository loginLogRepository;
    private final AuditLogViewAssembler assembler;
    private final Clock clock;

    public AuditExportStreamer(
            AuditOperationLogRepository operationLogRepository,
            AuditLoginLogRepository loginLogRepository,
            AuditLogViewAssembler assembler,
            Clock clock) {
        this.operationLogRepository = operationLogRepository;
        this.loginLogRepository = loginLogRepository;
        this.assembler = assembler;
        this.clock = clock;
    }

    /** 流式导出操作审计 CSV；超时/查询超时/客户端中断/流异常抛出 AuditExportAbortedException。 */
    public void streamOperationLogs(OperationLogExportQuery query, HttpServletResponse response) {
        try {
            PrintWriter writer = prepareResponse(response, AuditExportType.OPERATION_LOG);
            Instant deadline = clock.instant().plus(EXPORT_TIMEOUT);
            writer.write(AuditExportCsvFormatter.header(AuditExportType.OPERATION_LOG));
            writer.write(LINE_SEPARATOR);
            writer.flush();
            LocalDateTime cursorTime = null;
            Long cursorId = null;
            while (true) {
                checkDeadline(deadline);
                List<AuditOperationLog> batch = fetchOperationBatch(
                        query, cursorTime, cursorId, remainingTimeoutSeconds(deadline));
                checkDeadline(deadline);
                if (batch.isEmpty()) {
                    break;
                }
                for (AuditOperationLog log : batch) {
                    checkDeadline(deadline);
                    writer.write(AuditExportCsvFormatter.operationRow(
                            log, assembler.formatTime(log.operateTime())));
                    writer.write(LINE_SEPARATOR);
                }
                writer.flush();
                checkDeadline(deadline);
                if (batch.size() < BATCH_SIZE) {
                    break;
                }
                AuditOperationLog last = batch.get(batch.size() - 1);
                cursorTime = last.operateTime();
                cursorId = last.id();
            }
            writer.flush();
            checkDeadline(deadline);
        } catch (AuditExportAbortedException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new AuditExportAbortedException("客户端中断", exception);
        } catch (RuntimeException exception) {
            throw new AuditExportAbortedException("流异常", exception);
        }
    }

    /** 流式导出登录日志 CSV；超时/查询超时/客户端中断/流异常抛出 AuditExportAbortedException。 */
    public void streamLoginLogs(LoginLogExportQuery query, HttpServletResponse response) {
        try {
            PrintWriter writer = prepareResponse(response, AuditExportType.LOGIN_LOG);
            Instant deadline = clock.instant().plus(EXPORT_TIMEOUT);
            writer.write(AuditExportCsvFormatter.header(AuditExportType.LOGIN_LOG));
            writer.write(LINE_SEPARATOR);
            writer.flush();
            LocalDateTime cursorTime = null;
            Long cursorId = null;
            while (true) {
                checkDeadline(deadline);
                List<AuditLoginLog> batch = fetchLoginBatch(
                        query, cursorTime, cursorId, remainingTimeoutSeconds(deadline));
                checkDeadline(deadline);
                if (batch.isEmpty()) {
                    break;
                }
                for (AuditLoginLog log : batch) {
                    checkDeadline(deadline);
                    writer.write(AuditExportCsvFormatter.loginRow(
                            log, assembler.formatTime(log.operateTime())));
                    writer.write(LINE_SEPARATOR);
                }
                writer.flush();
                checkDeadline(deadline);
                if (batch.size() < BATCH_SIZE) {
                    break;
                }
                AuditLoginLog last = batch.get(batch.size() - 1);
                cursorTime = last.operateTime();
                cursorId = last.id();
            }
            writer.flush();
            checkDeadline(deadline);
        } catch (AuditExportAbortedException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new AuditExportAbortedException("客户端中断", exception);
        } catch (RuntimeException exception) {
            throw new AuditExportAbortedException("流异常", exception);
        }
    }

    private List<AuditOperationLog> fetchOperationBatch(
            OperationLogExportQuery query, LocalDateTime cursorTime, Long cursorId, int queryTimeoutSeconds) {
        try {
            return operationLogRepository.findExportBatch(
                    new AuditOperationLogFilter(
                            query.startTime(), query.endTime(), query.operatorAccount(),
                            query.moduleType(), query.operationType(), query.resultStatus(),
                            cursorTime, cursorId, 0, BATCH_SIZE),
                    queryTimeoutSeconds);
        } catch (QueryTimeoutException exception) {
            throw new AuditExportAbortedException("导出超时", exception);
        }
    }

    private List<AuditLoginLog> fetchLoginBatch(
            LoginLogExportQuery query, LocalDateTime cursorTime, Long cursorId, int queryTimeoutSeconds) {
        try {
            return loginLogRepository.findExportBatch(
                    new AuditLoginLogFilter(
                            query.startTime(), query.endTime(), query.loginAccount(),
                            query.sourceIp(), query.resultStatus(), query.eventType(),
                            cursorTime, cursorId, 0, BATCH_SIZE),
                    queryTimeoutSeconds);
        } catch (QueryTimeoutException exception) {
            throw new AuditExportAbortedException("导出超时", exception);
        }
    }

    private PrintWriter prepareResponse(HttpServletResponse response, AuditExportType type) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(CSV_CONTENT_TYPE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + type.fileName() + "\"");
        return response.getWriter();
    }

    private void checkDeadline(Instant deadline) {
        if (clock.instant().isAfter(deadline)) {
            throw new AuditExportAbortedException("导出超时");
        }
    }

    private int remainingTimeoutSeconds(Instant deadline) {
        long remainingMillis = Duration.between(clock.instant(), deadline).toMillis();
        if (remainingMillis <= 0) {
            throw new AuditExportAbortedException("导出超时");
        }
        long roundedSeconds = remainingMillis / MILLIS_PER_SECOND
                + (remainingMillis % MILLIS_PER_SECOND == 0 ? 0 : 1);
        return (int) Math.max(1L, roundedSeconds);
    }
}
