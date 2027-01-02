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
 * config_dict_item 数据访问接口：全部 SQL 参数化、显式列名，SQL 不使用 LIKE 或函数，仅访问本子域独占表。
 */
@Mapper
public interface DictItemMapper {

    String COLUMNS = "id, dict_type_id AS dictTypeId, item_value AS itemValue, item_label AS itemLabel, "
            + "display_order AS displayOrder, enable_status AS enableStatus, version, "
            + "is_deleted AS isDeleted, delete_token AS deleteToken, "
            + "create_time AS createTime, update_time AS updateTime";

    @Select("SELECT COUNT(*) FROM config_dict_item WHERE is_deleted = 0 AND dict_type_id = #{dictTypeId}")
    long countActiveByType(@Param("dictTypeId") long dictTypeId);

    @Select("<script>SELECT COUNT(*) FROM config_dict_item "
            + "WHERE is_deleted = 0 AND dict_type_id = #{dictTypeId}"
            + "<if test='itemValue != null'> AND item_value = #{itemValue}</if></script>")
    long countActiveFiltered(@Param("dictTypeId") long dictTypeId, @Param("itemValue") String itemValue);

    @Select("<script>SELECT " + COLUMNS + " FROM config_dict_item "
            + "WHERE is_deleted = 0 AND dict_type_id = #{dictTypeId}"
            + "<if test='itemValue != null'> AND item_value = #{itemValue}</if>"
            + " ORDER BY display_order ASC, id ASC LIMIT #{limit} OFFSET #{offset}</script>")
    List<DictItemRecord> selectActivePageByType(
            @Param("dictTypeId") long dictTypeId,
            @Param("itemValue") String itemValue,
            @Param("offset") int offset,
            @Param("limit") int limit);

    /**
     * 按 (display_order, id) 键集读取下一批未删除字典项，供 itemLabel 应用层包含筛选分批遍历。
     */
    @Select("<script>SELECT " + COLUMNS + " FROM config_dict_item "
            + "WHERE is_deleted = 0 AND dict_type_id = #{dictTypeId}"
            + "<if test='itemValue != null'> AND item_value = #{itemValue}</if>"
            + " AND (display_order, id) &gt; (#{lastDisplayOrder}, #{lastItemId})"
            + " ORDER BY display_order ASC, id ASC LIMIT #{limit}</script>")
    List<DictItemRecord> selectActiveByTypeAfter(
            @Param("dictTypeId") long dictTypeId,
            @Param("itemValue") String itemValue,
            @Param("lastDisplayOrder") int lastDisplayOrder,
            @Param("lastItemId") long lastItemId,
            @Param("limit") int limit);

    @Select("SELECT " + COLUMNS + " FROM config_dict_item WHERE id = #{dictItemId} AND is_deleted = 0 LIMIT 1")
    DictItemRecord selectActiveById(@Param("dictItemId") long dictItemId);

    @Select("<script>SELECT COUNT(*) FROM config_dict_item "
            + "WHERE is_deleted = 0 AND dict_type_id = #{dictTypeId} AND item_value = #{itemValue}"
            + "<if test='excludeItemId != null'> AND id != #{excludeItemId}</if></script>")
    int countActiveByValue(
            @Param("dictTypeId") long dictTypeId,
            @Param("itemValue") String itemValue,
            @Param("excludeItemId") Long excludeItemId);

    @Insert("INSERT INTO config_dict_item (dict_type_id, item_value, item_label, display_order, "
            + "enable_status, version, is_deleted, delete_token, create_time, update_time) "
            + "VALUES (#{dictTypeId}, #{itemValue}, #{itemLabel}, #{displayOrder}, #{enableStatus}, "
            + "0, 0, 0, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insert(DictItemRecord record);

    @Update("UPDATE config_dict_item SET item_value = #{itemValue}, item_label = #{itemLabel}, "
            + "display_order = #{displayOrder}, enable_status = #{enableStatus}, "
            + "version = version + 1, update_time = #{updateTime} "
            + "WHERE id = #{dictItemId} AND version = #{expectedVersion} AND is_deleted = 0")
    int updateInfo(
            @Param("dictItemId") long dictItemId,
            @Param("expectedVersion") int expectedVersion,
            @Param("itemValue") String itemValue,
            @Param("itemLabel") String itemLabel,
            @Param("displayOrder") int displayOrder,
            @Param("enableStatus") int enableStatus,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE config_dict_item SET is_deleted = 1, delete_token = id, version = version + 1, "
            + "update_time = #{updateTime} "
            + "WHERE id = #{dictItemId} AND version = #{expectedVersion} AND is_deleted = 0")
    int logicalDelete(
            @Param("dictItemId") long dictItemId,
            @Param("expectedVersion") int expectedVersion,
            @Param("updateTime") LocalDateTime updateTime);

    @Select("SELECT COUNT(*) FROM config_dict_item WHERE is_deleted = 0 "
            + "AND dict_type_id = #{dictTypeId} AND enable_status = 1")
    long countActiveEnabledByType(@Param("dictTypeId") long dictTypeId);

    @Select("SELECT " + COLUMNS + " FROM config_dict_item WHERE is_deleted = 0 "
            + "AND dict_type_id = #{dictTypeId} AND enable_status = 1 "
            + "ORDER BY display_order ASC, id ASC LIMIT #{limit} OFFSET #{offset}")
    List<DictItemRecord> selectActiveEnabledPageByType(
            @Param("dictTypeId") long dictTypeId,
            @Param("offset") int offset,
            @Param("limit") int limit);
}
