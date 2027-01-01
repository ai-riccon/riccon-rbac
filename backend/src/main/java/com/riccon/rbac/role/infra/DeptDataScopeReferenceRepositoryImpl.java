package com.riccon.rbac.role.infra;

import org.springframework.stereotype.Repository;

import com.riccon.rbac.role.domain.DeptDataScopeReferenceRepository;

/**
 * 部门被角色自定义数据范围引用校验仓储实现：委托 DeptDataScopeReferenceMapper 统计未删除引用。
 */
@Repository
public class DeptDataScopeReferenceRepositoryImpl implements DeptDataScopeReferenceRepository {

    private final DeptDataScopeReferenceMapper deptDataScopeReferenceMapper;

    public DeptDataScopeReferenceRepositoryImpl(DeptDataScopeReferenceMapper deptDataScopeReferenceMapper) {
        this.deptDataScopeReferenceMapper = deptDataScopeReferenceMapper;
    }

    @Override
    public long countActiveReferencesByDeptId(long deptId) {
        return deptDataScopeReferenceMapper.countActiveReferencesByDeptId(deptId);
    }
}
