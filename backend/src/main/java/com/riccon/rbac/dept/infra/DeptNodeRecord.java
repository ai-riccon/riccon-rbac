package com.riccon.rbac.dept.infra;

import java.time.LocalDateTime;

/**
 * dept_node 表持久化记录，字段与数据库列一一映射。
 */
public class DeptNodeRecord {

    /** 主键。 */
    private Long id;
    /** 上级部门标识，0 表示根部门无上级。 */
    private Long parentId;
    /** 部门名称。 */
    private String deptName;
    /** 同级显示顺序，正整数。 */
    private Integer displayOrder;
    /** 部门备注。 */
    private String remark;
    /** 是否根部门：0 否，1 是。 */
    private Integer isRoot;
    /** 乐观锁版本号。 */
    private Integer version;
    /** 逻辑删除标志：0 未删除，1 已删除。 */
    private Integer isDeleted;
    /** 删除令牌：未删除为 0，删除时写入本行主键。 */
    private Long deleteToken;
    /** 创建时间（UTC+8）。 */
    private LocalDateTime createTime;
    /** 更新时间（UTC+8）。 */
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getIsRoot() {
        return isRoot;
    }

    public void setIsRoot(Integer isRoot) {
        this.isRoot = isRoot;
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
