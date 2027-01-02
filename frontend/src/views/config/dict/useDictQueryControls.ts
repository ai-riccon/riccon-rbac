import type { Ref } from 'vue';

import type { DictTypeItem } from '@/api/config-dict';
import type { useConfigDictStore } from '@/stores/config-dict';
import type { DictItemFilters, DictTypeFilters } from '@/stores/config-dict';
import {
  DICT_PAGING_OFFSET_MESSAGE,
  isPagingOffsetOverLimit,
  validateItemFilterValues,
} from '@/views/config/dict/configDictFormat';

export interface DictQueryControlsContext {
  store: ReturnType<typeof useConfigDictStore>;
  pageError: Ref<string>;
  clearPageFeedback: () => void;
  itemFilterErrors: Ref<{ itemLabel?: string; itemValue?: string }>;
}

/**
 * 字典管理查询与筛选控制：类型/字典项筛选、分页偏移保护、选中联动与字典项存在性刷新。
 */
export function useDictQueryControls(context: DictQueryControlsContext) {
  const { store, pageError, clearPageFeedback, itemFilterErrors } = context;

  async function reloadItemsAndExistence(): Promise<void> {
    const type = store.selectedType;
    if (!type) {
      return;
    }
    await Promise.all([
      store.loadDictItems(),
      store.loadItemExistence(type.dictTypeId),
    ]);
  }

  async function selectType(type: DictTypeItem): Promise<void> {
    clearPageFeedback();
    itemFilterErrors.value = {};
    await store.selectType(type);
  }

  async function queryTypes(filters: DictTypeFilters): Promise<void> {
    clearPageFeedback();
    store.setTypeFilters(filters);
    store.setTypePageNum(1);
    await store.loadDictTypes();
  }

  async function clearTypeFilters(): Promise<void> {
    clearPageFeedback();
    store.clearTypeFilters();
    store.setTypePageNum(1);
    await store.loadDictTypes();
  }

  async function removeTypeFilter(field: 'dictName' | 'dictCode' | 'enableStatus'): Promise<void> {
    clearPageFeedback();
    if (field === 'enableStatus') {
      store.setTypeFilters({ enableStatus: 'ALL' });
    } else if (field === 'dictName') {
      store.setTypeFilters({ dictName: '' });
    } else {
      store.setTypeFilters({ dictCode: '' });
    }
    store.setTypePageNum(1);
    await store.loadDictTypes();
  }

  async function changeTypePage(pageNum: number): Promise<void> {
    if (isPagingOffsetOverLimit(pageNum, store.typePageSize)) {
      pageError.value = DICT_PAGING_OFFSET_MESSAGE;
      return;
    }
    clearPageFeedback();
    store.setTypePageNum(pageNum);
    await store.loadDictTypes();
  }

  async function changeTypePageSize(pageSize: number): Promise<void> {
    clearPageFeedback();
    store.setTypePageSize(pageSize);
    await store.loadDictTypes();
  }

  async function queryItems(filters: DictItemFilters): Promise<void> {
    const errors = validateItemFilterValues(filters.itemLabel, filters.itemValue);
    if (errors.itemLabel || errors.itemValue) {
      itemFilterErrors.value = errors;
      return;
    }
    itemFilterErrors.value = {};
    clearPageFeedback();
    store.setItemFilters(filters);
    store.setItemPageNum(1);
    await store.loadDictItems();
  }

  async function clearItemFilters(): Promise<void> {
    itemFilterErrors.value = {};
    clearPageFeedback();
    store.clearItemFilters();
    store.setItemPageNum(1);
    await store.loadDictItems();
  }

  async function removeItemFilter(field: 'itemLabel' | 'itemValue'): Promise<void> {
    itemFilterErrors.value = {};
    clearPageFeedback();
    if (field === 'itemLabel') {
      store.setItemFilters({ itemLabel: '' });
    } else {
      store.setItemFilters({ itemValue: '' });
    }
    store.setItemPageNum(1);
    await store.loadDictItems();
  }

  async function changeItemPage(pageNum: number): Promise<void> {
    if (isPagingOffsetOverLimit(pageNum, store.itemPageSize)) {
      pageError.value = DICT_PAGING_OFFSET_MESSAGE;
      return;
    }
    clearPageFeedback();
    store.setItemPageNum(pageNum);
    await store.loadDictItems();
  }

  async function changeItemPageSize(pageSize: number): Promise<void> {
    clearPageFeedback();
    store.setItemPageSize(pageSize);
    await store.loadDictItems();
  }

  async function retryTypeLoad(): Promise<void> {
    clearPageFeedback();
    await store.loadDictTypes();
  }

  async function retryItems(): Promise<void> {
    await store.loadDictItems();
  }

  async function refreshPage(): Promise<void> {
    clearPageFeedback();
    await store.loadDictTypes();
    await reloadItemsAndExistence();
  }

  return {
    reloadItemsAndExistence,
    selectType,
    queryTypes,
    clearTypeFilters,
    removeTypeFilter,
    changeTypePage,
    changeTypePageSize,
    queryItems,
    clearItemFilters,
    removeItemFilter,
    changeItemPage,
    changeItemPageSize,
    retryTypeLoad,
    retryItems,
    refreshPage,
  };
}
