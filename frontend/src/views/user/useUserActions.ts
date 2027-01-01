import { computed, getCurrentInstance, onBeforeUnmount, ref } from 'vue';
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router';

import { isBusinessError } from '@/api/http';
import {
  getUserFullInfo,
  type CreateUserRequest,
  type UpdateUserRequest,
  type UserFullInfo,
  type UserItem,
} from '@/api/user';
import { useAuthStore } from '@/stores/auth';
import { useUserStore } from '@/stores/user';
import {
  USER_FORBIDDEN_MESSAGE,
  USER_REPLAY_MESSAGE,
  mapUserWriteError,
  userErrorMessage,
} from '@/views/user/userFormat';

const STATUS_DURATION_MS = 4000;
const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export interface UserConfirmTarget {
  type: 'disable' | 'delete';
  user: UserItem;
}

interface MappedError {
  message: string;
  field?: string;
  network: boolean;
}

export function useUserActions(
  store: ReturnType<typeof useUserStore>,
  loadReferences: () => Promise<void>,
) {
  const statusMessage = ref('');
  const pageError = ref('');
  const pageShowRefresh = ref(false);
  const drawerOpen = ref(false);
  const drawerMode = ref<'create' | 'edit'>('create');
  const editingUser = ref<UserItem | null>(null);
  const drawerError = ref('');
  const drawerFieldErrors = ref<Record<string, string>>({});
  const confirmTarget = ref<UserConfirmTarget | null>(null);
  const confirmError = ref('');
  const resetTarget = ref<UserItem | null>(null);
  const resetError = ref('');
  const resetFieldError = ref('');
  const fullInfoOpen = ref(false);
  const fullInfoLoading = ref(false);
  const fullInfoError = ref('');
  const fullInfoData = ref<UserFullInfo | null>(null);
  let statusTimer: ReturnType<typeof setTimeout> | null = null;

  const drawerCanRetry = computed(() =>
    drawerOpen.value && store.hasPendingWriteRetry
    && (store.pendingWrite?.type === 'create' || store.pendingWrite?.type === 'update'));
  const resetCanRetry = computed(() =>
    resetTarget.value !== null && store.hasPendingWriteRetry && store.pendingWrite?.type === 'reset');
  const confirmCanRetry = computed(() =>
    confirmTarget.value !== null && store.hasPendingWriteRetry
    && (store.pendingWrite?.type === 'status' || store.pendingWrite?.type === 'delete'));
  const pageCanRetry = computed(() =>
    !drawerOpen.value && resetTarget.value === null && confirmTarget.value === null
    && store.hasPendingWriteRetry);

  const componentInstance = getCurrentInstance();
  const globalProperties = componentInstance?.appContext.config.globalProperties as
    | { $router?: Router; $route?: RouteLocationNormalizedLoaded }
    | undefined;
  const router = globalProperties?.$router;

  function handleUnauthorized(): void {
    try {
      useAuthStore().signOut();
    } catch {
      // 无 Pinia 上下文测试场景由 API 层清理令牌
    }
    const route = router?.currentRoute.value;
    if (router && route && route.path !== '/login') {
      void router.replace({ path: '/login', query: { redirect: route.fullPath } });
    }
  }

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

  onBeforeUnmount(() => {
    if (statusTimer !== null) {
      clearTimeout(statusTimer);
    }
  });

  function clearPageError(): void {
    pageError.value = '';
    pageShowRefresh.value = false;
  }

  function resolveError(error: unknown, options: { hasVersion?: boolean; hasInput?: boolean } = {}): MappedError {
    if (isBusinessError(error)) {
      if (error.code === 100002) {
        handleUnauthorized();
      }
      if (error.code === 100003) {
        return { message: USER_FORBIDDEN_MESSAGE, network: false };
      }
      if (error.code === -1) {
        return { message: NETWORK_ERROR_MESSAGE, network: true };
      }
      const mapped = mapUserWriteError(error.code, options);
      return { message: mapped.message, field: mapped.field, network: false };
    }
    return { message: NETWORK_ERROR_MESSAGE, network: true };
  }

  function applyDrawerFieldError(mapped: MappedError): void {
    if (!mapped.field) {
      return;
    }
    drawerFieldErrors.value = mapped.field === 'password'
      ? { initialPassword: mapped.message, password: mapped.message }
      : { [mapped.field]: mapped.message };
  }

  function openCreate(): void {
    clearPageError();
    drawerMode.value = 'create';
    editingUser.value = null;
    drawerError.value = '';
    drawerFieldErrors.value = {};
    drawerOpen.value = true;
    void loadReferences();
  }

  function openEdit(user: UserItem): void {
    clearPageError();
    drawerMode.value = 'edit';
    editingUser.value = user;
    drawerError.value = '';
    drawerFieldErrors.value = {};
    drawerOpen.value = true;
    void loadReferences();
  }

  function closeDrawer(): void {
    drawerOpen.value = false;
    drawerError.value = '';
    drawerFieldErrors.value = {};
  }

  async function submitForm(payload: CreateUserRequest | UpdateUserRequest): Promise<void> {
    drawerError.value = '';
    drawerFieldErrors.value = {};
    try {
      if (drawerMode.value === 'create') {
        const created = await store.createUser(payload as CreateUserRequest);
        showStatus(created.replay ? USER_REPLAY_MESSAGE : '用户已创建，首次登录须修改密码。');
      } else if (editingUser.value) {
        const updated = await store.updateUser(editingUser.value.userId, payload as UpdateUserRequest);
        showStatus(updated.replay ? USER_REPLAY_MESSAGE : '用户信息已保存。');
      }
      drawerOpen.value = false;
      await store.loadUsers();
    } catch (error) {
      const mapped = resolveError(error, { hasVersion: drawerMode.value === 'edit', hasInput: true });
      drawerError.value = mapped.message;
      applyDrawerFieldError(mapped);
    }
  }

  function openDisable(user: UserItem): void {
    confirmError.value = '';
    confirmTarget.value = { type: 'disable', user };
  }

  function openDelete(user: UserItem): void {
    confirmError.value = '';
    confirmTarget.value = { type: 'delete', user };
  }

  function closeConfirm(): void {
    confirmTarget.value = null;
    confirmError.value = '';
  }

  async function confirmDialogAction(): Promise<void> {
    const target = confirmTarget.value;
    if (!target) {
      return;
    }
    clearPageError();
    confirmError.value = '';
    try {
      if (target.type === 'disable') {
        const result = await store.updateUserStatus(target.user.userId, {
          enableStatus: 'DISABLED',
          version: target.user.version,
        });
        showStatus(result.replay ? USER_REPLAY_MESSAGE : `已停用用户「${target.user.realName}」，全部在线会话已失效。`);
      } else {
        const result = await store.deleteUser(target.user.userId, target.user.version);
        showStatus(result.replay ? USER_REPLAY_MESSAGE : `已删除用户「${target.user.realName}」。`);
      }
      confirmTarget.value = null;
      await store.loadUsers();
    } catch (error) {
      const mapped = resolveError(error, { hasVersion: true });
      if (mapped.network) {
        confirmError.value = mapped.message;
      } else {
        confirmTarget.value = null;
        pageError.value = mapped.message;
        pageShowRefresh.value = true;
      }
    }
  }

  async function enableUser(user: UserItem): Promise<void> {
    clearPageError();
    try {
      const result = await store.updateUserStatus(user.userId, {
        enableStatus: 'ENABLED',
        version: user.version,
      });
      showStatus(result.replay ? USER_REPLAY_MESSAGE : `已启用用户「${user.realName}」，该用户可恢复登录。`);
    } catch (error) {
      const mapped = resolveError(error, { hasVersion: true });
      pageError.value = mapped.message;
      pageShowRefresh.value = false;
    }
  }

  function openReset(user: UserItem): void {
    resetTarget.value = user;
    resetError.value = '';
    resetFieldError.value = '';
  }

  function closeReset(): void {
    resetTarget.value = null;
    resetError.value = '';
    resetFieldError.value = '';
  }

  async function submitReset(payload: string | { newPassword: string }): Promise<void> {
    const target = resetTarget.value;
    if (!target) {
      return;
    }
    const newPassword = typeof payload === 'string' ? payload : payload.newPassword;
    resetError.value = '';
    resetFieldError.value = '';
    try {
      const result = await store.resetUserPassword(target.userId, {
        newPassword,
        version: target.version,
      });
      showStatus(result.replay ? USER_REPLAY_MESSAGE : `已重置用户「${target.realName}」的密码，其全部在线会话已失效，下次登录须先修改密码。`);
      resetTarget.value = null;
      await store.loadUsers();
    } catch (error) {
      const mapped = resolveError(error, { hasVersion: true, hasInput: true });
      resetError.value = mapped.message;
      if (mapped.field === 'password') {
        resetFieldError.value = mapped.message;
      }
    }
  }

  async function retryPendingWrite(): Promise<void> {
    clearPageError();
    drawerError.value = '';
    confirmError.value = '';
    resetError.value = '';
    resetFieldError.value = '';
    const pending = store.pendingWrite;
    const pendingUserId = pending && 'userId' in pending ? pending.userId : '';
    const targetUser = pendingUserId
      ? store.list.find((item) => item.userId === pendingUserId)
        ?? (confirmTarget.value?.user.userId === pendingUserId ? confirmTarget.value.user : null)
        ?? (resetTarget.value?.userId === pendingUserId ? resetTarget.value : null)
      : null;
    const targetName = targetUser?.realName ?? '';
    try {
      const retry = await store.retryPendingWrite();
      if (retry.type === 'create') {
        showStatus(retry.result.replay ? USER_REPLAY_MESSAGE : '用户已创建，首次登录须修改密码。');
        drawerOpen.value = false;
      } else if (retry.type === 'update') {
        showStatus(retry.result.replay ? USER_REPLAY_MESSAGE : '用户信息已保存。');
        drawerOpen.value = false;
      } else if (retry.type === 'status') {
        const enabled = pending?.type === 'status' && pending.input.enableStatus === 'ENABLED';
        const message = enabled
          ? `已启用用户「${targetName}」，该用户可恢复登录。`
          : `已停用用户「${targetName}」，全部在线会话已失效。`;
        showStatus(retry.result.replay ? USER_REPLAY_MESSAGE : message);
        confirmTarget.value = null;
      } else if (retry.type === 'reset') {
        showStatus(retry.result.replay ? USER_REPLAY_MESSAGE
          : `已重置用户「${targetName}」的密码，其全部在线会话已失效，下次登录须先修改密码。`);
        resetTarget.value = null;
      } else {
        showStatus(retry.result.replay ? USER_REPLAY_MESSAGE : `已删除用户「${targetName}」。`);
        confirmTarget.value = null;
      }
      await store.loadUsers();
    } catch (error) {
      const mapped = resolveError(error, { hasVersion: true, hasInput: true });
      if (drawerOpen.value) {
        drawerError.value = mapped.message;
        applyDrawerFieldError(mapped);
      } else if (resetTarget.value) {
        resetError.value = mapped.message;
        if (mapped.field === 'password') {
          resetFieldError.value = mapped.message;
        }
      } else if (confirmTarget.value) {
        confirmError.value = mapped.message;
      } else {
        pageError.value = mapped.message;
      }
    }
  }

  async function openFullInfo(user: UserItem): Promise<void> {
    fullInfoOpen.value = true;
    fullInfoLoading.value = true;
    fullInfoError.value = '';
    fullInfoData.value = null;
    try {
      fullInfoData.value = await getUserFullInfo(user.userId);
    } catch (error) {
      if (isBusinessError(error)) {
        if (error.code === 100003) {
          fullInfoError.value = '无权限查看完整信息，本次尝试将记录失败操作审计。';
        } else if (error.code === 100008) {
          fullInfoError.value = '操作审计记录写入失败，未返回完整信息，请稍后重试。';
        } else if (error.code === 100004) {
          fullInfoError.value = '目标用户不存在或已被删除，请刷新列表后重试。';
          void store.loadUsers();
        } else if (error.code === 100002) {
          handleUnauthorized();
          fullInfoError.value = '会话已过期或已失效，请重新登录。';
        } else {
          fullInfoError.value = userErrorMessage(error.code, error.message);
        }
      } else {
        fullInfoError.value = NETWORK_ERROR_MESSAGE;
      }
    } finally {
      fullInfoLoading.value = false;
    }
  }

  function closeFullInfo(): void {
    fullInfoOpen.value = false;
    fullInfoData.value = null;
    fullInfoError.value = '';
  }

  return {
    statusMessage,
    pageError,
    pageShowRefresh,
    drawerOpen,
    drawerMode,
    editingUser,
    drawerError,
    drawerFieldErrors,
    drawerCanRetry,
    confirmTarget,
    confirmError,
    confirmCanRetry,
    resetTarget,
    resetError,
    resetFieldError,
    resetCanRetry,
    fullInfoOpen,
    fullInfoLoading,
    fullInfoError,
    fullInfoData,
    pageCanRetry,
    clearPageError,
    openCreate,
    openEdit,
    closeDrawer,
    submitForm,
    openDisable,
    openDelete,
    closeConfirm,
    confirmDialogAction,
    enableUser,
    openReset,
    closeReset,
    submitReset,
    retryPendingWrite,
    openFullInfo,
    closeFullInfo,
  };
}
