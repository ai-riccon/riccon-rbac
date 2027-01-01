package com.riccon.rbac.user.infra;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * user_init_marker 一次性初始化标记 Mapper。
 */
@Mapper
public interface UserInitMarkerMapper {

    @Select("SELECT COUNT(*) FROM user_init_marker WHERE marker_code = #{markerCode}")
    int countByMarkerCode(@Param("markerCode") String markerCode);

    @Insert("INSERT INTO user_init_marker (marker_code, initialized_time, version) "
            + "VALUES (#{markerCode}, #{initializedTime}, 0)")
    int insert(@Param("markerCode") String markerCode, @Param("initializedTime") LocalDateTime initializedTime);
}
