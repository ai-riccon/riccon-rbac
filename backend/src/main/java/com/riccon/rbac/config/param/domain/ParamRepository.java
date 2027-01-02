package com.riccon.rbac.config.param.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 参数仓储接口：仅访问 config_param，读取默认过滤 is_deleted=0，写操作使用乐观锁 version 条件更新。
 */
public interface ParamRepository {

    long countActive(String paramName, String paramCode, ParamEnableStatus enableStatus);

    List<Param> findActivePage(
            String paramName, String paramCode, ParamEnableStatus enableStatus, int offset, int limit);

    Optional<Param> findActiveById(long paramId);

    Optional<Param> findActiveByCode(String paramCode);

    boolean existsActiveByCode(String paramCode);

    long insert(Param param);

    boolean updateInfo(
            long paramId,
            int expectedVersion,
            String paramName,
            String paramValue,
            String remark,
            LocalDateTime updateTime);

    boolean updateStatus(
            long paramId, int expectedVersion, ParamEnableStatus enableStatus, LocalDateTime updateTime);

    boolean logicalDelete(long paramId, int expectedVersion, LocalDateTime updateTime);
}
