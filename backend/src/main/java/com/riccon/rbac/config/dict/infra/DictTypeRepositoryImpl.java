package com.riccon.rbac.config.dict.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.config.dict.domain.DictEnableStatus;
import com.riccon.rbac.config.dict.domain.DictType;
import com.riccon.rbac.config.dict.domain.DictTypeRepository;

/**
 * 基于 MyBatis 的字典类型仓储实现：负责 PO/领域对象转换与逻辑删除 SQL 执行。
 */
@Repository
public class DictTypeRepositoryImpl implements DictTypeRepository {

    private final DictTypeMapper dictTypeMapper;

    public DictTypeRepositoryImpl(DictTypeMapper dictTypeMapper) {
        this.dictTypeMapper = dictTypeMapper;
    }

    @Override
    public long countActive(String dictName, String dictCode, DictEnableStatus enableStatus) {
        return dictTypeMapper.countActive(
                dictName, dictCode, enableStatus == null ? null : enableStatus.code());
    }

    @Override
    public List<DictType> findActivePage(
            String dictName, String dictCode, DictEnableStatus enableStatus, int offset, int limit) {
        List<DictTypeRecord> records = dictTypeMapper.selectActivePage(
                dictName, dictCode, enableStatus == null ? null : enableStatus.code(), offset, limit);
        List<DictType> types = new ArrayList<>();
        if (records == null) {
            return types;
        }
        for (DictTypeRecord record : records) {
            types.add(toDomain(record));
        }
        return types;
    }

    @Override
    public Optional<DictType> findActiveById(long dictTypeId) {
        DictTypeRecord record = dictTypeMapper.selectActiveById(dictTypeId);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public Optional<DictType> findActiveByIdForUpdate(long dictTypeId) {
        DictTypeRecord record = dictTypeMapper.selectActiveByIdForUpdate(dictTypeId);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public Optional<DictType> findActiveByCode(String dictCode) {
        DictTypeRecord record = dictTypeMapper.selectActiveByCode(dictCode);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public boolean existsActiveByCode(String dictCode) {
        return dictTypeMapper.countActiveByCode(dictCode) > 0;
    }

    @Override
    public long insert(DictType dictType) {
        DictTypeRecord record = new DictTypeRecord();
        record.setDictCode(dictType.dictCode());
        record.setDictName(dictType.dictName());
        record.setEnableStatus(dictType.enableStatus().code());
        record.setRemark(dictType.remark());
        record.setCreateTime(dictType.createTime());
        record.setUpdateTime(dictType.createTime());
        dictTypeMapper.insert(record);
        return record.getId() == null ? 0L : record.getId();
    }

    @Override
    public boolean updateInfo(
            long dictTypeId,
            int expectedVersion,
            String dictName,
            DictEnableStatus enableStatus,
            String remark,
            LocalDateTime updateTime) {
        return dictTypeMapper.updateInfo(
                dictTypeId, expectedVersion, dictName, enableStatus.code(), remark, updateTime) == 1;
    }

    @Override
    public boolean logicalDelete(long dictTypeId, int expectedVersion, LocalDateTime updateTime) {
        return dictTypeMapper.logicalDelete(dictTypeId, expectedVersion, updateTime) == 1;
    }

    private DictType toDomain(DictTypeRecord record) {
        return new DictType(
                record.getId() == null ? 0L : record.getId(),
                record.getDictCode() == null ? "" : record.getDictCode(),
                record.getDictName() == null ? "" : record.getDictName(),
                DictEnableStatus.fromCode(record.getEnableStatus() == null ? 1 : record.getEnableStatus()),
                record.getRemark() == null ? "" : record.getRemark(),
                record.getVersion() == null ? 0 : record.getVersion(),
                record.getCreateTime());
    }
}
