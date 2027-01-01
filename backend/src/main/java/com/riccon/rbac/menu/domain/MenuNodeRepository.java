package com.riccon.rbac.menu.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 菜单节点仓储接口：定义领域层对 menu_node 的读写契约，实现位于 infra 层。
 */
public interface MenuNodeRepository {

    /**
     * 查询全部未删除菜单节点。
     *
     * @return 未删除节点列表，无数据返回空列表
     */
    List<MenuNode> findAllActive();

    /**
     * 以当前读方式锁定全部未删除菜单节点并返回，用于结构写事务串行化树不变量校验。
     *
     * @return 加锁后的未删除节点列表
     */
    List<MenuNode> findAllActiveForUpdate();

    /**
     * 按标识查询未删除菜单节点。
     *
     * @param menuId 节点标识
     * @return 节点存在时返回 Optional
     */
    Optional<MenuNode> findById(long menuId);

    /**
     * 新增菜单节点，返回数据库生成的主键。
     *
     * @param node 待插入节点
     * @return 新节点标识
     */
    long insert(MenuNode node);

    /**
     * 按乐观锁版本更新节点信息与状态。
     *
     * @param menuId 节点标识
     * @param expectedVersion 期望当前版本
     * @param parentId 目标上级标识
     * @param menuName 目标名称
     * @param permissionCode 目标权限标识，目录为 null
     * @param displayOrder 目标显示顺序
     * @param enableStatus 目标状态
     * @param updateTime 更新时间
     * @return 影响行数为 1 返回 true
     */
    boolean updateInfo(
            long menuId,
            int expectedVersion,
            long parentId,
            String menuName,
            String permissionCode,
            int displayOrder,
            MenuEnableStatus enableStatus,
            LocalDateTime updateTime);

    /**
     * 按乐观锁版本更新节点状态并递增版本。
     *
     * @param menuId 节点标识
     * @param expectedVersion 期望当前版本
     * @param enableStatus 目标状态
     * @param updateTime 更新时间
     * @return 影响行数为 1 返回 true
     */
    boolean updateStatus(
            long menuId, int expectedVersion, MenuEnableStatus enableStatus, LocalDateTime updateTime);

    /**
     * 按乐观锁版本逻辑删除节点，写入 is_deleted=1 与 delete_token=id 并递增版本。
     *
     * @param menuId 节点标识
     * @param expectedVersion 期望当前版本
     * @param updateTime 更新时间
     * @return 影响行数为 1 返回 true
     */
    boolean logicalDelete(long menuId, int expectedVersion, LocalDateTime updateTime);
}
