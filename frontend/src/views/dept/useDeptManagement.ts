import { computed, getCurrentInstance, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router';

import type { DeptTreeNode } from '@/api/dept';
import { isBusinessError } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import { useDeptStore } from '@/stores/dept';
import {
  DEPT_REPLAY_MESSAGE,
  buildParentOptions,
  collectParentIds,
  collectSubtreeIds,
  filterDeptTree,
  flattenVisibleTree,
  mapDeptLoadError,
  mapDeptWriteError,
  resolveDeptFieldError,
  toCreateRequest,
  toUpdateRequest,
  type DeptFormErrors,
  type DeptFormValues,
} from '@/views/dept/deptFormat';

const STATUS_DURATION_MS = 4000;

export function useDeptManagement() {
  const store = useDeptStore();
  const statusMessage = ref('');
  const pageError = ref('');
  const drawerMode = ref<'create' | 'edit' | null>(null);
  const drawerTarget = ref<DeptTreeNode | null>(null);
  const drawerParentId = ref('');
  const drawerKey = ref(0);
  const drawerError = ref('');
  const drawerFieldErrors = ref<DeptFormErrors>({});
  const drawerShowRefresh = ref(false);
  const drawerCanRetry = ref(false);
  const drawerReturnFocus = ref<HTMLElement | null>(null);
  const confirmTarget = ref<DeptTreeNode | null>(null);
  const confirmReturnFocus = ref<HTMLElement | null>(null);
  let statusTimer: ReturnType<typeof setTimeout> | null = null;

  const filteredTree = computed(() => filterDeptTree(store.tree, store.searchKeyword));
  const hasSearch = computed(() => store.searchKeyword.trim().length > 0);
  const forcedExpandedIds = computed(() =>
    hasSearch.value ? collectParentIds(filteredTree.value) : [],
  );
  const rows = computed(() =>
    flattenVisibleTree(
      filteredTree.value,
      new Set([...store.expandedIds, ...forcedExpandedIds.value]),
    ),
  );
  const loadingError = computed(() => mapDeptLoadError(store.errorCode));
  const isForbidden = computed(() => store.isForbidden);
  const isLoadFailed = computed(() => store.errorCode !== null && !isForbidden.value);
  const isEmpty = computed(
    () => !store.loading && store.errorCode === null && filteredTree.value.length === 0,
  );
  const showDeleteRetry = computed(
    () => pageError.value.length > 0 && store.pendingWrite?.type === 'delete',
  );
  const rootDeptId = computed(() => {
    const root = store.tree.find((node) => node.isRoot || node.parentId === '0');
    return root?.deptId ?? '';
  });
  const drawerParentOptions = computed(() => {
    const target = drawerTarget.value;
    const authoritative = target ? store.findNode(target.deptId) ?? target : null;
    if (drawerMode.value === 'edit' && authoritative && !authoritative.isRoot) {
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

  function handleSearchInput(event: Event): void {
    const target = event.target as HTMLInputElement | null;
    store.setSearchKeyword(target?.value ?? '');
  }

  function clearSearch(): void {
    store.setSearchKeyword('');
  }

  async function retryLoad(): Promise<void> {
    pageError.value = '';
    await store.loadTree();
  }

  function resetDrawerState(): void {
    drawerError.value = '';
    drawerFieldErrors.value = {};
    drawerShowRefresh.value = false;
    drawerCanRetry.value = false;
  }

  function openCreate(parentId?: string): void {
    resetDrawerState();
    drawerMode.value = 'create';
    drawerTarget.value = null;
    drawerParentId.value = parentId ?? rootDeptId.value;
    drawerReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    drawerKey.value += 1;
  }

  function openEdit(node: DeptTreeNode): void {
    resetDrawerState();
    const authoritative = store.findNode(node.deptId) ?? node;
    drawerMode.value = 'edit';
    drawerTarget.value = authoritative;
    drawerParentId.value = authoritative.isRoot ? '0' : authoritative.parentId;
    drawerReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    drawerKey.value += 1;
  }

  function closeDrawer(): void {
    drawerMode.value = null;
    drawerTarget.value = null;
    resetDrawerState();
  }

  async function handleDrawerSubmit(values: DeptFormValues): Promise<void> {
    const mode = drawerMode.value;
    const target = drawerTarget.value;
    if (!mode || store.submitting) {
      return;
    }
    resetDrawerState();
    try {
      if (mode === 'create') {
        const request = toCreateRequest(values);
        const result = await store.createDept(request);
        closeDrawer();
        showStatus(result.replay ? DEPT_REPLAY_MESSAGE : `已创建部门「${request.deptName}」。`);
        await store.loadTree();
        store.expandAncestorsTo(result.data.deptId);
      } else if (target) {
        const request = toUpdateRequest(values, target.version);
        const result = await store.updateDept(target.deptId, request);
        closeDrawer();
        showStatus(result.replay ? DEPT_REPLAY_MESSAGE : `已保存部门「${request.deptName}」。`);
        await store.loadTree();
        store.expandAncestorsTo(target.deptId);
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
    const fieldError = resolveDeptFieldError(code);
    if (fieldError.field) {
      drawerFieldErrors.value = { [fieldError.field]: fieldError.message };
      drawerError.value = '';
    } else {
      drawerError.value = mapDeptWriteError(code, { hasVersion: mode === 'edit' });
    }
    drawerShowRefresh.value = mode === 'edit' && code === 100005;
    drawerCanRetry.value = code === -1;
  }

  async function retryDrawerWrite(): Promise<void> {
    const pending = store.pendingWrite;
    if (!pending || pending.type === 'delete' || store.submitting) {
      return;
    }
    try {
      const response = await store.retryPendingWrite();
      const mode = pending.type === 'update' ? 'edit' : 'create';
      const deptName =
        pending.type === 'create' || pending.type === 'update' ? pending.input.deptName : '';
      closeDrawer();
      showStatus(
        response.result.replay
          ? DEPT_REPLAY_MESSAGE
          : mode === 'edit'
            ? `已保存部门「${deptName}」。`
            : `已创建部门「${deptName}」。`,
      );
      await store.loadTree();
      if (response.result.data) {
        store.expandAncestorsTo(response.result.data.deptId);
      }
    } catch (error) {
      handleDrawerError(error, pending.type === 'update' ? 'edit' : 'create');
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
    const latest = store.findNode(target.deptId);
    if (latest) {
      drawerTarget.value = latest;
    } else {
      closeDrawer();
    }
  }

  function openDeleteDialog(node: DeptTreeNode, event: MouseEvent): void {
    pageError.value = '';
    confirmReturnFocus.value = event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
    confirmTarget.value = node;
  }

  function closeConfirmDialog(): void {
    confirmTarget.value = null;
  }

  async function confirmDelete(): Promise<void> {
    const target = confirmTarget.value;
    if (!target || store.submitting) {
      return;
    }
    try {
      const result = await store.deleteDept(target.deptId, target.version);
      confirmTarget.value = null;
      pageError.value = '';
      showStatus(result.replay ? DEPT_REPLAY_MESSAGE : `已删除部门「${target.deptName}」。`);
      await store.loadTree();
    } catch (error) {
      confirmTarget.value = null;
      const code = isBusinessError(error) ? error.code : -1;
      if (code === 100002) {
        handleUnauthorized();
      }
      pageError.value = mapDeptWriteError(code, { isDelete: true });
    }
  }

  async function retryDelete(): Promise<void> {
    const pending = store.pendingWrite;
    if (!pending || pending.type !== 'delete' || store.submitting) {
      return;
    }
    const node = store.findNode(pending.deptId);
    try {
      const response = await store.retryPendingWrite();
      pageError.value = '';
      showStatus(
        response.result.replay
          ? DEPT_REPLAY_MESSAGE
          : `已删除部门「${node?.deptName ?? ''}」。`,
      );
      await store.loadTree();
    } catch (error) {
      const code = isBusinessError(error) ? error.code : -1;
      if (code === 100002) {
        handleUnauthorized();
      }
      pageError.value = mapDeptWriteError(code, { isDelete: true });
    }
  }

  return {
    store,
    statusMessage,
    pageError,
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
    hasSearch,
    loadingError,
    isForbidden,
    isLoadFailed,
    isEmpty,
    showDeleteRetry,
    drawerParentOptions,
    handleSearchInput,
    clearSearch,
    retryLoad,
    openCreate,
    openEdit,
    closeDrawer,
    handleDrawerSubmit,
    retryDrawerWrite,
    refreshDrawerData,
    openDeleteDialog,
    closeConfirmDialog,
    confirmDelete,
    retryDelete,
  };
}
