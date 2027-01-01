import { computed, getCurrentInstance, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router';

import type { MenuTreeNode } from '@/api/menu';
import { isBusinessError } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import {
  useMenuStore,
  type MenuStatusFilter,
  type MenuTypeFilter,
} from '@/stores/menu';
import {
  MENU_REPLAY_MESSAGE,
  buildParentOptions,
  collectParentIds,
  collectSubtreeIds,
  filterMenuTree,
  flattenVisibleTree,
  mapMenuLoadError,
  mapMenuWriteError,
  menuTypeLabel,
  resolveMenuFieldError,
  toCreateRequest,
  toUpdateRequest,
  type MenuFormErrors,
  type MenuFormValues,
} from '@/views/menu/menuFormat';

const STATUS_DURATION_MS = 4000;

export interface MenuConfirmTarget {
  type: 'disable' | 'delete';
  node: MenuTreeNode;
}

export function useMenuManagement() {
  const store = useMenuStore();
  const statusMessage = ref('');
  const pageError = ref('');
  const pageShowRefresh = ref(false);
  const drawerMode = ref<'create' | 'edit' | null>(null);
  const drawerTarget = ref<MenuTreeNode | null>(null);
  const drawerParentId = ref('0');
  const drawerKey = ref(0);
  const drawerError = ref('');
  const drawerFieldErrors = ref<MenuFormErrors>({});
  const drawerShowRefresh = ref(false);
  const drawerCanRetry = ref(false);
  const drawerReturnFocus = ref<HTMLElement | null>(null);
  const confirmTarget = ref<MenuConfirmTarget | null>(null);
  const confirmReturnFocus = ref<HTMLElement | null>(null);
  let statusTimer: ReturnType<typeof setTimeout> | null = null;

  const filteredTree = computed(() =>
    filterMenuTree(store.tree, store.searchKeyword, store.typeFilter, store.statusFilter),
  );
  const hasFilters = computed(() =>
    store.searchKeyword.trim().length > 0 || store.typeFilter !== 'ALL' || store.statusFilter !== 'ALL',
  );
  const forcedExpandedIds = computed(() =>
    hasFilters.value ? collectParentIds(filteredTree.value) : [],
  );
  const rows = computed(() =>
    flattenVisibleTree(
      filteredTree.value,
      new Set([...store.expandedIds, ...forcedExpandedIds.value]),
    ).map((row) => ({
      ...row,
      hasOriginalChildren: (store.findNode(row.node.menuId)?.children.length ?? 0) > 0,
    })),
  );
  const loadingError = computed(() => mapMenuLoadError(store.errorCode));
  const isForbidden = computed(() => store.isForbidden);
  const isLoadFailed = computed(() => store.errorCode !== null && !isForbidden.value);
  const isEmpty = computed(
    () => !store.loading && store.errorCode === null && filteredTree.value.length === 0,
  );
  const showDeleteRetry = computed(
    () => pageError.value.length > 0 && store.pendingWrite?.type === 'delete',
  );
  const showStatusRetry = computed(
    () => pageError.value.length > 0 && store.pendingWrite?.type === 'status',
  );
  const selectedConditions = computed(() => {
    const conditions: string[] = [];
    if (store.searchKeyword.trim()) {
      conditions.push(`关键词：${store.searchKeyword.trim()}`);
    }
    if (store.typeFilter !== 'ALL') {
      conditions.push(`类型：${menuTypeLabel(store.typeFilter)}`);
    }
    if (store.statusFilter !== 'ALL') {
      conditions.push(`状态：${store.statusFilter === 'ENABLED' ? '启用' : '停用'}`);
    }
    return conditions;
  });
  const drawerParentOptions = computed(() => {
    const target = drawerTarget.value;
    const authoritative = target ? store.findNode(target.menuId) ?? target : null;
    if (drawerMode.value === 'edit' && authoritative) {
      return buildParentOptions(store.tree, new Set(collectSubtreeIds(authoritative)));
    }
    return buildParentOptions(store.tree);
  });

  const componentInstance = getCurrentInstance();
  const globalProperties = componentInstance?.appContext.config.globalProperties as
    | { $router?: Router; $route?: RouteLocationNormalizedLoaded }
    | undefined;
  const router = globalProperties?.$router;

  function handleUnauthorized(): void {
    try {
      useAuthStore().signOut();
    } catch {
      // 无活动 Pinia 的隔离测试场景由 API 层清理内存令牌，忽略状态存储不可用。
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
    void store.loadTree();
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

  function handleSearchInput(event: Event): void {
    const target = event.target as HTMLInputElement | null;
    store.setSearchKeyword(target?.value ?? '');
  }

  function parseTypeFilter(value: string): MenuTypeFilter {
    if (value === 'DIRECTORY' || value === 'MENU' || value === 'BUTTON') {
      return value;
    }
    return 'ALL';
  }

  function parseStatusFilter(value: string): MenuStatusFilter {
    if (value === 'ENABLED' || value === 'DISABLED') {
      return value;
    }
    return 'ALL';
  }

  function handleTypeFilterChange(event: Event): void {
    const target = event.target as HTMLSelectElement | null;
    store.setTypeFilter(parseTypeFilter(target?.value ?? 'ALL'));
  }

  function handleStatusFilterChange(event: Event): void {
    const target = event.target as HTMLSelectElement | null;
    store.setStatusFilter(parseStatusFilter(target?.value ?? 'ALL'));
  }

  function clearFilters(): void {
    store.clearFilters();
  }

  async function retryLoad(): Promise<void> {
    clearPageError();
    await store.loadTree();
  }

  async function refreshPage(): Promise<void> {
    clearPageError();
    await store.loadTree();
  }

  function resetDrawerState(): void {
    drawerError.value = '';
    drawerFieldErrors.value = {};
    drawerShowRefresh.value = false;
    drawerCanRetry.value = false;
  }

  function openCreate(parentId?: string): void {
    clearPageError();
    resetDrawerState();
    drawerMode.value = 'create';
    drawerTarget.value = null;
    drawerParentId.value = parentId ?? '0';
    drawerReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    drawerKey.value += 1;
  }

  function openEdit(node: MenuTreeNode): void {
    clearPageError();
    resetDrawerState();
    const authoritative = store.findNode(node.menuId) ?? node;
    drawerMode.value = 'edit';
    drawerTarget.value = authoritative;
    drawerParentId.value = authoritative.parentId;
    drawerReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    drawerKey.value += 1;
  }

  function closeDrawer(): void {
    drawerMode.value = null;
    drawerTarget.value = null;
    resetDrawerState();
  }

  async function handleDrawerSubmit(values: MenuFormValues): Promise<void> {
    const mode = drawerMode.value;
    const target = drawerTarget.value;
    if (!mode || store.submitting) {
      return;
    }
    resetDrawerState();
    try {
      if (mode === 'create') {
        const request = toCreateRequest(values);
        const result = await store.createMenu(request);
        closeDrawer();
        showStatus(
          result.replay ? MENU_REPLAY_MESSAGE : `已创建菜单节点「${request.menuName}」。`,
        );
        await store.loadTree();
        store.expandAncestorsTo(result.data.menuId);
      } else if (target) {
        const request = toUpdateRequest(values, target);
        const result = await store.updateMenu(target.menuId, request);
        closeDrawer();
        showStatus(
          result.replay ? MENU_REPLAY_MESSAGE : `已保存菜单节点「${request.menuName}」。`,
        );
        await store.loadTree();
        store.expandAncestorsTo(target.menuId);
      }
    } catch (error) {
      handleDrawerError(error, mode);
    }
  }

  function handleDrawerError(error: unknown, mode: 'create' | 'edit'): void {
    const code = isBusinessError(error) ? error.code : -1;
    if (code === 100002) {
      handleUnauthorized();
    }
    const fieldError = resolveMenuFieldError(code);
    if (fieldError.field) {
      drawerFieldErrors.value = { [fieldError.field]: fieldError.message };
      drawerError.value = '';
    } else {
      drawerError.value = mapMenuWriteError(
        code,
        mode === 'edit' ? { hasVersion: true, hasInput: true } : {},
      );
    }
    drawerShowRefresh.value = mode === 'edit' && code === 100005;
    drawerCanRetry.value = code === -1;
  }

  async function retryDrawerWrite(): Promise<void> {
    const pending = store.pendingWrite;
    if (!pending || pending.type === 'delete' || pending.type === 'status' || store.submitting) {
      return;
    }
    const mode = pending.type === 'update' ? 'edit' : 'create';
    const menuName = pending.input.menuName;
    try {
      const response = await store.retryPendingWrite();
      closeDrawer();
      showStatus(
        response.result.replay
          ? MENU_REPLAY_MESSAGE
          : mode === 'edit'
            ? `已保存菜单节点「${menuName}」。`
            : `已创建菜单节点「${menuName}」。`,
      );
      await store.loadTree();
      if (response.result.data && 'menuId' in response.result.data) {
        store.expandAncestorsTo(response.result.data.menuId);
      }
    } catch (error) {
      handleDrawerError(error, mode);
    }
  }

  async function refreshDrawerData(): Promise<void> {
    const target = drawerTarget.value;
    if (!target || store.submitting) {
      return;
    }
    drawerError.value = '';
    drawerFieldErrors.value = {};
    drawerShowRefresh.value = false;
    await store.loadTree();
    const latest = store.findNode(target.menuId);
    if (latest) {
      drawerTarget.value = latest;
    } else {
      closeDrawer();
    }
  }

  function openConfirmDialog(type: 'disable' | 'delete', node: MenuTreeNode, event: MouseEvent): void {
    clearPageError();
    confirmReturnFocus.value = event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
    confirmTarget.value = { type, node };
  }

  function openDisableDialog(node: MenuTreeNode, event: MouseEvent): void {
    openConfirmDialog('disable', node, event);
  }

  function openDeleteDialog(node: MenuTreeNode, event: MouseEvent): void {
    openConfirmDialog('delete', node, event);
  }

  function closeConfirmDialog(): void {
    confirmTarget.value = null;
  }

  async function confirmDialogAction(): Promise<void> {
    const target = confirmTarget.value;
    if (!target || store.submitting) {
      return;
    }
    const node = target.node;
    try {
      if (target.type === 'disable') {
        const result = await store.updateMenuStatus(node.menuId, {
          enableStatus: 'DISABLED',
          version: node.version,
        });
        confirmTarget.value = null;
        showStatus(
          result.replay ? MENU_REPLAY_MESSAGE : `已停用菜单节点「${node.menuName}」。`,
        );
      } else {
        const result = await store.deleteMenu(node.menuId, node.version);
        confirmTarget.value = null;
        showStatus(
          result.replay
            ? MENU_REPLAY_MESSAGE
            : `已删除菜单节点「${node.menuName}」，同步清理 ${result.data.affectedRoleCount} 个角色的授权。`,
        );
      }
      clearPageError();
      await store.loadTree();
    } catch (error) {
      confirmTarget.value = null;
      handlePageError(error, { hasVersion: true, hasInput: false });
    }
  }

  async function handleEnable(node: MenuTreeNode): Promise<void> {
    if (store.submitting) {
      return;
    }
    clearPageError();
    try {
      const result = await store.updateMenuStatus(node.menuId, {
        enableStatus: 'ENABLED',
        version: node.version,
      });
      showStatus(result.replay ? MENU_REPLAY_MESSAGE : `已启用菜单节点「${node.menuName}」。`);
      await store.loadTree();
    } catch (error) {
      handlePageError(error, { hasVersion: true, hasInput: false });
    }
  }

  function handlePageError(error: unknown, options: { hasVersion: boolean; hasInput: boolean }): void {
    const code = isBusinessError(error) ? error.code : -1;
    if (code === 100002) {
      handleUnauthorized();
    }
    pageError.value = mapMenuWriteError(code, options);
    pageShowRefresh.value = code === 100005;
  }

  async function retryDelete(): Promise<void> {
    await retryPendingPageWrite('delete');
  }

  async function retryStatus(): Promise<void> {
    await retryPendingPageWrite('status');
  }

  async function retryPendingPageWrite(type: 'delete' | 'status'): Promise<void> {
    const pending = store.pendingWrite;
    if (!pending || pending.type !== type || store.submitting) {
      return;
    }
    const targetName = store.findNode(pending.menuId)?.menuName ?? '';
    try {
      const response = await store.retryPendingWrite();
      clearPageError();
      const data = response.result.data;
      let successMessage: string;
      if (type === 'delete') {
        const affectedRoleCount = data && 'affectedRoleCount' in data ? data.affectedRoleCount : 0;
        successMessage = `已删除菜单节点「${targetName}」，同步清理 ${affectedRoleCount} 个角色的授权。`;
      } else {
        const status = data && 'enableStatus' in data ? data.enableStatus : 'ENABLED';
        successMessage = status === 'DISABLED'
          ? `已停用菜单节点「${targetName}」。`
          : `已启用菜单节点「${targetName}」。`;
      }
      showStatus(response.result.replay ? MENU_REPLAY_MESSAGE : successMessage);
      await store.loadTree();
    } catch (error) {
      handlePageError(error, { hasVersion: true, hasInput: false });
    }
  }

  return {
    store,
    statusMessage,
    pageError,
    pageShowRefresh,
    drawerMode,
    drawerTarget,
    drawerParentId,
    drawerKey,
    drawerError,
    drawerFieldErrors,
    drawerShowRefresh,
    drawerCanRetry,
    drawerReturnFocus,
    confirmTarget,
    confirmReturnFocus,
    rows,
    hasFilters,
    selectedConditions,
    loadingError,
    isForbidden,
    isLoadFailed,
    isEmpty,
    showDeleteRetry,
    showStatusRetry,
    drawerParentOptions,
    handleSearchInput,
    handleTypeFilterChange,
    handleStatusFilterChange,
    clearFilters,
    retryLoad,
    refreshPage,
    openCreate,
    openEdit,
    closeDrawer,
    handleDrawerSubmit,
    retryDrawerWrite,
    refreshDrawerData,
    openDisableDialog,
    openDeleteDialog,
    closeConfirmDialog,
    confirmDialogAction,
    handleEnable,
    retryDelete,
    retryStatus,
  };
}
