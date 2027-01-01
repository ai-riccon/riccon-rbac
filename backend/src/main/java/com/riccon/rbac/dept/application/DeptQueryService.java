package com.riccon.rbac.dept.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riccon.rbac.dept.api.DeptQueryApi;
import com.riccon.rbac.dept.domain.DeptNodeRepository;
import com.riccon.rbac.dept.domain.DeptTree;

/**
 * IF-DEPT-05 部门层级与子树查询实现：读取 dept_node 未删除节点并在内存中构建层级视图。
 */
@Service
public class DeptQueryService implements DeptQueryApi {

    private final DeptNodeRepository deptNodeRepository;

    public DeptQueryService(DeptNodeRepository deptNodeRepository) {
        this.deptNodeRepository = deptNodeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsActive(long deptId) {
        return deptId > 0L && deptNodeRepository.findById(deptId).isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSelfOrDescendant(long ancestorDeptId, long deptId) {
        if (ancestorDeptId <= 0L || deptId <= 0L) {
            return false;
        }
        DeptTree tree = new DeptTree(deptNodeRepository.findAllActive());
        return tree.isSelfOrDescendant(ancestorDeptId, deptId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> listSelfAndDescendantIds(long deptId) {
        if (deptId <= 0L) {
            return List.of();
        }
        DeptTree tree = new DeptTree(deptNodeRepository.findAllActive());
        return tree.selfAndDescendantIds(deptId);
    }
}
