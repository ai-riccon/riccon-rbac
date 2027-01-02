package com.riccon.rbac.config.dict.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 字典项仓储接口：定义类型下字典项存在性统计、精确/包含筛选分页、启用项读取与写入逻辑删除能力。
 */
public interface DictItemRepository {

    long countActiveByType(long dictTypeId);

    long countActiveFiltered(long dictTypeId, String itemValue);

    List<DictItem> findActivePageByType(long dictTypeId, String itemValue, int offset, int limit);

    List<DictItem> findActiveByTypeAfter(
            long dictTypeId, String itemValue, int lastDisplayOrder, long lastItemId, int limit);

    Optional<DictItem> findActiveById(long dictItemId);

    boolean existsActiveByValue(long dictTypeId, String itemValue, Long excludeItemId);

    long insert(DictItem dictItem);

    boolean updateInfo(
            long dictItemId,
            int expectedVersion,
            String itemValue,
            String itemLabel,
            int displayOrder,
            DictEnableStatus enableStatus,
            LocalDateTime updateTime);

    boolean logicalDelete(long dictItemId, int expectedVersion, LocalDateTime updateTime);

    long countActiveEnabledByType(long dictTypeId);

    List<DictItem> findActiveEnabledPageByType(long dictTypeId, int offset, int limit);
}
