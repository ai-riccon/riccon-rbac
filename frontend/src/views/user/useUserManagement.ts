import { computed, onMounted, ref } from 'vue';

import { useAuthStore } from '@/stores/auth';
import { useUserStore } from '@/stores/user';
import {
  USER_PARTIAL_DEPT_MESSAGE,
  USER_READONLY_BANNER,
  mapUserLoadError,
} from '@/views/user/userFormat';
import { useUserActions } from '@/views/user/useUserActions';
import { useUserReferenceOptions, type OptionState } from '@/views/user/useUserReferenceOptions';

export interface UserPageProps {
  readOnly?: boolean;
  permissions?: string[];
}

export function useUserManagement(props: UserPageProps) {
  const store = useUserStore();
  const authStore = useAuthStore();
  const references = useUserReferenceOptions();

  const hasPermission = (permissionCode: string): boolean => {
    if (props.readOnly) {
      return false;
    }
    if (props.permissions === undefined) {
      return true;
    }
    return props.permissions.includes(permissionCode);
  };
  const canCreate = computed(() => hasPermission('sys:user:create'));
  const canUpdate = computed(() => hasPermission('sys:user:update'));
  const canStatus = computed(() => hasPermission('sys:user:status'));
  const canReset = computed(() => hasPermission('sys:user:reset-password'));
  const canDelete = computed(() => hasPermission('sys:user:delete'));
  const canSensitive = computed(() => hasPermission('sys:sensitive-data:view'));
  const canReadDept = computed(() => hasPermission('sys:dept:list'));
  const canReadRole = computed(() => hasPermission('sys:role:list'));
  const canWriteAny = computed(() =>
    canCreate.value || canUpdate.value || canStatus.value || canReset.value || canDelete.value);
  const isReadOnlyMode = computed(() =>
    Boolean(props.readOnly) || (props.permissions !== undefined && !canWriteAny.value));
  const showCreateEntry = computed(() => !isReadOnlyMode.value && canCreate.value && !store.isForbidden);
  const showReadOnlyBanner = computed(() => isReadOnlyMode.value && !store.isForbidden);
  const isForbidden = computed(() => store.isForbidden);
  const loadingError = computed(() => mapUserLoadError(store.errorCode));
  const isLoadFailed = computed(() => store.errorCode !== null && !isForbidden.value);
  const isEmpty = computed(() =>
    !store.initializing && !store.loading && store.errorCode === null && store.list.length === 0);
  const hasFilters = computed(() =>
    store.filters.loginAccount.trim().length > 0
    || store.filters.realName.trim().length > 0
    || store.filters.deptId.length > 0
    || store.filters.enableStatus !== 'ALL');
  const deptPartialWarning = computed(() =>
    references.deptState.value === 'error' || references.deptState.value === 'forbidden'
      ? USER_PARTIAL_DEPT_MESSAGE
      : '');
  const currentUserId = computed(() => {
    const user = authStore.currentUser as { userId?: string } | null;
    return user?.userId ?? '';
  });
  const roleState = computed<OptionState>(() => references.roleState.value);
  const deptState = computed<OptionState>(() => references.deptState.value);

  const selectedConditions = computed(() => {
    const chips: Array<{ field: 'loginAccount' | 'realName' | 'deptId' | 'enableStatus'; label: string }> = [];
    if (store.filters.loginAccount.trim()) {
      chips.push({ field: 'loginAccount', label: `登录账号：${store.filters.loginAccount.trim()}` });
    }
    if (store.filters.realName.trim()) {
      chips.push({ field: 'realName', label: `姓名：${store.filters.realName.trim()}` });
    }
    if (store.filters.deptId) {
      const dept = references.deptOptions.value.find((option) => option.deptId === store.filters.deptId);
      chips.push({ field: 'deptId', label: `归属部门：${dept?.deptName ?? store.filters.deptId}` });
    }
    if (store.filters.enableStatus !== 'ALL') {
      chips.push({
        field: 'enableStatus',
        label: `状态：${store.filters.enableStatus === 'ENABLED' ? '启用' : '停用'}`,
      });
    }
    return chips;
  });

  async function loadReferences(): Promise<void> {
    await Promise.all([
      references.loadDepts(canReadDept.value),
      references.loadRoles(canReadRole.value),
    ]);
  }

  const actions = useUserActions(store, loadReferences);

  function reloadDepts(): void {
    void references.loadDepts(canReadDept.value);
  }

  function reloadRoles(): void {
    void references.loadRoles(canReadRole.value);
  }

  onMounted(() => {
    void loadReferences();
    void store.loadUsers();
  });

  async function refreshUsers(): Promise<void> {
    await store.loadUsers();
  }

  async function queryUsers(): Promise<void> {
    actions.clearPageError();
    store.setPageNum(1);
    await store.loadUsers();
  }

  async function clearAllFilters(): Promise<void> {
    actions.clearPageError();
    store.clearFilters();
    store.setPageNum(1);
    await store.loadUsers();
  }

  async function retryLoad(): Promise<void> {
    actions.clearPageError();
    if (deptState.value === 'error' || deptState.value === 'idle') {
      reloadDepts();
    }
    await store.loadUsers();
  }

  async function removeFilter(field: 'loginAccount' | 'realName' | 'deptId' | 'enableStatus'): Promise<void> {
    if (field === 'enableStatus') {
      store.setFilters({ enableStatus: 'ALL' });
    } else if (field === 'deptId') {
      store.setFilters({ deptId: '' });
    } else {
      store.setFilters({ [field]: '' });
    }
    store.setPageNum(1);
    await store.loadUsers();
  }

  async function setPage(page: number): Promise<void> {
    store.setPageNum(page);
    await store.loadUsers();
  }

  async function onPageSizeChange(pageSize: number): Promise<void> {
    store.setPageSize(pageSize);
    await store.loadUsers();
  }

  return {
    store,
    references,
    deptOptions: references.deptOptions,
    roleOptions: references.roleOptions,
    canCreate,
    canUpdate,
    canStatus,
    canReset,
    canDelete,
    canSensitive,
    isReadOnlyMode,
    showCreateEntry,
    showReadOnlyBanner,
    isForbidden,
    loadingError,
    isLoadFailed,
    isEmpty,
    hasFilters,
    deptPartialWarning,
    roleState,
    deptState,
    selectedConditions,
    currentUserId,
    readOnlyBanner: USER_READONLY_BANNER,
    queryUsers,
    clearAllFilters,
    retryLoad,
    refreshUsers,
    removeFilter,
    setPage,
    onPageSizeChange,
    reloadDepts,
    reloadRoles,
    ...actions,
  };
}
