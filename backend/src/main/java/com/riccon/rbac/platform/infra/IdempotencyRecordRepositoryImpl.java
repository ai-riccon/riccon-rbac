package com.riccon.rbac.platform.infra;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.platform.domain.IdempotencyRecord;
import com.riccon.rbac.platform.domain.IdempotencyRecordRepository;

/**
 * 基于 MyBatis 的幂等记录仓储实现。
 */
@Repository
public class IdempotencyRecordRepositoryImpl implements IdempotencyRecordRepository {

    private final IdempotencyRecordMapper idempotencyRecordMapper;

    public IdempotencyRecordRepositoryImpl(IdempotencyRecordMapper idempotencyRecordMapper) {
        this.idempotencyRecordMapper = idempotencyRecordMapper;
    }

    @Override
    public Optional<IdempotencyRecord> find(String interfaceCode, String idempotencyKey) {
        IdempotencyRecordRow row = idempotencyRecordMapper.selectOne(interfaceCode, idempotencyKey);
        if (row == null) {
            return Optional.empty();
        }
        return Optional.of(new IdempotencyRecord(
                row.getInterfaceCode(),
                row.getIdempotencyKey(),
                row.getRequestHash(),
                row.getResponseStatus() == null ? 200 : row.getResponseStatus(),
                row.getResponseSnapshot(),
                row.getExpireTime()));
    }

    @Override
    public void insert(IdempotencyRecord record) {
        idempotencyRecordMapper.insert(
                record.interfaceCode(),
                record.idempotencyKey(),
                record.requestHash(),
                record.responseStatus(),
                record.responseSnapshot(),
                record.expireTime());
    }

    @Override
    public int deleteExpiredByKey(String interfaceCode, String idempotencyKey, LocalDateTime now) {
        return idempotencyRecordMapper.deleteExpiredByKey(interfaceCode, idempotencyKey, now);
    }

    @Override
    public int deleteExpiredBefore(LocalDateTime now) {
        return idempotencyRecordMapper.deleteExpiredBatch(now);
    }
}
