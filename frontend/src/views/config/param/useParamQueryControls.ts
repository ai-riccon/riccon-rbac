import type { Ref } from 'vue';

import type { ParamFilters } from '@/stores/config-param';
import type { useConfigParamStore } from '@/stores/config-param';
import {
  PARAM_PAGING_OFFSET_MESSAGE,
  isPagingOffsetOverLimit,
  validateParamFilterValues,
} from '@/views/config/param/configParamFormat';

export interface ParamQueryControlsContext {
  store: ReturnType<typeof useConfigParamStore>;
  pageError: Ref<string>;
  clearPageFeedback: () => void;
  filterErrors: Ref<{ paramName?: string; paramCode?: string }>;
}

/**
 * 参数管理查询与筛选控制：筛选校验、分页偏移保护、chips 移除与重试刷新。
 */
export function useParamQueryControls(context: ParamQueryControlsContext) {
  const { store, pageError, clearPageFeedback, filterErrors } = context;

  async function queryParams(filters: ParamFilters): Promise<void> {
    const errors = validateParamFilterValues(filters.paramName, filters.paramCode);
    if (errors.paramName || errors.paramCode) {
      filterErrors.value = errors;
      return;
    }
    filterErrors.value = {};
    clearPageFeedback();
    store.setFilters(filters);
    store.setPageNum(1);
    await store.loadParams();
  }

  async function clearFilters(): Promise<void> {
    filterErrors.value = {};
    clearPageFeedback();
    store.clearFilters();
    store.setPageNum(1);
    await store.loadParams();
  }

  async function removeFilter(field: 'paramName' | 'paramCode' | 'enableStatus'): Promise<void> {
    filterErrors.value = {};
    clearPageFeedback();
    if (field === 'enableStatus') {
      store.setFilters({ enableStatus: 'ALL' });
    } else if (field === 'paramName') {
      store.setFilters({ paramName: '' });
    } else {
      store.setFilters({ paramCode: '' });
    }
    store.setPageNum(1);
    await store.loadParams();
  }

  async function changePage(pageNum: number): Promise<void> {
    if (isPagingOffsetOverLimit(pageNum, store.pageSize)) {
      pageError.value = PARAM_PAGING_OFFSET_MESSAGE;
      return;
    }
    clearPageFeedback();
    store.setPageNum(pageNum);
    await store.loadParams();
  }

  async function changePageSize(pageSize: number): Promise<void> {
    clearPageFeedback();
    store.setPageSize(pageSize);
    await store.loadParams();
  }

  async function retryLoad(): Promise<void> {
    clearPageFeedback();
    await store.loadParams();
  }

  async function refreshPage(): Promise<void> {
    clearPageFeedback();
    await store.loadParams();
  }

  return {
    queryParams,
    clearFilters,
    removeFilter,
    changePage,
    changePageSize,
    retryLoad,
    refreshPage,
  };
}
