package com.riccon.rbac.audit.api;

/**
 * MOD-AUDIT 公开的登录日志与操作审计写入接口（IF-AUDIT-06、IF-AUDIT-07）。
 */
public interface AuditWriter {

    /**
     * 写入一条登录日志，调用方处于事务中时加入同一事务，否则开启独立事务。
     *
     * @param command 登录日志命令
     */
    void writeLoginLog(LoginLogCommand command);

    /**
     * 写入一条操作审计记录，调用方处于事务中时加入同一事务，否则开启独立事务。
     *
     * @param command 操作审计命令
     */
    void writeOperationLog(OperationLogCommand command);
}
