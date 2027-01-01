package com.riccon.rbac.user.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * user_account 数据访问 Mapper：参数化 SQL、显式列、应用层包含筛选分批键集读取。
 */
@Mapper
public interface UserAccountMapper {

    String COLUMNS = "id, login_account AS loginAccount, real_name AS realName, dept_id AS deptId, "
            + "enable_status AS enableStatus, is_initial_admin AS initialAdmin, version, "
            + "create_time AS createTime, update_time AS updateTime";
    String FILTER = "WHERE is_deleted = 0 "
            + "<if test='enableStatus != null'> AND enable_status = #{enableStatus}</if> "
            + "<if test='allowedDeptIds != null'> AND ( "
            + "<if test='allowedDeptIds.size() > 0'> dept_id IN "
            + "<foreach collection='allowedDeptIds' item='deptId' open='(' separator=',' close=')'>"
            + "#{deptId}</foreach> "
            + "<if test='includeSelfAllowed'> OR </if>"
            + "</if> "
            + "<if test='includeSelfAllowed'> id = #{operatorId} </if>"
            + " ) </if>";

    @Select("<script>SELECT COUNT(*) FROM ("
            + "<foreach collection='deptBatches' item='batch' separator=' UNION ALL '>"
            + "SELECT id FROM user_account WHERE is_deleted = 0 "
            + "<if test='enableStatus != null'> AND enable_status = #{enableStatus}</if> "
            + "<if test='includeSelfAllowed'> AND id &lt;&gt; #{operatorId}</if> "
            + "AND dept_id IN <foreach collection='batch' item='deptId' open='(' separator=',' close=')'>"
            + "#{deptId}</foreach></foreach>"
            + "<if test='includeSelfAllowed'> UNION ALL SELECT id FROM user_account "
            + "WHERE is_deleted = 0 AND id = #{operatorId} "
            + "<if test='enableStatus != null'> AND enable_status = #{enableStatus}</if>"
            + "</if>"
            + ") t</script>")
    long countActiveWithDeptBatches(
            @Param("enableStatus") Integer enableStatus,
            @Param("deptBatches") List<List<Long>> deptBatches,
            @Param("includeSelfAllowed") boolean includeSelfAllowed,
            @Param("operatorId") long operatorId);

    @Select("<script>SELECT id, loginAccount, realName, deptId, enableStatus, initialAdmin, version, "
            + "createTime, updateTime FROM ("
            + "<foreach collection='deptBatches' item='batch' separator=' UNION ALL '>"
            + "SELECT " + COLUMNS + " FROM user_account WHERE is_deleted = 0 "
            + "<if test='enableStatus != null'> AND enable_status = #{enableStatus}</if> "
            + "<if test='includeSelfAllowed'> AND id &lt;&gt; #{operatorId}</if> "
            + "AND dept_id IN <foreach collection='batch' item='deptId' open='(' separator=',' close=')'>"
            + "#{deptId}</foreach></foreach>"
            + "<if test='includeSelfAllowed'> UNION ALL SELECT " + COLUMNS + " FROM user_account "
            + "WHERE is_deleted = 0 AND id = #{operatorId} "
            + "<if test='enableStatus != null'> AND enable_status = #{enableStatus}</if>"
            + "</if>"
            + ") t ORDER BY createTime DESC, id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<UserAccountRecord> selectActivePageWithDeptBatches(
            @Param("enableStatus") Integer enableStatus,
            @Param("deptBatches") List<List<Long>> deptBatches,
            @Param("includeSelfAllowed") boolean includeSelfAllowed,
            @Param("operatorId") long operatorId,
            @Param("limit") int limit,
            @Param("offset") int offset);

    @Select("SELECT " + COLUMNS + " FROM user_account WHERE id = #{userId} AND is_deleted = 0 LIMIT 1")
    UserAccountRecord selectActiveById(@Param("userId") long userId);

    @Select("SELECT " + COLUMNS + " FROM user_account "
            + "WHERE login_account = #{loginAccount} AND is_deleted = 0 LIMIT 1")
    UserAccountRecord selectActiveByLoginAccount(@Param("loginAccount") String loginAccount);

    @Select("SELECT " + COLUMNS + " FROM user_account "
            + "WHERE is_initial_admin = 1 AND is_deleted = 0 ORDER BY id LIMIT 1")
    UserAccountRecord selectInitialAdmin();

    @Select("<script>SELECT COUNT(*) FROM user_account " + FILTER + "</script>")
    long countActive(
            @Param("enableStatus") Integer enableStatus,
            @Param("allowedDeptIds") List<Long> allowedDeptIds,
            @Param("includeSelfAllowed") boolean includeSelfAllowed,
            @Param("operatorId") long operatorId);

    @Select("<script>SELECT " + COLUMNS + " FROM user_account " + FILTER
            + " ORDER BY create_time DESC, id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<UserAccountRecord> selectActivePage(
            @Param("enableStatus") Integer enableStatus,
            @Param("allowedDeptIds") List<Long> allowedDeptIds,
            @Param("includeSelfAllowed") boolean includeSelfAllowed,
            @Param("operatorId") long operatorId,
            @Param("limit") int limit,
            @Param("offset") int offset);

    @Select("<script>SELECT " + COLUMNS + " FROM user_account " + FILTER
            + "<if test='cursorCreateTime != null'> AND (create_time &lt; #{cursorCreateTime} "
            + "OR (create_time = #{cursorCreateTime} AND id &lt; #{cursorId}))</if> "
            + "ORDER BY create_time DESC, id DESC LIMIT #{limit}</script>")
    List<UserAccountRecord> selectContainsBatch(
            @Param("enableStatus") Integer enableStatus,
            @Param("allowedDeptIds") List<Long> allowedDeptIds,
            @Param("includeSelfAllowed") boolean includeSelfAllowed,
            @Param("operatorId") long operatorId,
            @Param("cursorCreateTime") LocalDateTime cursorCreateTime,
            @Param("cursorId") Long cursorId,
            @Param("limit") int limit);

    @Insert("INSERT INTO user_account (login_account, real_name, dept_id, enable_status, is_initial_admin, "
            + "version, is_deleted, delete_token, create_time, update_time) "
            + "VALUES (#{loginAccount}, #{realName}, #{deptId}, #{enableStatus}, #{initialAdmin}, 0, 0, 0, "
            + "#{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(UserAccountRecord record);

    @Update("UPDATE user_account SET real_name = #{realName}, dept_id = #{deptId}, "
            + "enable_status = #{enableStatus}, version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{userId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateInfo(
            @Param("userId") long userId,
            @Param("expectedVersion") int expectedVersion,
            @Param("realName") String realName,
            @Param("deptId") long deptId,
            @Param("enableStatus") int enableStatus,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE user_account SET enable_status = #{enableStatus}, version = version + 1, "
            + "update_time = #{updateTime} WHERE id = #{userId} AND version = #{expectedVersion} "
            + "AND is_deleted = 0")
    int updateStatus(
            @Param("userId") long userId,
            @Param("expectedVersion") int expectedVersion,
            @Param("enableStatus") int enableStatus,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE user_account SET version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{userId} AND version = #{expectedVersion} AND is_deleted = 0")
    int incrementVersion(
            @Param("userId") long userId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE user_account SET login_account = '', real_name = '', dept_id = 0, enable_status = 2, is_deleted = 1, "
            + "delete_token = id, version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{userId} AND version = #{expectedVersion} AND is_deleted = 0")
    int logicalDelete(
            @Param("userId") long userId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);
}
