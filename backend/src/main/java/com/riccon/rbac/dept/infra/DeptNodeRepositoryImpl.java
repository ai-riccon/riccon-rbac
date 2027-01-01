package com.riccon.rbac.dept.infra;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.dept.domain.DeptNodeRepository;

/**
 * 基于 MyBatis 的部门仓储实现，负责持久化记录与领域对象转换及逻辑删除 SQL 执行。
 */
@Repository
public class DeptNodeRepositoryImpl implements DeptNodeRepository {

    private final DeptNodeMapper deptNodeMapper;

    public DeptNodeRepositoryImpl(DeptNodeMapper deptNodeMapper) {
        this.deptNodeMapper = deptNodeMapper;
    }

    @Override
    public List<DeptNode> findAllActive() {
        List<DeptNodeRecord> records = deptNodeMapper.selectAllActive();
        List<DeptNode> nodes = new ArrayList<>();
        if (records == null) {
            return nodes;
        }
        for (DeptNodeRecord record : records) {
            nodes.add(toDomain(record));
        }
        return nodes;
    }

    @Override
    public List<DeptNode> findAllActiveForUpdate() {
        List<DeptNodeRecord> records = deptNodeMapper.selectAllActiveForUpdate();
        List<DeptNode> nodes = new ArrayList<>();
        if (records == null) {
            return nodes;
        }
        for (DeptNodeRecord record : records) {
            nodes.add(toDomain(record));
        }
        return nodes;
    }

    @Override
    public Optional<DeptNode> findById(long deptId) {
        DeptNodeRecord record = deptNodeMapper.selectActiveById(deptId);
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public Optional<DeptNode> findRoot() {
        DeptNodeRecord record = deptNodeMapper.selectActiveRoot();
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public Optional<DeptNode> lockRootForUpdate() {
        DeptNodeRecord record = deptNodeMapper.selectActiveRootForUpdate();
        return record == null ? Optional.empty() : Optional.of(toDomain(record));
    }

    @Override
    public long insert(DeptNode node) {
        DeptNodeRecord record = new DeptNodeRecord();
        record.setParentId(node.parentId());
        record.setDeptName(node.deptName());
        record.setDisplayOrder(node.displayOrder());
        record.setRemark(node.remark());
        record.setIsRoot(node.root() ? 1 : 0);
        record.setVersion(node.version());
        record.setIsDeleted(0);
        record.setDeleteToken(0L);
        record.setCreateTime(node.createTime());
        record.setUpdateTime(node.createTime());
        deptNodeMapper.insert(record);
        return record.getId() == null ? 0L : record.getId();
    }

    @Override
    public boolean updateInfo(
            long deptId,
            int expectedVersion,
            long parentId,
            String deptName,
            int displayOrder,
            String remark,
            LocalDateTime updateTime) {
        return deptNodeMapper.updateInfo(
                deptId, expectedVersion, parentId, deptName, displayOrder, remark, updateTime) == 1;
    }

    @Override
    public boolean logicalDelete(long deptId, int expectedVersion, LocalDateTime updateTime) {
        return deptNodeMapper.logicalDelete(deptId, expectedVersion, updateTime) == 1;
    }

    private DeptNode toDomain(DeptNodeRecord record) {
        return new DeptNode(
                record.getId() == null ? 0L : record.getId(),
                record.getParentId() == null ? 0L : record.getParentId(),
                record.getDeptName() == null ? "" : record.getDeptName(),
                record.getDisplayOrder() == null ? 0 : record.getDisplayOrder(),
                record.getRemark() == null ? "" : record.getRemark(),
                record.getIsRoot() != null && record.getIsRoot() == 1,
                record.getVersion() == null ? 0 : record.getVersion(),
                record.getCreateTime());
    }
}
