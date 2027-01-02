package com.riccon.rbac.config.dict.infra;

import java.time.LocalDateTime;

/**
 * config_dict_item 持久化对象（PO），字段与 DB-RBAC-001 表结构一一对应。
 */
public class DictItemRecord {

    /** 主键 */
    private Long id;
    /** 字典类型标识，逻辑关联 config_dict_type.id */
    private Long dictTypeId;
    /** 字典项值，同一字典类型下未删除记录唯一 */
    private String itemValue;
    /** 字典项标签 */
    private String itemLabel;
    /** 显示顺序，正整数 */
    private Integer displayOrder;
    /** 状态编码：1 启用，2 停用 */
    private Integer enableStatus;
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

    public Long getDictTypeId() {
        return dictTypeId;
    }

    public void setDictTypeId(Long dictTypeId) {
        this.dictTypeId = dictTypeId;
    }

    public String getItemValue() {
        return itemValue;
    }

    public void setItemValue(String itemValue) {
        this.itemValue = itemValue;
    }

    public String getItemLabel() {
        return itemLabel;
    }

    public void setItemLabel(String itemLabel) {
        this.itemLabel = itemLabel;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public Integer getEnableStatus() {
        return enableStatus;
    }

    public void setEnableStatus(Integer enableStatus) {
        this.enableStatus = enableStatus;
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
