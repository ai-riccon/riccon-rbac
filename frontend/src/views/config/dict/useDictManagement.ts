import { computed, getCurrentInstance, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import type { Router } from 'vue-router';

import type { DictItemItem, DictTypeItem } from '@/api/config-dict';
import { firstVisibleLeafRoute } from '@/layout/navigation';
import { useAuthStore } from '@/stores/auth';
import { useAuthzStore } from '@/stores/authz';
import { useConfigDictStore } from '@/stores/config-dict';
import {
  buildDeleteTypeDisabledReason,
  mapDictTypeLoadError,
  type DictFormErrors,
} from '@/views/config/dict/configDictFormat';
import { useDictQueryControls } from '@/views/config/dict/useDictQueryControls';
import {
  useDictWriteActions,
  type DictConfirmState,
  type DictItemDrawerState,
  type DictTypeDrawerState,
} from '@/views/config/dict/useDictWriteActions';

export type { DictConfirmState, DictItemDrawerState, DictTypeDrawerState };

const STATUS_DURATION_MS = 4000;
const PERMISSION_CREATE = 'sys:dict:create';
const PERMISSION_UPDATE = 'sys:dict:update';
const PERMISSION_DELETE = 'sys:dict:delete';

/**
 * P09 字典管理页面状态编排：组合权限、筛选查询、写操作、抽屉/确认框/放弃修改对话框与 403/401 处理。
 */
export function useDictManagement() {
  const store = useConfigDictStore();
  const authzStore = useAuthzStore();
  const authStore = useAuthStore();
  const statusMessage = ref('');
  const pageError = ref('');
  const pageShowRefresh = ref(false);
  const showPageRetry = ref(false);
  const typeDrawer = ref<DictTypeDrawerState | null>(null);
  const itemDrawer = ref<DictItemDrawerState | null>(null);
  const typeDrawerKey = ref(0);
  const itemDrawerKey = ref(0);
  const confirmState = ref<DictConfirmState | null>(null);
  const discardAction = ref<'type' | 'item' | null>(null);
  const drawerError = ref('');
  const drawerFieldErrors = ref<DictFormErrors>({});
  const drawerShowRefresh = ref(false);
  const drawerCanRetry = ref(false);
  const drawerReturnFocus = ref<HTMLElement | null>(null);
  const confirmReturnFocus = ref<HTMLElement | null>(null);
  const discardReturnFocus = ref<HTMLElement | null>(null);
  const itemFilterErrors = ref<{ itemLabel?: string; itemValue?: string }>({});
  let statusTimer: ReturnType<typeof setTimeout> | null = null;

  const instance = getCurrentInstance();
  const globalProperties = instance?.appContext.config.globalProperties as { $router?: Router } | undefined;
  const router = globalProperties?.$router;

  const canCreate = computed(() => authzStore.hasPermission(PERMISSION_CREATE));
  const canUpdate = computed(() => authzStore.hasPermission(PERMISSION_UPDATE));
  const canDelete = computed(() => authzStore.hasPermission(PERMISSION_DELETE));
  const isReadOnlyMode = computed(() => !canCreate.value && !canUpdate.value && !canDelete.value);
  const showCreateTypeEntry = computed(() => !store.isTypeForbidden && canCreate.value);
  const isTypeForbidden = computed(() => store.isTypeForbidden);
  const loadingError = computed(() => mapDictTypeLoadError(store.typeErrorCode));
  const isTypeLoadFailed = computed(
    () => !store.typeInitializing && store.typeErrorCode !== null && !store.isTypeForbidden,
  );
  const selectedType = computed(() => store.selectedType);
  const selectedTypeId = computed(() => store.selectedTypeId);
  const existenceStatus = computed(() => (
    selectedTypeId.value ? store.existenceStatusById[selectedTypeId.value] ?? 'idle' : 'idle'
  ));
  const existenceTotal = computed(() => (
    selectedTypeId.value ? store.existenceTotalById[selectedTypeId.value] ?? null : null
  ));
  const deleteTypeDisabledReason = computed(() => {
    if (!selectedType.value) {
      return null;
    }
    return buildDeleteTypeDisabledReason(existenceStatus.value, existenceTotal.value);
  });
  const itemLoadError = computed(() => (
    selectedType.value && store.itemErrorCode !== null ? '字典项加载失败，已显示字典类型列表。' : ''
  ));
  const modalOpen = computed(() => (
    typeDrawer.value !== null
    || itemDrawer.value !== null
    || confirmState.value !== null
    || discardAction.value !== null
  ));

  function handleUnauthorized(): void {
    try {
      authStore.signOut();
      authzStore.reset();
    } catch {
      // 无活动 Pinia 时保留原始错误，不覆盖上游调用栈。
    }
    const route = router?.currentRoute.value;
    if (router && route && route.path !== '/login') {
      void router.replace({ path: '/login', query: { redirect: route.fullPath } });
    }
  }

  function navigateBack(): void {
    if (!router) {
      return;
    }
    const target = authzStore.lastAvailableRoute
      ?? firstVisibleLeafRoute(authzStore.menus, authzStore.permissionCodes)
      ?? '/';
    void router.push(target);
  }

  function logoutAndRedirect(): void {
    try {
      authStore.signOut();
      authzStore.reset();
    } catch {
      // 无活动 Pinia 时退出按钮仅触发父级事件。
    }
    if (router) {
      void router.push('/login');
    }
  }

  watch(
    () => store.typeErrorCode,
    (code) => {
      if (code === 100002) {
        handleUnauthorized();
      }
    },
  );
  watch(
    () => store.itemErrorCode,
    (code) => {
      if (code === 100002) {
        handleUnauthorized();
      }
    },
  );

  onMounted(() => {
    void store.loadDictTypes();
  });

  onBeforeUnmount(() => {
    if (statusTimer !== null) {
      clearTimeout(statusTimer);
    }
  });

  function showStatus(message: string): void {
    statusMessage.value = message;
    if (statusTimer !== null) {
      clearTimeout(statusTimer);
    }
    statusTimer = setTimeout(() => {
      statusMessage.value = '';
      statusTimer = null;
    }, STATUS_DURATION_MS);
  }

  function resetDrawerFeedback(): void {
    drawerError.value = '';
    drawerFieldErrors.value = {};
    drawerShowRefresh.value = false;
    drawerCanRetry.value = false;
  }

  function clearPageFeedback(): void {
    pageError.value = '';
    pageShowRefresh.value = false;
    showPageRetry.value = false;
  }

  function captureDrawerFocus(): void {
    clearPageFeedback();
    resetDrawerFeedback();
    drawerReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  }

  function openCreateType(): void {
    captureDrawerFocus();
    typeDrawer.value = { mode: 'create', target: null };
    typeDrawerKey.value += 1;
  }

  function openEditType(type: DictTypeItem): void {
    captureDrawerFocus();
    typeDrawer.value = { mode: 'edit', target: type };
    typeDrawerKey.value += 1;
  }

  function requestCloseTypeDrawer(dirty: boolean): void {
    if (dirty) {
      discardReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
      discardAction.value = 'type';
      return;
    }
    typeDrawer.value = null;
    resetDrawerFeedback();
  }

  function requestCloseItemDrawer(dirty: boolean): void {
    if (dirty) {
      discardReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
      discardAction.value = 'item';
      return;
    }
    itemDrawer.value = null;
    resetDrawerFeedback();
  }

  function openCreateItem(): void {
    if (!selectedType.value) {
      return;
    }
    captureDrawerFocus();
    itemDrawer.value = { mode: 'create', target: null };
    itemDrawerKey.value += 1;
  }

  function openEditItem(item: DictItemItem): void {
    captureDrawerFocus();
    itemDrawer.value = { mode: 'edit', target: item };
    itemDrawerKey.value += 1;
  }

  function confirmDiscard(): void {
    if (discardAction.value === 'type') {
      typeDrawer.value = null;
    } else if (discardAction.value === 'item') {
      itemDrawer.value = null;
    }
    discardAction.value = null;
    resetDrawerFeedback();
  }

  function cancelDiscard(): void {
    discardAction.value = null;
  }

  const queryControls = useDictQueryControls({
    store,
    pageError,
    clearPageFeedback,
    itemFilterErrors,
  });

  const writeActions = useDictWriteActions({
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
    reloadItemsAndExistence: queryControls.reloadItemsAndExistence,
  });

  return {
    store,
    statusMessage,
    pageError,
    pageShowRefresh,
    showPageRetry,
    typeDrawer,
    itemDrawer,
    typeDrawerKey,
    itemDrawerKey,
    confirmState,
    discardAction,
    drawerError,
    drawerFieldErrors,
    drawerShowRefresh,
    drawerCanRetry,
    drawerReturnFocus,
    confirmReturnFocus,
    discardReturnFocus,
    itemFilterErrors,
    canCreate,
    canUpdate,
    canDelete,
    isReadOnlyMode,
    showCreateTypeEntry,
    isTypeForbidden,
    isTypeLoadFailed,
    loadingError,
    selectedType,
    selectedTypeId,
    existenceStatus,
    existenceTotal,
    deleteTypeDisabledReason,
    itemLoadError,
    modalOpen,
    handleBackFallback: navigateBack,
    logoutFallback: logoutAndRedirect,
    openCreateType,
    openEditType,
    requestCloseTypeDrawer,
    requestCloseItemDrawer,
    openCreateItem,
    openEditItem,
    confirmDiscard,
    cancelDiscard,
    ...queryControls,
    ...writeActions,
  };
}
