import { computed, getCurrentInstance, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router';

import type { RoleItem } from '@/api/role';
import { isBusinessError } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import { useRoleStore } from '@/stores/role';
import {
  ROLE_REPLAY_MESSAGE,
  ROLE_SORT_DESCRIPTION,
  dataScopeTypeLabel,
  enableStatusLabel,
  mapRoleLoadError,
  mapRoleWriteError,
} from '@/views/role/roleFormat';

const STATUS_DURATION_MS = 4000;

export interface RolePageProps {
  readOnly?: boolean;
  permissions?: string[];
}

export interface RoleConfirmTarget {
  type: 'disable' | 'delete';
  role: RoleItem;
}

export function useRoleManagement(props: RolePageProps) {
  const store = useRoleStore();
  const statusMessage = ref('');
  const pageError = ref('');
  const pageShowRefresh = ref(false);
  const createOpen = ref(false);
  const configRoleId = ref<string | null>(null);
  const configKey = ref(0);
  const confirmTarget = ref<RoleConfirmTarget | null>(null);
  const confirmReturnFocus = ref<HTMLElement | null>(null);
  let statusTimer: ReturnType<typeof setTimeout> | null = null;

  const hasPermission = (permissionCode: string): boolean => {
    if (props.readOnly) {
      return false;
    }
    if (props.permissions === undefined) {
      return true;
    }
    return props.permissions.includes(permissionCode);
  };
  const canCreate = computed(() => hasPermission('sys:role:create'));
  const canConfig = computed(() =>
    hasPermission('sys:role:update')
    || hasPermission('sys:role:assign-permissions')
    || hasPermission('sys:role:data-scope'));
  const canStatus = computed(() => hasPermission('sys:role:status'));
  const canDelete = computed(() => hasPermission('sys:role:delete'));
  const isReadOnlyMode = computed(() =>
    Boolean(props.readOnly)
    || (props.permissions !== undefined
      && !canCreate.value && !canConfig.value && !canStatus.value && !canDelete.value));
  const showCreateEntry = computed(() =>
    !isReadOnlyMode.value && canCreate.value && !store.isForbidden);
  const isForbidden = computed(() => store.isForbidden);
  const loadingError = computed(() => mapRoleLoadError(store.errorCode));
  const isLoadFailed = computed(() => store.errorCode !== null && !isForbidden.value);
  const isEmpty = computed(() =>
    !store.initializing && !store.loading && store.errorCode === null && store.list.length === 0);
  const hasFilters = computed(() =>
    store.filters.roleName.trim().length > 0
    || store.filters.roleCode.trim().length > 0
    || store.filters.enableStatus !== 'ALL');
  const selectedConditions = computed(() => {
    const conditions: string[] = [];
    if (store.filters.roleName.trim()) {
      conditions.push(`角色名称：${store.filters.roleName.trim()}`);
    }
    if (store.filters.roleCode.trim()) {
      conditions.push(`角色编码：${store.filters.roleCode.trim()}`);
    }
    if (store.filters.enableStatus !== 'ALL') {
      conditions.push(`状态：${enableStatusLabel(store.filters.enableStatus)}`);
    }
    return conditions;
  });
  const showPageRetry = computed(() =>
    pageError.value.length > 0
    && store.pendingWrite !== null
    && (store.pendingWrite.type === 'status' || store.pendingWrite.type === 'delete'));

  const componentInstance = getCurrentInstance();
  const globalProperties = componentInstance?.appContext.config.globalProperties as
    | { $router?: Router; $route?: RouteLocationNormalizedLoaded }
    | undefined;
  const router = globalProperties?.$router;

  function handleUnauthorized(): void {
    try {
      useAuthStore().signOut();
    } catch {
      // 无 Pinia 上下文测试场景由 API 层清理内存令牌
    }
    const route = router?.currentRoute.value;
    if (router && route && route.path !== '/login') {
      void router.replace({ path: '/login', query: { redirect: route.fullPath } });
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
    void store.loadRoles();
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

  function clearPageError(): void {
    pageError.value = '';
    pageShowRefresh.value = false;
  }

  async function queryRoles(): Promise<void> {
    clearPageError();
    store.setPageNum(1);
    await store.loadRoles();
  }

  async function clearAllFilters(): Promise<void> {
    clearPageError();
    store.clearFilters();
    store.setPageNum(1);
    await store.loadRoles();
  }

  async function retryLoad(): Promise<void> {
    clearPageError();
    await store.loadRoles();
  }

  async function refreshPage(): Promise<void> {
    clearPageError();
    await store.loadRoles();
  }

  async function goToPage(pageNum: number): Promise<void> {
    clearPageError();
    store.setPageNum(pageNum);
    await store.loadRoles();
  }

  function openCreate(): void {
    clearPageError();
    createOpen.value = true;
  }

  function closeCreate(): void {
    createOpen.value = false;
  }

  async function handleCreated(payload: { replay: boolean; roleName: string }): Promise<void> {
    createOpen.value = false;
    showStatus(payload.replay ? ROLE_REPLAY_MESSAGE : `已创建角色「${payload.roleName}」。`);
    await store.loadRoles();
  }

  function openConfig(role: RoleItem): void {
    if (role.isBuiltin || isReadOnlyMode.value) {
      return;
    }
    clearPageError();
    configRoleId.value = role.roleId;
    configKey.value += 1;
  }

  function closeConfig(): void {
    configRoleId.value = null;
  }

  async function handleConfigStatus(message: string): Promise<void> {
    showStatus(message);
    await store.loadRoles();
  }

  function openDisableDialog(role: RoleItem): void {
    if (role.isBuiltin) {
      return;
    }
    clearPageError();
    confirmTarget.value = { type: 'disable', role };
    confirmReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  }

  function openDeleteDialog(role: RoleItem): void {
    if (role.isBuiltin || role.userCount > 0) {
      return;
    }
    clearPageError();
    confirmTarget.value = { type: 'delete', role };
    confirmReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  }

  function closeConfirmDialog(): void {
    confirmTarget.value = null;
  }

  function handleActionError(error: unknown, hasVersion: boolean): void {
    const code = isBusinessError(error) ? error.code : -1;
    if (code === 100002) {
      handleUnauthorized();
    }
    if (code === 130008) {
      void store.loadRoles();
    }
    pageError.value = mapRoleWriteError(code, { hasVersion, hasInput: false });
    pageShowRefresh.value = code === 100005;
  }

  async function confirmDialogAction(): Promise<void> {
    const target = confirmTarget.value;
    if (!target || store.submitting) {
      return;
    }
    try {
      const result = target.type === 'disable'
        ? await store.updateRoleStatus(target.role.roleId, {
          enableStatus: 'DISABLED',
          version: target.role.version,
        })
        : await store.deleteRole(target.role.roleId, target.role.version);
      confirmTarget.value = null;
      showStatus(result.replay
        ? ROLE_REPLAY_MESSAGE
        : target.type === 'disable'
          ? `已停用角色「${target.role.roleName}」。`
          : `已删除角色「${target.role.roleName}」。`);
      await store.loadRoles();
    } catch (error) {
      confirmTarget.value = null;
      handleActionError(error, true);
    }
  }

  async function handleEnable(role: RoleItem): Promise<void> {
    if (role.isBuiltin || store.submitting) {
      return;
    }
    clearPageError();
    try {
      const result = await store.updateRoleStatus(role.roleId, {
        enableStatus: 'ENABLED',
        version: role.version,
      });
      showStatus(result.replay ? ROLE_REPLAY_MESSAGE : `已启用角色「${role.roleName}」。`);
      await store.loadRoles();
    } catch (error) {
      handleActionError(error, true);
    }
  }

  async function retryPageWrite(): Promise<void> {
    if (!store.pendingWrite || store.submitting) {
      return;
    }
    clearPageError();
    const pending = store.pendingWrite;
    try {
      const response = await store.retryPendingWrite();
      showStatus(response.result.replay
        ? ROLE_REPLAY_MESSAGE
        : pending.type === 'status'
          ? '角色状态已更新。'
          : '角色已删除。');
      await store.loadRoles();
    } catch (error) {
      handleActionError(error, true);
    }
  }

  return {
    store,
    statusMessage,
    pageError,
    pageShowRefresh,
    showPageRetry,
    createOpen,
    configRoleId,
    configKey,
    confirmTarget,
    confirmReturnFocus,
    canCreate,
    canConfig,
    canStatus,
    canDelete,
    isReadOnlyMode,
    showCreateEntry,
    isForbidden,
    loadingError,
    isLoadFailed,
    isEmpty,
    hasFilters,
    selectedConditions,
    sortDescription: ROLE_SORT_DESCRIPTION,
    dataScopeTypeLabel,
    handleUnauthorized,
    queryRoles,
    clearAllFilters,
    retryLoad,
    refreshPage,
    goToPage,
    openCreate,
    closeCreate,
    handleCreated,
    openConfig,
    closeConfig,
    handleConfigStatus,
    openDisableDialog,
    openDeleteDialog,
    closeConfirmDialog,
    confirmDialogAction,
    handleEnable,
    retryPageWrite,
  };
}
