package com.riccon.rbac.config.param.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.config.param.domain.Param;
import com.riccon.rbac.config.param.domain.ParamEnableStatus;
import com.riccon.rbac.config.param.domain.ParamRepository;

/**
 * 基于 MyBatis 的参数仓储实现：负责 PO/领域对象转换、逻辑删除与乐观锁条件更新 SQL 执行。
 */
@Repository
public class ParamRepositoryImpl implements ParamRepository {

    private final ParamMapper paramMapper;

    public ParamRepositoryImpl(ParamMapper paramMapper) {
        this.paramMapper = paramMapper;
    }

    @Override
    public long countActive(String paramName, String paramCode, ParamEnableStatus enableStatus) {
        return paramMapper.countActive(
                paramName, paramCode, enableStatus == null ? null : enableStatus.code());
    }

    @Override
    public List<Param> findActivePage(
            String paramName, String paramCode, ParamEnableStatus enableStatus, int offset, int limit) {
        List<ParamRecord> records = paramMapper.selectActivePage(
                paramName, paramCode, enableStatus == null ? null : enableStatus.code(), offset, limit);
        List<Param> params = new ArrayList<>();
        if (records == null) {
            return params;
        }
        for (ParamRecord record : records) {
            params.add(toDomain(record));
        }
        return params;
    }

    @Override
    public Optional<Param> findActiveById(long paramId) {
        ParamRecord record = paramMapper.selectActiveById(paramId);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public Optional<Param> findActiveByCode(String paramCode) {
        ParamRecord record = paramMapper.selectActiveByCode(paramCode);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public boolean existsActiveByCode(String paramCode) {
        return paramMapper.countActiveByCode(paramCode) > 0;
    }

    @Override
    public long insert(Param param) {
        ParamRecord record = new ParamRecord();
        record.setParamCode(param.paramCode());
        record.setParamName(param.paramName());
        record.setParamValue(param.paramValue());
        record.setEnableStatus(param.enableStatus().code());
        record.setRemark(param.remark());
        record.setCreateTime(param.createTime());
        record.setUpdateTime(param.createTime());
        paramMapper.insert(record);
        return record.getId() == null ? 0L : record.getId();
    }

    @Override
    public boolean updateInfo(
            long paramId,
            int expectedVersion,
            String paramName,
            String paramValue,
            String remark,
            LocalDateTime updateTime) {
        return paramMapper.updateInfo(
                paramId, expectedVersion, paramName, paramValue, remark, updateTime) == 1;
    }

    @Override
    public boolean updateStatus(
            long paramId, int expectedVersion, ParamEnableStatus enableStatus, LocalDateTime updateTime) {
        return paramMapper.updateStatus(
                paramId, expectedVersion, enableStatus.code(), updateTime) == 1;
    }

    @Override
    public boolean logicalDelete(long paramId, int expectedVersion, LocalDateTime updateTime) {
        return paramMapper.logicalDelete(paramId, expectedVersion, updateTime) == 1;
    }

    private Param toDomain(ParamRecord record) {
        return new Param(
                record.getId() == null ? 0L : record.getId(),
                record.getParamCode() == null ? "" : record.getParamCode(),
                record.getParamName() == null ? "" : record.getParamName(),
                record.getParamValue() == null ? "" : record.getParamValue(),
                ParamEnableStatus.fromCode(record.getEnableStatus() == null ? 1 : record.getEnableStatus()),
                record.getRemark() == null ? "" : record.getRemark(),
                record.getVersion() == null ? 0 : record.getVersion(),
                record.getCreateTime());
    }
}
