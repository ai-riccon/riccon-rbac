import type { Ref } from 'vue';

import {
  getDictTypeDetail,
  listDictItems,
  type DictItemItem,
  type DictTypeItem,
} from '@/api/config-dict';
import { isBusinessError } from '@/api/http';
import type { useConfigDictStore } from '@/stores/config-dict';
import {
  DICT_REPLAY_MESSAGE,
  mapDictWriteError,
  resolveDictFieldError,
  toCreateDictItemRequest,
  toCreateDictTypeRequest,
  toUpdateDictItemRequest,
  toUpdateDictTypeRequest,
  type DictFormErrors,
  type DictItemFormValues,
  type DictTypeFormValues,
} from '@/views/config/dict/configDictFormat';

export type DictConfirmKind = 'deleteType' | 'deleteItem' | 'disableType' | 'disableItem';

export interface DictConfirmState {
  kind: DictConfirmKind;
  targetName: string;
  type?: DictTypeItem;
  item?: DictItemItem;
}

export interface DictTypeDrawerState {
  mode: 'create' | 'edit';
  target: DictTypeItem | null;
}

export interface DictItemDrawerState {
  mode: 'create' | 'edit';
  target: DictItemItem | null;
}

export interface DictWriteActionsContext {
  store: ReturnType<typeof useConfigDictStore>;
  typeDrawer: Ref<DictTypeDrawerState | null>;
  itemDrawer: Ref<DictItemDrawerState | null>;
  typeDrawerKey: Ref<number>;
  itemDrawerKey: Ref<number>;
  confirmState: Ref<DictConfirmState | null>;
  drawerError: Ref<string>;
  drawerFieldErrors: Ref<DictFormErrors>;
  drawerShowRefresh: Ref<boolean>;
  drawerCanRetry: Ref<boolean>;
  confirmReturnFocus: Ref<HTMLElement | null>;
  pageError: Ref<string>;
  pageShowRefresh: Ref<boolean>;
  showPageRetry: Ref<boolean>;
  showStatus: (message: string) => void;
  clearPageFeedback: () => void;
  resetDrawerFeedback: () => void;
  handleUnauthorized: () => void;
  reloadItemsAndExistence: () => Promise<void>;
}

/**
 * 字典写操作与确认对话框流程：抽屉提交、100005 场景区分、失败重试、启停与删除确认及删除类型存在项联动。
 */
export function useDictWriteActions(context: DictWriteActionsContext) {
  const {
    store,
    typeDrawer,
    itemDrawer,
    typeDrawerKey,
    itemDrawerKey,
    confirmState,
    drawerError,
    drawerFieldErrors,
    drawerShowRefresh,
    drawerCanRetry,
    confirmReturnFocus,
    pageError,
    pageShowRefresh,
    showPageRetry,
    showStatus,
    clearPageFeedback,
    resetDrawerFeedback,
    handleUnauthorized,
    reloadItemsAndExistence,
  } = context;

  function applyWriteError(error: unknown, options: {
    hasVersion: boolean;
    hasInput: boolean;
    target: 'drawer' | 'page';
  }): void {
    const code = isBusinessError(error) ? error.code : -1;
    if (code === 100002) {
      handleUnauthorized();
    }
    if (options.target === 'page') {
      pageError.value = mapDictWriteError(code, options);
      pageShowRefresh.value = options.hasVersion && code === 100005;
      showPageRetry.value = code === -1;
      return;
    }
    const fieldError = resolveDictFieldError(code);
    if (fieldError.field) {
      drawerFieldErrors.value = { [fieldError.field]: fieldError.message };
      drawerError.value = '';
    } else {
      drawerError.value = mapDictWriteError(code, options);
    }
    drawerShowRefresh.value = options.hasVersion && code === 100005;
    drawerCanRetry.value = code === -1;
  }

  async function handleTypeSubmit(values: DictTypeFormValues): Promise<void> {
    const drawer = typeDrawer.value;
    if (!drawer || store.submitting) {
      return;
    }
    resetDrawerFeedback();
    try {
      if (drawer.mode === 'create') {
        const request = toCreateDictTypeRequest(values);
        const result = await store.createDictType(request);
        typeDrawer.value = null;
        showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已创建字典类型「${request.dictName}」。`);
      } else if (drawer.target) {
        const request = toUpdateDictTypeRequest(values, drawer.target.version);
        const result = await store.updateDictType(drawer.target.dictTypeId, request);
        typeDrawer.value = null;
        showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已保存字典类型「${request.dictName}」。`);
      }
      await store.loadDictTypes();
    } catch (error) {
      applyWriteError(error, { hasVersion: drawer.mode === 'edit', hasInput: true, target: 'drawer' });
    }
  }

  async function handleItemSubmit(values: DictItemFormValues): Promise<void> {
    const drawer = itemDrawer.value;
    const type = store.selectedType;
    if (!drawer || !type || store.submitting) {
      return;
    }
    resetDrawerFeedback();
    try {
      if (drawer.mode === 'create') {
        const request = toCreateDictItemRequest(values);
        const result = await store.createDictItem(type.dictTypeId, request);
        itemDrawer.value = null;
        showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已创建字典项「${request.itemLabel}」。`);
      } else if (drawer.target) {
        const request = toUpdateDictItemRequest(values, drawer.target.version);
        const result = await store.updateDictItem(drawer.target.dictItemId, request);
        itemDrawer.value = null;
        showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已保存字典项「${request.itemLabel}」。`);
      }
      await reloadItemsAndExistence();
    } catch (error) {
      applyWriteError(error, { hasVersion: drawer.mode === 'edit', hasInput: true, target: 'drawer' });
    }
  }

  async function retryDrawerWrite(): Promise<void> {
    const pending = store.pendingWrite;
    if (!pending) {
      return;
    }
    try {
      const retried = await store.retryPendingWrite();
      if (retried.type === 'createDictType' || retried.type === 'updateDictType') {
        typeDrawer.value = null;
        showStatus('写操作已重试成功。');
        await store.loadDictTypes();
      } else if (retried.type === 'createDictItem' || retried.type === 'updateDictItem') {
        itemDrawer.value = null;
        showStatus('写操作已重试成功。');
        await reloadItemsAndExistence();
      }
    } catch (error) {
      applyWriteError(error, {
        hasVersion: pending.type.startsWith('update'),
        hasInput: true,
        target: 'drawer',
      });
      if (pending.type.includes('Type') && store.pendingWrite === null) {
        await store.loadDictTypes();
      }
    }
  }

  async function findLatestItem(target: DictItemItem): Promise<DictItemItem | null> {
    const exact = await listDictItems(target.dictTypeId, {
      itemValue: target.itemValue,
      pageNum: 1,
      pageSize: 200,
    });
    const exactFound = exact.list.find((item) => item.dictItemId === target.dictItemId);
    if (exactFound) {
      return exactFound;
    }
    for (let pageNum = 1; pageNum <= 51; pageNum += 1) {
      const page = await listDictItems(target.dictTypeId, { pageNum, pageSize: 200 });
      const found = page.list.find((item) => item.dictItemId === target.dictItemId);
      if (found) {
        return found;
      }
      if (page.list.length < 200) {
        break;
      }
    }
    return null;
  }

  async function refreshDrawerData(): Promise<void> {
    const drawer = typeDrawer.value;
    const currentItemDrawer = itemDrawer.value;
    resetDrawerFeedback();
    try {
      if (drawer?.mode === 'edit' && drawer.target) {
        const latest = await getDictTypeDetail(drawer.target.dictTypeId);
        typeDrawer.value = { mode: 'edit', target: latest };
        typeDrawerKey.value += 1;
        if (store.selectedTypeId === latest.dictTypeId) {
          store.selectedType = latest;
        }
        await store.loadDictTypes();
      } else if (currentItemDrawer?.mode === 'edit' && currentItemDrawer.target) {
        const latest = await findLatestItem(currentItemDrawer.target);
        if (latest) {
          itemDrawer.value = { mode: 'edit', target: latest };
          itemDrawerKey.value += 1;
        } else {
          drawerError.value = mapDictWriteError(100004);
          drawerShowRefresh.value = false;
          drawerCanRetry.value = false;
        }
        await store.loadDictItems();
      }
    } catch (error) {
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'drawer' });
    }
  }

  async function enableType(type: DictTypeItem): Promise<void> {
    clearPageFeedback();
    try {
      const result = await store.updateDictType(type.dictTypeId, {
        dictCode: type.dictCode,
        dictName: type.dictName,
        enableStatus: 'ENABLED',
        remark: type.remark,
        version: type.version,
      });
      showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已启用字典类型「${type.dictName}」，按编码读取已恢复。`);
      await store.loadDictTypes();
    } catch (error) {
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'page' });
      await store.loadDictTypes();
    }
  }

  function rememberConfirmTrigger(): void {
    clearPageFeedback();
    confirmReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  }

  function openDisableType(type: DictTypeItem): void {
    rememberConfirmTrigger();
    confirmState.value = { kind: 'disableType', targetName: type.dictName, type };
  }

  function openDeleteType(type: DictTypeItem): void {
    rememberConfirmTrigger();
    confirmState.value = { kind: 'deleteType', targetName: type.dictName, type };
  }

  function openDisableItem(item: DictItemItem): void {
    rememberConfirmTrigger();
    confirmState.value = { kind: 'disableItem', targetName: item.itemLabel, item };
  }

  function openDeleteItem(item: DictItemItem): void {
    rememberConfirmTrigger();
    confirmState.value = { kind: 'deleteItem', targetName: item.itemLabel, item };
  }

  function cancelConfirm(): void {
    confirmState.value = null;
  }

  async function confirmDialogAction(): Promise<void> {
    const state = confirmState.value;
    if (!state || store.submitting) {
      return;
    }
    clearPageFeedback();
    try {
      if (state.kind === 'disableType' && state.type) {
        await disableType(state.type);
      } else if (state.kind === 'deleteType' && state.type) {
        await deleteType(state.type);
      } else if (state.kind === 'disableItem' && state.item) {
        await disableItem(state.item);
      } else if (state.kind === 'deleteItem' && state.item) {
        await deleteItem(state.item);
      }
    } catch (error) {
      confirmState.value = null;
      const code = isBusinessError(error) ? error.code : -1;
      if (state.kind === 'deleteType' && code === 160007 && state.type) {
        pageError.value = '存在字典项，不可删除。';
        await store.loadItemExistence(state.type.dictTypeId);
        return;
      }
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'page' });
    }
  }

  async function disableType(type: DictTypeItem): Promise<void> {
    const result = await store.updateDictType(type.dictTypeId, {
      dictCode: type.dictCode,
      dictName: type.dictName,
      enableStatus: 'DISABLED',
      remark: type.remark,
      version: type.version,
    });
    confirmState.value = null;
    showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已停用字典类型「${type.dictName}」。`);
    await store.loadDictTypes();
  }

  async function deleteType(type: DictTypeItem): Promise<void> {
    const result = await store.deleteDictType(type.dictTypeId, type.version);
    confirmState.value = null;
    showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已删除字典类型「${type.dictName}」。`);
    if (store.selectedTypeId === type.dictTypeId) {
      store.selectedTypeId = null;
      store.selectedType = null;
      store.itemList = [];
      store.itemTotal = 0;
    }
    await store.loadDictTypes();
  }

  async function disableItem(item: DictItemItem): Promise<void> {
    const result = await store.updateDictItem(item.dictItemId, {
      itemValue: item.itemValue,
      itemLabel: item.itemLabel,
      displayOrder: item.displayOrder,
      enableStatus: 'DISABLED',
      version: item.version,
    });
    confirmState.value = null;
    showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已停用字典项「${item.itemLabel}」。`);
    await reloadItemsAndExistence();
  }

  async function deleteItem(item: DictItemItem): Promise<void> {
    const result = await store.deleteDictItem(item.dictItemId, item.version);
    confirmState.value = null;
    showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已删除字典项「${item.itemLabel}」。`);
    await reloadItemsAndExistence();
  }

  async function enableItem(item: DictItemItem): Promise<void> {
    clearPageFeedback();
    try {
      const result = await store.updateDictItem(item.dictItemId, {
        itemValue: item.itemValue,
        itemLabel: item.itemLabel,
        displayOrder: item.displayOrder,
        enableStatus: 'ENABLED',
        version: item.version,
      });
      showStatus(result.replay ? DICT_REPLAY_MESSAGE : `已启用字典项「${item.itemLabel}」。`);
      await reloadItemsAndExistence();
    } catch (error) {
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'page' });
      await reloadItemsAndExistence();
    }
  }

  async function retryPageWrite(): Promise<void> {
    try {
      await store.retryPendingWrite();
      clearPageFeedback();
      showStatus('写操作已重试成功。');
      await store.loadDictTypes();
      await reloadItemsAndExistence();
    } catch (error) {
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'page' });
    }
  }

  return {
    handleTypeSubmit,
    handleItemSubmit,
    retryDrawerWrite,
    refreshDrawerData,
    enableType,
    openDisableType,
    openDeleteType,
    openDisableItem,
    openDeleteItem,
    cancelConfirm,
    confirmDialogAction,
    enableItem,
    retryPageWrite,
  };
}
