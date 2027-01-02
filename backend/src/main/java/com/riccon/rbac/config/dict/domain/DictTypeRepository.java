package com.riccon.rbac.config.dict.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 字典类型仓储接口：定义按名称/编码/状态分页、按标识/编码查询与写入逻辑删除能力。
 */
public interface DictTypeRepository {

    long countActive(String dictName, String dictCode, DictEnableStatus enableStatus);

    List<DictType> findActivePage(
            String dictName, String dictCode, DictEnableStatus enableStatus, int offset, int limit);

    Optional<DictType> findActiveById(long dictTypeId);

    Optional<DictType> findActiveByIdForUpdate(long dictTypeId);

    Optional<DictType> findActiveByCode(String dictCode);

    boolean existsActiveByCode(String dictCode);

    long insert(DictType dictType);

    boolean updateInfo(
            long dictTypeId,
            int expectedVersion,
            String dictName,
            DictEnableStatus enableStatus,
            String remark,
            LocalDateTime updateTime);

    boolean logicalDelete(long dictTypeId, int expectedVersion, LocalDateTime updateTime);
}
