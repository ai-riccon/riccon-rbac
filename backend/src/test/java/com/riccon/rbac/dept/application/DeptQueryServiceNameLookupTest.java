package com.riccon.rbac.dept.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.riccon.rbac.dept.domain.DeptNode;
import com.riccon.rbac.dept.domain.DeptNodeRepository;

class DeptQueryServiceNameLookupTest {

    @Test
    void findActiveDeptNamesReturnsOnlyRequestedActiveDepts() {
        DeptNodeRepository repository = mock(DeptNodeRepository.class);
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        when(repository.findAllActive()).thenReturn(List.of(
                new DeptNode(1L, 0L, "根部门", 1, "", true, 0, now),
                new DeptNode(2L, 1L, "研发部", 1, "", false, 0, now),
                new DeptNode(3L, 1L, "市场部", 2, "", false, 0, now)));
        DeptQueryService service = new DeptQueryService(repository);
        Map<Long, String> names = service.findActiveDeptNames(List.of(2L, 3L, 99L));
        assertThat(names).containsEntry(2L, "研发部").containsEntry(3L, "市场部").doesNotContainKey(99L);
        assertThat(service.findActiveDeptNames(null)).isEmpty();
        assertThat(service.findActiveDeptNames(List.of())).isEmpty();
    }
}
