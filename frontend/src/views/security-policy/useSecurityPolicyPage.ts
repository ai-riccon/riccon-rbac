import { computed, getCurrentInstance, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { onBeforeRouteLeave, type Router } from 'vue-router';

import { isBusinessError } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import { useSecurityPolicyStore } from '@/stores/security-policy';
import {
  SECURITY_POLICY_DEFAULTS,
  SECURITY_POLICY_FORBIDDEN_MESSAGE,
  SECURITY_POLICY_LOAD_FAILED_MESSAGE,
  SECURITY_POLICY_REPLAY_MESSAGE,
  SECURITY_POLICY_SAVE_FAILED_MESSAGE,
  SECURITY_POLICY_SUCCESS_MESSAGE,
  createFormValues,
  resolveSecurityPolicyWriteError,
  validateSecurityPolicyField,
  validateSecurityPolicyForm,
  type SecurityPolicyField,
  type SecurityPolicyFormErrors,
  type SecurityPolicyValues,
} from '@/views/security-policy/securityPolicyFormat';

const STATUS_DURATION_MS = 4000;

export function useSecurityPolicyPage(props: { canUpdate: boolean }) {
  const store = useSecurityPolicyStore();
  const localErrors = ref<SecurityPolicyFormErrors>({});
  const serverFieldErrors = ref<SecurityPolicyFormErrors>({});
  const pageError = ref('');
  const showSaveFailedPrefix = ref(false);
  const saveErrorCode = ref<number | null>(null);
  const statusMessage = ref('');
  const showDiscardDialog = ref(false);
  const errorSummaryRef = ref<HTMLElement | null>(null);
  const discardReturnFocus = ref<HTMLElement | null>(null);
  let statusTimer: ReturnType<typeof setTimeout> | null = null;
  let pendingLeavePath: string | null = null;
  let allowLeaveOnce = false;

  const isReadOnly = computed(() => !props.canUpdate);
  const isForbidden = computed(() => store.errorCode === 100003);
  const isLoadFailed = computed(() => store.errorCode !== null && store.errorCode !== 100003);
  const loadingError = computed(() =>
    isForbidden.value ? SECURITY_POLICY_FORBIDDEN_MESSAGE : SECURITY_POLICY_LOAD_FAILED_MESSAGE,
  );
  const formValues = computed<SecurityPolicyValues>(
    () => store.formValues ?? createFormValues(SECURITY_POLICY_DEFAULTS),
  );
  const displayErrors = computed<SecurityPolicyFormErrors>(() => ({
    ...serverFieldErrors.value,
    ...localErrors.value,
  }));
  const fieldErrorMessages = computed(() =>
    Array.from(
      new Set(
        Object.values(displayErrors.value).filter((message): message is string => Boolean(message)),
      ),
    ),
  );
  const fieldErrorCount = computed(
    () => Object.values(displayErrors.value).filter((message) => Boolean(message)).length,
  );
  const errorSummaryTitle = computed(() =>
    fieldErrorCount.value > 0 ? `安全策略参数不合法，请修正以下 ${fieldErrorCount.value} 项` : '',
  );
  const showErrorSummary = computed(
    () => pageError.value.length > 0 || fieldErrorMessages.value.length > 0,
  );
  const showRefresh = computed(() => saveErrorCode.value === 100005);
  const showRetry = computed(() => saveErrorCode.value === -1 && store.pendingSave !== null);

  const componentInstance = getCurrentInstance();
  const router = componentInstance?.appContext.config.globalProperties.$router as
    | Router
    | undefined;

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

  function handleUnauthorized(): void {
    try {
      useAuthStore().signOut();
    } catch {
      // 隔离测试无活动 Pinia 时由 API 层清理内存令牌。
    }
    const route = router?.currentRoute.value;
    if (router && route && route.path !== '/login') {
      allowLeaveOnce = true;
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

  async function focusErrorSummary(): Promise<void> {
    await nextTick();
    errorSummaryRef.value?.focus();
  }

  function clearFieldErrors(field: SecurityPolicyField): void {
    if (localErrors.value[field]) {
      const next = { ...localErrors.value };
      delete next[field];
      localErrors.value = next;
    }
    if (serverFieldErrors.value[field]) {
      const next = { ...serverFieldErrors.value };
      delete next[field];
      serverFieldErrors.value = next;
    }
  }

  function handleFieldUpdate(field: SecurityPolicyField, value: string): void {
    clearFieldErrors(field);
    store.updateField(field, value);
  }

  function handleFieldBlur(field: SecurityPolicyField): void {
    if (!store.formValues) {
      return;
    }
    const error = validateSecurityPolicyField(store.formValues, field);
    const next = { ...localErrors.value };
    if (error) {
      next[field] = error;
    } else {
      delete next[field];
    }
    localErrors.value = next;
  }

  function resetSaveError(): void {
    pageError.value = '';
    showSaveFailedPrefix.value = false;
    saveErrorCode.value = null;
    serverFieldErrors.value = {};
  }

  async function handleSave(): Promise<void> {
    if (store.submitting || isReadOnly.value || !store.formValues) {
      return;
    }
    resetSaveError();
    const validationErrors = validateSecurityPolicyForm(store.formValues);
    localErrors.value = validationErrors;
    if (Object.keys(validationErrors).length > 0) {
      await focusErrorSummary();
      return;
    }
    try {
      const result = await store.save();
      resetSaveError();
      localErrors.value = {};
      showStatus(
        result.replay ? SECURITY_POLICY_REPLAY_MESSAGE : SECURITY_POLICY_SUCCESS_MESSAGE,
      );
    } catch (error) {
      await handleSaveError(error);
    }
  }

  async function handleRetry(): Promise<void> {
    if (store.submitting || !store.pendingSave) {
      return;
    }
    resetSaveError();
    try {
      const result = await store.retrySave();
      localErrors.value = {};
      showStatus(
        result.replay ? SECURITY_POLICY_REPLAY_MESSAGE : SECURITY_POLICY_SUCCESS_MESSAGE,
      );
    } catch (error) {
      await handleSaveError(error);
    }
  }

  async function handleSaveError(error: unknown): Promise<void> {
    const errorCode = isBusinessError(error) ? error.code : -1;
    const serverMessage = isBusinessError(error) ? error.message : '';
    const resolved = resolveSecurityPolicyWriteError(errorCode, serverMessage);
    saveErrorCode.value = errorCode;
    pageError.value = resolved.message;
    serverFieldErrors.value = resolved.fieldErrors;
    showSaveFailedPrefix.value = errorCode !== 100005 && errorCode !== 110013;
    if (errorCode === 100002) {
      handleUnauthorized();
    }
    await focusErrorSummary();
  }

  async function handleRefreshData(): Promise<void> {
    if (store.loading || store.submitting) {
      return;
    }
    resetSaveError();
    localErrors.value = {};
    await store.refreshPolicy();
  }

  async function retryLoad(): Promise<void> {
    await store.loadPolicy();
  }

  function handleBeforeUnload(event: BeforeUnloadEvent): void {
    if (store.isDirty && !store.submitting) {
      event.preventDefault();
      event.returnValue = '';
    }
  }

  function continueEditing(): void {
    showDiscardDialog.value = false;
    pendingLeavePath = null;
    void nextTick(() => discardReturnFocus.value?.focus());
  }

  async function discardAndLeave(): Promise<void> {
    const targetPath = pendingLeavePath;
    showDiscardDialog.value = false;
    pendingLeavePath = null;
    discardReturnFocus.value = null;
    if (!router || !targetPath) {
      return;
    }
    allowLeaveOnce = true;
    await router.push(targetPath);
  }

  if (router) {
    onBeforeRouteLeave((to) => {
      if (allowLeaveOnce) {
        allowLeaveOnce = false;
        return true;
      }
      if (!store.isDirty || store.submitting || isReadOnly.value) {
        return true;
      }
      pendingLeavePath = to.fullPath;
      discardReturnFocus.value = document.activeElement instanceof HTMLElement
        ? document.activeElement
        : null;
      showDiscardDialog.value = true;
      return false;
    });
  }

  onMounted(() => {
    window.addEventListener('beforeunload', handleBeforeUnload);
    void store.loadPolicy();
  });

  onBeforeUnmount(() => {
    window.removeEventListener('beforeunload', handleBeforeUnload);
    if (statusTimer !== null) {
      clearTimeout(statusTimer);
    }
  });

  return {
    store,
    localErrors,
    serverFieldErrors,
    displayErrors,
    fieldErrorMessages,
    errorSummaryTitle,
    showErrorSummary,
    pageError,
    showSaveFailedPrefix,
    saveFailedMessage: SECURITY_POLICY_SAVE_FAILED_MESSAGE,
    statusMessage,
    errorSummaryRef,
    showDiscardDialog,
    discardReturnFocus,
    isReadOnly,
    isForbidden,
    isLoadFailed,
    loadingError,
    formValues,
    showRefresh,
    showRetry,
    handleFieldUpdate,
    handleFieldBlur,
    handleSave,
    handleRetry,
    handleRefreshData,
    retryLoad,
    continueEditing,
    discardAndLeave,
  };
}
