package com.riccon.rbac.config.dict.infra;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * config_dict_type 数据访问接口：全部 SQL 参数化、显式列名，仅访问本子域独占表。
 */
@Mapper
public interface DictTypeMapper {

    String COLUMNS = "id, dict_code AS dictCode, dict_name AS dictName, enable_status AS enableStatus, "
            + "remark, version, is_deleted AS isDeleted, delete_token AS deleteToken, "
            + "create_time AS createTime, update_time AS updateTime";

    String PAGE_CONDITION = "WHERE is_deleted = 0 "
            + "<if test='dictName != null'> AND dict_name = #{dictName}</if> "
            + "<if test='dictCode != null'> AND dict_code = #{dictCode}</if> "
            + "<if test='enableStatus != null'> AND enable_status = #{enableStatus}</if>";

    @Select("<script>SELECT COUNT(*) FROM config_dict_type " + PAGE_CONDITION + "</script>")
    long countActive(
            @Param("dictName") String dictName,
            @Param("dictCode") String dictCode,
            @Param("enableStatus") Integer enableStatus);

    @Select("<script>SELECT " + COLUMNS + " FROM config_dict_type " + PAGE_CONDITION
            + " ORDER BY create_time DESC, id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<DictTypeRecord> selectActivePage(
            @Param("dictName") String dictName,
            @Param("dictCode") String dictCode,
            @Param("enableStatus") Integer enableStatus,
            @Param("offset") int offset,
            @Param("limit") int limit);

    @Select("SELECT " + COLUMNS + " FROM config_dict_type WHERE id = #{dictTypeId} AND is_deleted = 0 LIMIT 1")
    DictTypeRecord selectActiveById(@Param("dictTypeId") long dictTypeId);

    /**
     * 按主键锁定未删除字典类型行：用于删除类型与新增字典项时串行化类型存续与字典项写入。
     */
    @Select("SELECT " + COLUMNS
            + " FROM config_dict_type WHERE id = #{dictTypeId} AND is_deleted = 0 FOR UPDATE")
    DictTypeRecord selectActiveByIdForUpdate(@Param("dictTypeId") long dictTypeId);

    @Select("SELECT " + COLUMNS
            + " FROM config_dict_type WHERE dict_code = #{dictCode} AND is_deleted = 0 LIMIT 1")
    DictTypeRecord selectActiveByCode(@Param("dictCode") String dictCode);

    @Select("SELECT COUNT(*) FROM config_dict_type WHERE dict_code = #{dictCode} AND is_deleted = 0")
    int countActiveByCode(@Param("dictCode") String dictCode);

    @Insert("INSERT INTO config_dict_type (dict_code, dict_name, enable_status, remark, version, "
            + "is_deleted, delete_token, create_time, update_time) "
            + "VALUES (#{dictCode}, #{dictName}, #{enableStatus}, #{remark}, 0, 0, 0, "
            + "#{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(DictTypeRecord record);

    @Update("UPDATE config_dict_type SET dict_name = #{dictName}, enable_status = #{enableStatus}, "
            + "remark = #{remark}, version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{dictTypeId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateInfo(
            @Param("dictTypeId") long dictTypeId,
            @Param("expectedVersion") int expectedVersion,
            @Param("dictName") String dictName,
            @Param("enableStatus") int enableStatus,
            @Param("remark") String remark,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE config_dict_type SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{dictTypeId} AND version = #{expectedVersion} AND is_deleted = 0")
    int logicalDelete(
            @Param("dictTypeId") long dictTypeId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);
}
