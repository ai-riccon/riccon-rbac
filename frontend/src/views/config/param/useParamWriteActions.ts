import type { Ref } from 'vue';

import { getParamDetail, type ParamItem } from '@/api/config-param';
import { isBusinessError } from '@/api/http';
import type { useConfigParamStore } from '@/stores/config-param';
import {
  PARAM_REPLAY_MESSAGE,
  mapParamWriteError,
  resolveParamFieldError,
  toCreateParamRequest,
  toUpdateParamRequest,
  type ParamFormErrors,
  type ParamFormValues,
} from '@/views/config/param/configParamFormat';

export type ParamConfirmKind = 'deleteParam' | 'disableParam';

export interface ParamConfirmState {
  kind: ParamConfirmKind;
  targetName: string;
  param: ParamItem;
}

export interface ParamDrawerState {
  mode: 'create' | 'edit';
  target: ParamItem | null;
}

export interface ParamWriteActionsContext {
  store: ReturnType<typeof useConfigParamStore>;
  drawer: Ref<ParamDrawerState | null>;
  drawerKey: Ref<number>;
  confirmState: Ref<ParamConfirmState | null>;
  drawerError: Ref<string>;
  drawerFieldErrors: Ref<ParamFormErrors>;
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
}

/**
 * 参数写操作流程：抽屉提交、100005 场景①/②区分、失败重试、启停与删除确认。
 */
export function useParamWriteActions(context: ParamWriteActionsContext) {
  const {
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
      pageError.value = mapParamWriteError(code, options);
      pageShowRefresh.value = options.hasVersion && code === 100005;
      showPageRetry.value = code === -1;
      return;
    }
    const fieldError = resolveParamFieldError(code);
    if (fieldError.field) {
      drawerFieldErrors.value = { [fieldError.field]: fieldError.message };
      drawerError.value = '';
    } else {
      drawerError.value = mapParamWriteError(code, options);
    }
    drawerShowRefresh.value = options.hasVersion && code === 100005;
    drawerCanRetry.value = code === -1;
  }

  async function handleSubmit(values: ParamFormValues): Promise<void> {
    const current = drawer.value;
    if (!current || store.submitting) {
      return;
    }
    resetDrawerFeedback();
    try {
      if (current.mode === 'create') {
        const request = toCreateParamRequest(values);
        const result = await store.createParam(request);
        drawer.value = null;
        showStatus(result.replay ? PARAM_REPLAY_MESSAGE : '已创建参数');
      } else if (current.target) {
        const request = toUpdateParamRequest(values, current.target.version);
        const result = await store.updateParam(current.target.paramId, request);
        drawer.value = null;
        showStatus(result.replay ? PARAM_REPLAY_MESSAGE : '已保存参数');
      }
      await store.loadParams();
    } catch (error) {
      applyWriteError(error, { hasVersion: current.mode === 'edit', hasInput: true, target: 'drawer' });
    }
  }

  async function retryDrawerWrite(): Promise<void> {
    const pending = store.pendingWrite;
    if (!pending) {
      return;
    }
    try {
      const retried = await store.retryPendingWrite();
      if (retried.type === 'createParam' || retried.type === 'updateParam') {
        drawer.value = null;
        const fallback = retried.type === 'createParam' ? '已创建参数' : '已保存参数';
        showStatus(retried.result.replay ? PARAM_REPLAY_MESSAGE : fallback);
        await store.loadParams();
      }
    } catch (error) {
      applyWriteError(error, { hasVersion: pending.type === 'updateParam', hasInput: true, target: 'drawer' });
    }
  }

  async function refreshDrawerData(): Promise<void> {
    const current = drawer.value;
    resetDrawerFeedback();
    if (current?.mode !== 'edit' || !current.target) {
      return;
    }
    try {
      const latest = await getParamDetail(current.target.paramId);
      drawer.value = { mode: 'edit', target: latest };
      drawerKey.value += 1;
      await store.loadParams();
    } catch (error) {
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'drawer' });
    }
  }

  async function enableParam(param: ParamItem): Promise<void> {
    clearPageFeedback();
    try {
      const result = await store.updateParamStatus(param.paramId, {
        enableStatus: 'ENABLED',
        version: param.version,
      });
      showStatus(result.replay ? PARAM_REPLAY_MESSAGE : '已启用参数');
      await store.loadParams();
    } catch (error) {
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'page' });
      await store.loadParams();
    }
  }

  function rememberConfirmTrigger(): void {
    clearPageFeedback();
    confirmReturnFocus.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  }

  function openDisable(param: ParamItem): void {
    rememberConfirmTrigger();
    confirmState.value = { kind: 'disableParam', targetName: param.paramName, param };
  }

  function openDelete(param: ParamItem): void {
    rememberConfirmTrigger();
    confirmState.value = { kind: 'deleteParam', targetName: param.paramName, param };
  }

  function cancelConfirm(): void {
    confirmState.value = null;
  }

  async function disableParam(param: ParamItem): Promise<void> {
    const result = await store.updateParamStatus(param.paramId, {
      enableStatus: 'DISABLED',
      version: param.version,
    });
    confirmState.value = null;
    showStatus(result.replay ? PARAM_REPLAY_MESSAGE : '已停用参数，按编码读取将不再返回参数值。');
    await store.loadParams();
  }

  async function deleteParam(param: ParamItem): Promise<void> {
    const result = await store.deleteParam(param.paramId, param.version);
    confirmState.value = null;
    showStatus(result.replay ? PARAM_REPLAY_MESSAGE : `已删除参数「${param.paramName}」。`);
    await store.loadParams();
  }

  async function confirmDialogAction(): Promise<void> {
    const state = confirmState.value;
    if (!state || store.submitting) {
      return;
    }
    clearPageFeedback();
    try {
      if (state.kind === 'disableParam') {
        await disableParam(state.param);
      } else {
        await deleteParam(state.param);
      }
    } catch (error) {
      confirmState.value = null;
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'page' });
    }
  }

  async function retryPageWrite(): Promise<void> {
    try {
      const retried = await store.retryPendingWrite();
      clearPageFeedback();
      showStatus(retried.result.replay
        ? PARAM_REPLAY_MESSAGE
        : retryPageFallbackMessage(retried.type, retried.result.data));
      await store.loadParams();
    } catch (error) {
      applyWriteError(error, { hasVersion: true, hasInput: false, target: 'page' });
    }
  }

  function retryPageFallbackMessage(
    type: 'createParam' | 'updateParam' | 'updateParamStatus' | 'deleteParam',
    data: unknown,
  ): string {
    if (type === 'deleteParam') {
      return '已删除参数。';
    }
    const enableStatus = (data as { enableStatus?: string } | null)?.enableStatus;
    if (type === 'updateParamStatus' && enableStatus === 'ENABLED') {
      return '已启用参数';
    }
    if (type === 'updateParamStatus') {
      return '已停用参数，按编码读取将不再返回参数值。';
    }
    return '写操作已重试成功。';
  }

  return {
    handleSubmit,
    retryDrawerWrite,
    refreshDrawerData,
    enableParam,
    openDisable,
    openDelete,
    cancelConfirm,
    confirmDialogAction,
    retryPageWrite,
  };
}
