package com.riccon.rbac.config.param.infra;

import java.time.LocalDateTime;

/**
 * config_param 持久化对象（PO），字段与 DB-RBAC-001 表结构一一对应。
 */
public class ParamRecord {

    /** 主键 */
    private Long id;
    /** 参数编码，未删除记录全局唯一，创建后不可修改 */
    private String paramCode;
    /** 参数名称 */
    private String paramName;
    /** 参数值，必填，业务按参数编码读取 */
    private String paramValue;
    /** 状态编码：1 启用，2 停用 */
    private Integer enableStatus;
    /** 备注 */
    private String remark;
    /** 乐观锁版本号 */
    private Integer version;
    /** 逻辑删除标志：0 未删除，1 已删除 */
    private Integer isDeleted;
    /** 删除令牌：未删除为 0，删除时写入本行主键 */
    private Long deleteToken;
    /** 创建时间（UTC+8） */
    private LocalDateTime createTime;
    /** 更新时间（UTC+8） */
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getParamCode() {
        return paramCode;
    }

    public void setParamCode(String paramCode) {
        this.paramCode = paramCode;
    }

    public String getParamName() {
        return paramName;
    }

    public void setParamName(String paramName) {
        this.paramName = paramName;
    }

    public String getParamValue() {
        return paramValue;
    }

    public void setParamValue(String paramValue) {
        this.paramValue = paramValue;
    }

    public Integer getEnableStatus() {
        return enableStatus;
    }

    public void setEnableStatus(Integer enableStatus) {
        this.enableStatus = enableStatus;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public Integer getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
    }

    public Long getDeleteToken() {
        return deleteToken;
    }

    public void setDeleteToken(Long deleteToken) {
        this.deleteToken = deleteToken;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
