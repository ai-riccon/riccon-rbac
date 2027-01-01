package com.riccon.rbac.menu.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * menu_node 数据访问接口：全部 SQL 参数化、显式列名查询，仅访问本模块独占的 menu_node 表。
 */
@Mapper
public interface MenuNodeMapper {

    String COLUMNS = "id, parent_id AS parentId, menu_name AS menuName, menu_type AS menuType, "
            + "permission_code AS permissionCode, display_order AS displayOrder, enable_status AS enableStatus, "
            + "version, is_deleted AS isDeleted, delete_token AS deleteToken, "
            + "create_time AS createTime, update_time AS updateTime";

    /**
     * 一次加载全部未删除节点用于内存构树与同级排序校验。
     */
    @Select("SELECT " + COLUMNS + " FROM menu_node WHERE is_deleted = 0 "
            + "ORDER BY parent_id, display_order, create_time, id")
    List<MenuNodeRecord> selectAllActive();

    /**
     * 以当前读锁定全部未删除菜单节点并按主键顺序返回，串行化树结构写操作（锁范围为当前未删除节点，
     * 事务提交/回滚后释放）。
     */
    @Select("SELECT " + COLUMNS + " FROM menu_node WHERE is_deleted = 0 ORDER BY id FOR UPDATE")
    List<MenuNodeRecord> selectAllActiveForUpdate();

    /**
     * 按主键查询未删除节点。
     */
    @Select("SELECT " + COLUMNS + " FROM menu_node WHERE id = #{menuId} AND is_deleted = 0 LIMIT 1")
    MenuNodeRecord selectActiveById(@Param("menuId") long menuId);

    /**
     * 插入菜单节点并由数据库生成主键。
     */
    @Insert("INSERT INTO menu_node "
            + "(parent_id, menu_name, menu_type, permission_code, display_order, enable_status, "
            + "version, is_deleted, delete_token, create_time, update_time) "
            + "VALUES (#{parentId}, #{menuName}, #{menuType}, #{permissionCode,jdbcType=VARCHAR}, "
            + "#{displayOrder}, #{enableStatus}, 0, 0, 0, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(MenuNodeRecord record);

    /**
     * 按 id 与乐观锁 version 条件更新节点信息与状态并递增版本。
     */
    @Update("UPDATE menu_node SET parent_id = #{parentId}, menu_name = #{menuName}, "
            + "permission_code = #{permissionCode,jdbcType=VARCHAR}, display_order = #{displayOrder}, "
            + "enable_status = #{enableStatus}, version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{menuId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateInfo(
            @Param("menuId") long menuId,
            @Param("expectedVersion") int expectedVersion,
            @Param("parentId") long parentId,
            @Param("menuName") String menuName,
            @Param("permissionCode") String permissionCode,
            @Param("displayOrder") int displayOrder,
            @Param("enableStatus") int enableStatus,
            @Param("updateTime") LocalDateTime updateTime);

    /**
     * 按 id 与乐观锁 version 条件更新启停状态并递增版本。
     */
    @Update("UPDATE menu_node SET enable_status = #{enableStatus}, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{menuId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateStatus(
            @Param("menuId") long menuId,
            @Param("expectedVersion") int expectedVersion,
            @Param("enableStatus") int enableStatus,
            @Param("updateTime") LocalDateTime updateTime);

    /**
     * 按 id 与乐观锁 version 条件逻辑删除节点，写入 delete_token=id 并递增版本。
     */
    @Update("UPDATE menu_node SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{menuId} AND version = #{expectedVersion} AND is_deleted = 0")
    int logicalDelete(
            @Param("menuId") long menuId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);
}
