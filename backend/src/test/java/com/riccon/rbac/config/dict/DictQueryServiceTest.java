package com.riccon.rbac.config.dict;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.riccon.rbac.config.dict.application.DictItemPageView;
import com.riccon.rbac.config.dict.application.DictQueryService;
import com.riccon.rbac.config.dict.application.EnabledDictItemPageView;
import com.riccon.rbac.config.dict.domain.DictEnableStatus;
import com.riccon.rbac.config.dict.domain.DictItem;
import com.riccon.rbac.config.dict.domain.DictItemRepository;
import com.riccon.rbac.config.dict.domain.DictType;
import com.riccon.rbac.config.dict.domain.DictTypeRepository;
import com.riccon.rbac.platform.domain.ApiErrorCode;
import com.riccon.rbac.platform.domain.BusinessException;

/**
 * 字典查询应用服务单元测试：itemLabel 应用层包含筛选键集分批、itemValue 精确筛选、启用项过滤与分页边界。
 */
@ExtendWith(MockitoExtension.class)
class DictQueryServiceTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2027, 1, 1, 10, 0);

    @Mock
    private DictTypeRepository dictTypeRepository;

    @Mock
    private DictItemRepository dictItemRepository;

    private DictQueryService service;

    @BeforeEach
    void setUp() {
        service = new DictQueryService(dictTypeRepository, dictItemRepository);
    }

    @Test
    @Tag("AC-CONFIG-01-04")
    void listDictItemsWithoutLabelUsesDatabasePagingAndItemValueFilter() {
        when(dictTypeRepository.findActiveById(12L))
                .thenReturn(Optional.of(new DictType(12L, "user_status", "用户状态",
                        DictEnableStatus.ENABLED, "", 0, BASE_TIME)));
        when(dictItemRepository.countActiveFiltered(12L, "1")).thenReturn(2L);
        List<DictItem> rows = List.of(
                item(101L, 12L, "1", "启用", 1, DictEnableStatus.ENABLED, 0),
                item(102L, 12L, "1", "启用B", 2, DictEnableStatus.DISABLED, 1));
        when(dictItemRepository.findActivePageByType(12L, "1", 0, 20)).thenReturn(rows);

        DictItemPageView page = service.listDictItems("12", null, "1", 1, 20);

        assertThat(page.total()).isEqualTo(2);
        assertThat(page.list()).hasSize(2);
        assertThat(page.list().get(0).itemValue()).isEqualTo("1");
        assertThat(page.list().get(0).enableStatus()).isEqualTo("ENABLED");
        assertThat(page.list().get(1).enableStatus()).isEqualTo("DISABLED");
    }

    @Test
    @Tag("AC-CONFIG-01-04")
    void listDictItemsWithLabelFiltersAllBatchesWithoutTruncation() {
        when(dictTypeRepository.findActiveById(12L))
                .thenReturn(Optional.of(new DictType(12L, "user_status", "用户状态",
                        DictEnableStatus.ENABLED, "", 0, BASE_TIME)));
        List<DictItem> firstBatch = new ArrayList<>();
        firstBatch.add(item(1L, 12L, "v1", "已启用用户", 1, DictEnableStatus.ENABLED, 0));
        for (long id = 2; id <= 200; id++) {
            firstBatch.add(item(id, 12L, "v" + id, "其他" + id, (int) id, DictEnableStatus.ENABLED, 0));
        }
        List<DictItem> secondBatch = List.of(
                item(201L, 12L, "v201", "启用中用户", 201, DictEnableStatus.ENABLED, 0));
        when(dictItemRepository.findActiveByTypeAfter(
                eq(12L), isNull(), anyInt(), anyLong(), eq(200)))
                .thenReturn(firstBatch, secondBatch);

        DictItemPageView page = service.listDictItems("12", "启用", null, 1, 20);

        assertThat(page.total()).isEqualTo(2);
        assertThat(page.list()).extracting("itemValue").containsExactly("v1", "v201");
        verify(dictItemRepository).findActiveByTypeAfter(12L, null, 0, 0L, 200);
        verify(dictItemRepository).findActiveByTypeAfter(12L, null, 200, 200L, 200);
    }

    @Test
    @Tag("AC-CONFIG-01-04")
    void listDictItemsWithLabelKeepsItemValueAndPaging() {
        when(dictTypeRepository.findActiveById(12L))
                .thenReturn(Optional.of(new DictType(12L, "user_status", "用户状态",
                        DictEnableStatus.ENABLED, "", 0, BASE_TIME)));
        List<DictItem> batch = List.of(
                item(2L, 12L, "v2", "启用2", 2, DictEnableStatus.ENABLED, 0));
        when(dictItemRepository.findActiveByTypeAfter(12L, "v2", 0, 0L, 200)).thenReturn(batch);

        DictItemPageView page = service.listDictItems("12", "启用", "v2", 1, 1);

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.list()).extracting("itemValue").containsExactly("v2");
    }

    @Test
    @Tag("AC-CONFIG-01-07")
    void getEnabledDictItemsReturnsEmptyWhenTypeMissingOrDisabled() {
        when(dictTypeRepository.findActiveByCode("unknown_type")).thenReturn(Optional.empty());
        EnabledDictItemPageView missing = service.getEnabledDictItems("unknown_type", 1, 20);
        assertThat(missing.total()).isZero();
        assertThat(missing.list()).isEmpty();
        verify(dictItemRepository, never()).countActiveEnabledByType(org.mockito.ArgumentMatchers.anyLong());

        when(dictTypeRepository.findActiveByCode("disabled_type"))
                .thenReturn(Optional.of(new DictType(8L, "disabled_type", "停用类型",
                        DictEnableStatus.DISABLED, "", 0, BASE_TIME)));
        EnabledDictItemPageView disabled = service.getEnabledDictItems("disabled_type", 1, 20);
        assertThat(disabled.total()).isZero();
        assertThat(disabled.list()).isEmpty();
    }

    @Test
    @Tag("AC-CONFIG-01-07")
    void getEnabledDictItemsReturnsEnabledItemsOnly() {
        when(dictTypeRepository.findActiveByCode("user_status"))
                .thenReturn(Optional.of(new DictType(8L, "user_status", "用户状态",
                        DictEnableStatus.ENABLED, "", 0, BASE_TIME)));
        when(dictItemRepository.countActiveEnabledByType(8L)).thenReturn(1L);
        when(dictItemRepository.findActiveEnabledPageByType(8L, 0, 20)).thenReturn(List.of(
                item(1L, 8L, "1", "启用", 1, DictEnableStatus.ENABLED, 0)));

        EnabledDictItemPageView page = service.getEnabledDictItems("user_status", 1, 20);

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.list()).singleElement().satisfies(item -> {
            assertThat(item.itemValue()).isEqualTo("1");
            assertThat(item.itemLabel()).isEqualTo("启用");
            assertThat(item.displayOrder()).isEqualTo(1);
        });
    }

    @Test
    @Tag("AC-CONFIG-01-01")
    void listDictItemsRejectsInvalidPagingAndMissingType() {
        assertThatThrownBy(() -> service.listDictItems("12", null, null, 1, 201))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_INVALID_PARAM);
        when(dictTypeRepository.findActiveById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.listDictItems("99", null, null, 1, 20))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ApiErrorCode.COMMON_NOT_FOUND);
    }

    private DictItem item(long id, long typeId, String value, String label, int order,
            DictEnableStatus status, int version) {
        return new DictItem(id, typeId, value, label, order, status, version, BASE_TIME);
    }
}
