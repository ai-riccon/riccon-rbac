package com.riccon.rbac.audit.application.export;

import com.riccon.rbac.audit.domain.AuditEnumCodec;
import com.riccon.rbac.audit.domain.AuditLoginLog;
import com.riccon.rbac.audit.domain.AuditOperationLog;

/**
 * 审计导出 CSV 格式化器：输出表头与 RFC 4180 转义后的记录行，导出文件保留完整账号。
 */
final class AuditExportCsvFormatter {

    private static final String OPERATION_HEADER = "operateTime,operatorId,operatorAccount,sourceIp,"
            + "moduleType,operationType,targetType,targetId,targetName,resultStatus,changeBefore,changeAfter,"
            + "extraInfo,failureReason";
    private static final String LOGIN_HEADER = "operateTime,loginAccount,eventType,sourceIp,"
            + "resultStatus,failureReason,operatorId,operatorAccount";

    private AuditExportCsvFormatter() {
    }

    /** 返回指定导出类型的 CSV 表头行（不含换行）。 */
    static String header(AuditExportType type) {
        return type == AuditExportType.OPERATION_LOG ? OPERATION_HEADER : LOGIN_HEADER;
    }

    /** 格式化操作审计记录为 CSV 数据行，保留完整操作人账号与快照原值。 */
    static String operationRow(AuditOperationLog log, String operateTime) {
        return join(
                operateTime,
                String.valueOf(log.operatorId()),
                log.operatorAccount(),
                log.sourceIp(),
                AuditEnumCodec.moduleTypeName(log.moduleType()),
                AuditEnumCodec.operationTypeName(log.operationType()),
                AuditEnumCodec.targetTypeName(log.targetType()),
                log.targetId(),
                log.targetName(),
                AuditEnumCodec.resultStatusName(log.resultStatus()),
                log.changeBefore(),
                log.changeAfter(),
                log.extraInfo(),
                log.failureReason());
    }

    /** 格式化登录日志为 CSV 数据行，保留完整登录账号与强制下线操作人账号。 */
    static String loginRow(AuditLoginLog log, String operateTime) {
        return join(
                operateTime,
                log.loginAccount(),
                AuditEnumCodec.eventTypeName(log.eventType()),
                log.sourceIp(),
                AuditEnumCodec.resultStatusName(log.resultStatus()),
                log.failureReason(),
                String.valueOf(log.operatorId()),
                log.operatorAccount());
    }

    /** 按 RFC 4180 转义单个字段，null 转为空串，含逗号/引号/换行时加引号并双写引号。 */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuote = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuote) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static String join(String... fields) {
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < fields.length; index++) {
            if (index > 0) {
                builder.append(',');
            }
            builder.append(escape(fields[index]));
        }
        return builder.toString();
    }
}
