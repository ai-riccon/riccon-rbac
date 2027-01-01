package com.riccon.rbac.role.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.riccon.rbac.role.domain.DeptDataScopeReferenceRepository;

/**
 * IF-ROLE-14 部门被角色自定义数据范围引用校验实现单元测试：Mockito 隔离仓储，覆盖存在/不存在与非法部门标识边界。
 */
@ExtendWith(MockitoExtension.class)
class DeptDataScopeReferenceServiceTest {

    @Mock
    private DeptDataScopeReferenceRepository deptDataScopeReferenceRepository;

    private DeptDataScopeReferenceService service;

    @BeforeEach
    void setUp() {
        service = new DeptDataScopeReferenceService(deptDataScopeReferenceRepository);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void existsActiveReferenceByDeptIdReturnsTrueWhenRepositoryCountPositive() {
        when(deptDataScopeReferenceRepository.countActiveReferencesByDeptId(8L)).thenReturn(3L);

        boolean exists = service.existsActiveReferenceByDeptId(8L);

        assertThat(exists).isTrue();
        verify(deptDataScopeReferenceRepository).countActiveReferencesByDeptId(8L);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void existsActiveReferenceByDeptIdReturnsFalseWhenRepositoryCountZero() {
        when(deptDataScopeReferenceRepository.countActiveReferencesByDeptId(12L)).thenReturn(0L);

        boolean exists = service.existsActiveReferenceByDeptId(12L);

        assertThat(exists).isFalse();
        verify(deptDataScopeReferenceRepository).countActiveReferencesByDeptId(12L);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void existsActiveReferenceByDeptIdReturnsFalseForZeroDeptIdWithoutQuery() {
        boolean exists = service.existsActiveReferenceByDeptId(0L);

        assertThat(exists).isFalse();
        verifyNoInteractions(deptDataScopeReferenceRepository);
    }

    @Test
    @Tag("AC-DEPT-01-07")
    void existsActiveReferenceByDeptIdReturnsFalseForNegativeDeptIdWithoutQuery() {
        boolean exists = service.existsActiveReferenceByDeptId(-1L);

        assertThat(exists).isFalse();
        verifyNoInteractions(deptDataScopeReferenceRepository);
    }
}
