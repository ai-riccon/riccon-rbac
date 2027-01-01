package com.riccon.rbac.dept.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * dept_node 表数据访问接口，全部 SQL 参数化并显式列出查询列，不访问其他模块表。
 */
@Mapper
public interface DeptNodeMapper {

    String COLUMNS = "id, parent_id AS parentId, dept_name AS deptName, display_order AS displayOrder, "
            + "remark, is_root AS isRoot, version, is_deleted AS isDeleted, "
            + "delete_token AS deleteToken, create_time AS createTime, update_time AS updateTime";

    @Select("SELECT " + COLUMNS + " FROM dept_node WHERE is_deleted = 0 "
            + "ORDER BY parent_id, display_order, create_time, id")
    List<DeptNodeRecord> selectAllActive();

    /**
     * 在已持有根部门锚点行锁的事务内以当前读锁定全部未删除部门，保证读取到最新已提交层级快照，
     * 避免 REPEATABLE READ 旧快照导致并发删除/新增后基于过期树校验；锁范围为当前未删除部门行，随事务释放。
     */
    @Select("SELECT " + COLUMNS + " FROM dept_node WHERE is_deleted = 0 "
            + "ORDER BY parent_id, display_order, create_time, id FOR UPDATE")
    List<DeptNodeRecord> selectAllActiveForUpdate();

    @Select("SELECT " + COLUMNS + " FROM dept_node WHERE id = #{deptId} AND is_deleted = 0 LIMIT 1")
    DeptNodeRecord selectActiveById(@Param("deptId") long deptId);

    @Select("SELECT " + COLUMNS + " FROM dept_node WHERE is_root = 1 AND is_deleted = 0 ORDER BY id LIMIT 1")
    DeptNodeRecord selectActiveRoot();

    /**
     * 对根部门锚点行加 FOR UPDATE 行锁，锁范围为当前根部门单行，用于在事务内串行化全部部门树结构变更，
     * 保护跨行层级不变量（防循环、防孤儿、删除/新增互斥）；根部门不存在时返回 null。
     */
    @Select("SELECT " + COLUMNS + " FROM dept_node WHERE is_root = 1 AND is_deleted = 0 ORDER BY id LIMIT 1 FOR UPDATE")
    DeptNodeRecord selectActiveRootForUpdate();

    @Insert("INSERT INTO dept_node "
            + "(parent_id, dept_name, display_order, remark, is_root, version, is_deleted, delete_token, "
            + "create_time, update_time) "
            + "VALUES (#{parentId}, #{deptName}, #{displayOrder}, #{remark}, #{isRoot}, 0, 0, 0, "
            + "#{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(DeptNodeRecord record);

    @Update("UPDATE dept_node SET parent_id = #{parentId}, dept_name = #{deptName}, "
            + "display_order = #{displayOrder}, remark = #{remark}, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{deptId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateInfo(
            @Param("deptId") long deptId,
            @Param("expectedVersion") int expectedVersion,
            @Param("parentId") long parentId,
            @Param("deptName") String deptName,
            @Param("displayOrder") int displayOrder,
            @Param("remark") String remark,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE dept_node SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{deptId} AND version = #{expectedVersion} AND is_deleted = 0")
    int logicalDelete(
            @Param("deptId") long deptId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);
}
