package com.riccon.rbac.config.dict.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.config.dict.domain.DictEnableStatus;
import com.riccon.rbac.config.dict.domain.DictItem;
import com.riccon.rbac.config.dict.domain.DictItemRepository;

/**
 * 基于 MyBatis 的字典项仓储实现：负责 PO/领域对象转换、键集分批查询与逻辑删除 SQL 执行。
 */
@Repository
public class DictItemRepositoryImpl implements DictItemRepository {

    private final DictItemMapper dictItemMapper;

    public DictItemRepositoryImpl(DictItemMapper dictItemMapper) {
        this.dictItemMapper = dictItemMapper;
    }

    @Override
    public long countActiveByType(long dictTypeId) {
        return dictItemMapper.countActiveByType(dictTypeId);
    }

    @Override
    public long countActiveFiltered(long dictTypeId, String itemValue) {
        return dictItemMapper.countActiveFiltered(dictTypeId, itemValue);
    }

    @Override
    public List<DictItem> findActivePageByType(
            long dictTypeId, String itemValue, int offset, int limit) {
        return toDomainList(dictItemMapper.selectActivePageByType(dictTypeId, itemValue, offset, limit));
    }

    @Override
    public List<DictItem> findActiveByTypeAfter(
            long dictTypeId, String itemValue, int lastDisplayOrder, long lastItemId, int limit) {
        return toDomainList(dictItemMapper.selectActiveByTypeAfter(
                dictTypeId, itemValue, lastDisplayOrder, lastItemId, limit));
    }

    @Override
    public Optional<DictItem> findActiveById(long dictItemId) {
        DictItemRecord record = dictItemMapper.selectActiveById(dictItemId);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public boolean existsActiveByValue(long dictTypeId, String itemValue, Long excludeItemId) {
        return dictItemMapper.countActiveByValue(dictTypeId, itemValue, excludeItemId) > 0;
    }

    @Override
    public long insert(DictItem dictItem) {
        DictItemRecord record = new DictItemRecord();
        record.setDictTypeId(dictItem.dictTypeId());
        record.setItemValue(dictItem.itemValue());
        record.setItemLabel(dictItem.itemLabel());
        record.setDisplayOrder(dictItem.displayOrder());
        record.setEnableStatus(dictItem.enableStatus().code());
        record.setCreateTime(dictItem.createTime());
        record.setUpdateTime(dictItem.createTime());
        dictItemMapper.insert(record);
        return record.getId() == null ? 0L : record.getId();
    }

    @Override
    public boolean updateInfo(
            long dictItemId,
            int expectedVersion,
            String itemValue,
            String itemLabel,
            int displayOrder,
            DictEnableStatus enableStatus,
            LocalDateTime updateTime) {
        return dictItemMapper.updateInfo(
                dictItemId, expectedVersion, itemValue, itemLabel, displayOrder,
                enableStatus.code(), updateTime) == 1;
    }

    @Override
    public boolean logicalDelete(long dictItemId, int expectedVersion, LocalDateTime updateTime) {
        return dictItemMapper.logicalDelete(dictItemId, expectedVersion, updateTime) == 1;
    }

    @Override
    public long countActiveEnabledByType(long dictTypeId) {
        return dictItemMapper.countActiveEnabledByType(dictTypeId);
    }

    @Override
    public List<DictItem> findActiveEnabledPageByType(long dictTypeId, int offset, int limit) {
        return toDomainList(dictItemMapper.selectActiveEnabledPageByType(dictTypeId, offset, limit));
    }

    private List<DictItem> toDomainList(List<DictItemRecord> records) {
        List<DictItem> items = new ArrayList<>();
        if (records == null) {
            return items;
        }
        for (DictItemRecord record : records) {
            items.add(toDomain(record));
        }
        return items;
    }

    private DictItem toDomain(DictItemRecord record) {
        return new DictItem(
                record.getId() == null ? 0L : record.getId(),
                record.getDictTypeId() == null ? 0L : record.getDictTypeId(),
                record.getItemValue() == null ? "" : record.getItemValue(),
                record.getItemLabel() == null ? "" : record.getItemLabel(),
                record.getDisplayOrder() == null ? 0 : record.getDisplayOrder(),
                DictEnableStatus.fromCode(record.getEnableStatus() == null ? 1 : record.getEnableStatus()),
                record.getVersion() == null ? 0 : record.getVersion(),
                record.getCreateTime());
    }
}
