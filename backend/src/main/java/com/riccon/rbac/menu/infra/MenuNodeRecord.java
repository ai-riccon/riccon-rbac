package com.riccon.rbac.menu.infra;

import java.time.LocalDateTime;

/**
 * menu_node 持久化对象（PO），字段与 DB-RBAC-001 表结构一一对应。
 */
public class MenuNodeRecord {

    /** 主键 */
    private Long id;
    /** 上级节点标识，0 表示根级 */
    private Long parentId;
    /** 节点名称 */
    private String menuName;
    /** 节点类型编码：1 目录，2 菜单，3 按钮 */
    private Integer menuType;
    /** 权限标识，目录为 null */
    private String permissionCode;
    /** 同级显示顺序，正整数 */
    private Integer displayOrder;
    /** 节点状态编码：1 启用，2 停用 */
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

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String menuName) {
        this.menuName = menuName;
    }

    public Integer getMenuType() {
        return menuType;
    }

    public void setMenuType(Integer menuType) {
        this.menuType = menuType;
    }

    public String getPermissionCode() {
        return permissionCode;
    }

    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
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
