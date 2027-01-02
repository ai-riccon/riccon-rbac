package com.riccon.rbac.audit.infra;

import java.time.LocalDateTime;

/**
 * audit_operation_log 持久化对象，字段与 DB-RBAC-001 表结构一一对应。
 */
public class AuditOperationLogRecord {

    /** 主键，雪花算法生成 */
    private Long id;
    /** 操作时间（UTC+8），分区键 */
    private LocalDateTime operateTime;
    /** 操作人用户标识 */
    private Long operatorId;
    /** 操作人账号快照 */
    private String operatorAccount;
    /** 来源地址 */
    private String sourceIp;
    /** 模块类型编码 */
    private Integer moduleType;
    /** 操作类型编码 */
    private Integer operationType;
    /** 操作对象类型编码 */
    private Integer targetType;
    /** 操作对象标识 */
    private String targetId;
    /** 操作对象名称快照 */
    private String targetName;
    /** 结果状态编码 */
    private Integer resultStatus;
    /** 变更前值快照 */
    private String changeBefore;
    /** 变更后值快照 */
    private String changeAfter;
    /** 扩展信息快照 */
    private String extraInfo;
    /** 失败原因 */
    private String failureReason;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getOperateTime() {
        return operateTime;
    }

    public void setOperateTime(LocalDateTime operateTime) {
        this.operateTime = operateTime;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorAccount() {
        return operatorAccount;
    }

    public void setOperatorAccount(String operatorAccount) {
        this.operatorAccount = operatorAccount;
    }

    public String getSourceIp() {
        return sourceIp;
    }

    public void setSourceIp(String sourceIp) {
        this.sourceIp = sourceIp;
    }

    public Integer getModuleType() {
        return moduleType;
    }

    public void setModuleType(Integer moduleType) {
        this.moduleType = moduleType;
    }

    public Integer getOperationType() {
        return operationType;
    }

    public void setOperationType(Integer operationType) {
        this.operationType = operationType;
    }

    public Integer getTargetType() {
        return targetType;
    }

    public void setTargetType(Integer targetType) {
        this.targetType = targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    public String getTargetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public Integer getResultStatus() {
        return resultStatus;
    }

    public void setResultStatus(Integer resultStatus) {
        this.resultStatus = resultStatus;
    }

    public String getChangeBefore() {
        return changeBefore;
    }

    public void setChangeBefore(String changeBefore) {
        this.changeBefore = changeBefore;
    }

    public String getChangeAfter() {
        return changeAfter;
    }

    public void setChangeAfter(String changeAfter) {
        this.changeAfter = changeAfter;
    }

    public String getExtraInfo() {
        return extraInfo;
    }

    public void setExtraInfo(String extraInfo) {
        this.extraInfo = extraInfo;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }
}
