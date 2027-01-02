package com.riccon.rbac.config.param.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * config_param 数据访问接口：全部 SQL 参数化、显式列名、无 SELECT *，仅访问本子域独占表。
 */
@Mapper
public interface ParamMapper {

    String COLUMNS = "id, param_code AS paramCode, param_name AS paramName, param_value AS paramValue, "
            + "enable_status AS enableStatus, remark, version, is_deleted AS isDeleted, "
            + "delete_token AS deleteToken, create_time AS createTime, update_time AS updateTime";

    String PAGE_CONDITION = "WHERE is_deleted = 0 "
            + "<if test='paramName != null'> AND param_name = #{paramName}</if> "
            + "<if test='paramCode != null'> AND param_code = #{paramCode}</if> "
            + "<if test='enableStatus != null'> AND enable_status = #{enableStatus}</if>";

    @Select("<script>SELECT COUNT(*) FROM config_param " + PAGE_CONDITION + "</script>")
    long countActive(
            @Param("paramName") String paramName,
            @Param("paramCode") String paramCode,
            @Param("enableStatus") Integer enableStatus);

    @Select("<script>SELECT " + COLUMNS + " FROM config_param " + PAGE_CONDITION
            + " ORDER BY create_time DESC, id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<ParamRecord> selectActivePage(
            @Param("paramName") String paramName,
            @Param("paramCode") String paramCode,
            @Param("enableStatus") Integer enableStatus,
            @Param("offset") int offset,
            @Param("limit") int limit);

    @Select("SELECT " + COLUMNS + " FROM config_param WHERE id = #{paramId} AND is_deleted = 0 LIMIT 1")
    ParamRecord selectActiveById(@Param("paramId") long paramId);

    @Select("SELECT " + COLUMNS
            + " FROM config_param WHERE param_code = #{paramCode} AND is_deleted = 0 LIMIT 1")
    ParamRecord selectActiveByCode(@Param("paramCode") String paramCode);

    @Select("SELECT COUNT(*) FROM config_param WHERE param_code = #{paramCode} AND is_deleted = 0")
    int countActiveByCode(@Param("paramCode") String paramCode);

    @Insert("INSERT INTO config_param (param_code, param_name, param_value, enable_status, remark, "
            + "version, is_deleted, delete_token, create_time, update_time) "
            + "VALUES (#{paramCode}, #{paramName}, #{paramValue}, #{enableStatus}, #{remark}, 0, 0, 0, "
            + "#{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(ParamRecord record);

    @Update("UPDATE config_param SET param_name = #{paramName}, param_value = #{paramValue}, "
            + "remark = #{remark}, version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{paramId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateInfo(
            @Param("paramId") long paramId,
            @Param("expectedVersion") int expectedVersion,
            @Param("paramName") String paramName,
            @Param("paramValue") String paramValue,
            @Param("remark") String remark,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE config_param SET enable_status = #{enableStatus}, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{paramId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateStatus(
            @Param("paramId") long paramId,
            @Param("expectedVersion") int expectedVersion,
            @Param("enableStatus") int enableStatus,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE config_param SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{paramId} AND version = #{expectedVersion} AND is_deleted = 0")
    int logicalDelete(
            @Param("paramId") long paramId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);
}
