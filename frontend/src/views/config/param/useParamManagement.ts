import { computed, getCurrentInstance, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import type { Router } from 'vue-router';

import type { ParamItem } from '@/api/config-param';
import { firstVisibleLeafRoute } from '@/layout/navigation';
import { useAuthStore } from '@/stores/auth';
import { useAuthzStore } from '@/stores/authz';
import { useConfigParamStore } from '@/stores/config-param';
import {
  mapParamLoadError,
  type ParamFormErrors,
} from '@/views/config/param/configParamFormat';
import { useParamQueryControls } from '@/views/config/param/useParamQueryControls';
import {
  useParamWriteActions,
  type ParamConfirmState,
  type ParamDrawerState,
} from '@/views/config/param/useParamWriteActions';

export type { ParamConfirmState, ParamDrawerState };

const STATUS_DURATION_MS = 4000;
const PERMISSION_CREATE = 'sys:param:create';
const PERMISSION_UPDATE = 'sys:param:update';
const PERMISSION_STATUS = 'sys:param:status';
const PERMISSION_DELETE = 'sys:param:delete';

/**
 * P10 参数管理页面状态编排：组合权限、筛选查询、写操作、抽屉/确认框/放弃修改对话框与 403/401 处理。
 */
export function useParamManagement() {
  const store = useConfigParamStore();
  const authzStore = useAuthzStore();
  const authStore = useAuthStore();
  const statusMessage = ref('');
  const pageError = ref('');
  const pageShowRefresh = ref(false);
  const showPageRetry = ref(false);
  const drawer = ref<ParamDrawerState | null>(null);
  const drawerKey = ref(0);
  const confirmState = ref<ParamConfirmState | null>(null);
  const discardAction = ref<'param' | null>(null);
  const drawerError = ref('');
  const drawerFieldErrors = ref<ParamFormErrors>({});
  const drawerShowRefresh = ref(false);
  const drawerCanRetry = ref(false);
  const drawerReturnFocus = ref<HTMLElement | null>(null);
  const confirmReturnFocus = ref<HTMLElement | null>(null);
  const discardReturnFocus = ref<HTMLElement | null>(null);
  const filterErrors = ref<{ paramName?: string; paramCode?: string }>({});
  let statusTimer: ReturnType<typeof setTimeout> | null = null;

  const instance = getCurrentInstance();
  const globalProperties = instance?.appContext.config.globalProperties as { $router?: Router } | undefined;
  const router = globalProperties?.$router;

  const canCreate = computed(() => authzStore.hasPermission(PERMISSION_CREATE));
  const canUpdate = computed(() => authzStore.hasPermission(PERMISSION_UPDATE));
  const canStatus = computed(() => authzStore.hasPermission(PERMISSION_STATUS));
  const canDelete = computed(() => authzStore.hasPermission(PERMISSION_DELETE));
  const isReadOnlyMode = computed(() => (
    !canCreate.value && !canUpdate.value && !canStatus.value && !canDelete.value
  ));
  const showCreateEntry = computed(() => !store.isForbidden && canCreate.value);
  const isForbidden = computed(() => store.isForbidden);
  const loadingError = computed(() => mapParamLoadError(store.errorCode));
  const isLoadFailed = computed(
    () => !store.initializing && store.errorCode !== null && !store.isForbidden,
  );
  const modalOpen = computed(() => (
    drawer.value !== null || confirmState.value !== null || discardAction.value !== null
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
    () => store.errorCode,
    (code) => {
      if (code === 100002) {
        handleUnauthorized();
      }
    },
  );

  onMounted(() => {
    void store.loadParams();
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

  function openCreate(): void {
    captureDrawerFocus();
    drawer.value = { mode: 'create', target: null };
    drawerKey.value += 1;
  }

  function openEdit(param: ParamItem): void {
    captureDrawerFocus();
    drawer.value = { mode: 'edit', target: param };
    drawerKey.value += 1;
  }

  function requestCloseDrawer(dirty: boolean): void {
    if (dirty) {
      discardReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
      discardAction.value = 'param';
      return;
    }
    drawer.value = null;
    resetDrawerFeedback();
  }

  function confirmDiscard(): void {
    drawer.value = null;
    discardAction.value = null;
    resetDrawerFeedback();
  }

  function cancelDiscard(): void {
    discardAction.value = null;
  }

  const queryControls = useParamQueryControls({
    store,
    pageError,
    clearPageFeedback,
    filterErrors,
  });

  const writeActions = useParamWriteActions({
    store,
    drawer,
    drawerKey,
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
  });

  return {
    store,
    statusMessage,
    pageError,
    pageShowRefresh,
    showPageRetry,
    drawer,
    drawerKey,
    confirmState,
    discardAction,
    drawerError,
    drawerFieldErrors,
    drawerShowRefresh,
    drawerCanRetry,
    drawerReturnFocus,
    confirmReturnFocus,
    discardReturnFocus,
    filterErrors,
    canCreate,
    canUpdate,
    canStatus,
    canDelete,
    isReadOnlyMode,
    showCreateEntry,
    isForbidden,
    isLoadFailed,
    loadingError,
    modalOpen,
    handleBackFallback: navigateBack,
    logoutFallback: logoutAndRedirect,
    openCreate,
    openEdit,
    requestCloseDrawer,
    confirmDiscard,
    cancelDiscard,
    ...queryControls,
    ...writeActions,
  };
}
