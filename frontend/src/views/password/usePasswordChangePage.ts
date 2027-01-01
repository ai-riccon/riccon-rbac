import { computed, getCurrentInstance, nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router';

import { isBusinessError } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import { usePasswordStore, type PasswordField, type PasswordFormErrors } from '@/stores/password';
import {
  PASSWORD_CHANGE_REPLAY_MESSAGE,
  buildSuccessMessage,
  forcedWarningMessage,
  resolveForcedReason,
  resolvePasswordChangeError,
  resolvePostChangePath,
  validatePasswordForm,
  validateSinglePasswordField,
  type PasswordForcedReason,
} from '@/views/password/passwordFormat';

const STATUS_DURATION_MS = 4000;

export interface PasswordChangePageActions {
  changed: () => void;
  back: () => void;
  logout: () => void;
}

export function usePasswordChangePage(actions: PasswordChangePageActions) {
  const route = useRoute();
  const router = useRouter();
  const authStore = useAuthStore();
  const store = usePasswordStore();

  const localErrors = ref<PasswordFormErrors>({});
  const serverFieldErrors = ref<PasswordFormErrors>({});
  const pageError = ref('');
  const errorCode = ref<number | null>(null);
  const statusMessage = ref('');
  const errorSummaryRef = ref<HTMLElement | null>(null);
  const showLogoutDialog = ref(false);
  const logoutTriggerRef = ref<HTMLElement | null>(null);
  const showDiscardDialog = ref(false);
  const discardReturnFocus = ref<HTMLElement | null>(null);
  let statusTimer: ReturnType<typeof setTimeout> | null = null;
  let pendingLeavePath: string | null = null;
  let allowLeaveOnce = false;

  const forcedReason = computed<PasswordForcedReason | null>(() =>
    resolveForcedReason({
      passwordChangeRequired: authStore.passwordChangeRequired,
      passwordExpired: authStore.passwordExpired,
      queryReason: route.query.reason,
    }),
  );
  const isForced = computed(() => forcedReason.value !== null);
  const showReturn = computed(() => forcedReason.value === null);
  const warningMessage = computed(() =>
    forcedReason.value === null ? '' : forcedWarningMessage(forcedReason.value),
  );
  const displayErrors = computed<PasswordFormErrors>(() => ({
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
  const showErrorSummary = computed(
    () => pageError.value.length > 0 || fieldErrorMessages.value.length > 0,
  );
  const showRetry = computed(() => errorCode.value === -1 && store.hasPendingRetry);
  const isDirty = computed(
    () =>
      store.form.oldPassword.length > 0 ||
      store.form.newPassword.length > 0 ||
      store.form.confirmPassword.length > 0,
  );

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

  async function focusErrorSummary(): Promise<void> {
    await nextTick();
    errorSummaryRef.value?.focus();
  }

  function clearFieldErrors(field: PasswordField): void {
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

  function handleFieldUpdate(field: PasswordField, value: string): void {
    clearFieldErrors(field);
    store.setField(field, value);
  }

  function handleFieldBlur(field: PasswordField): void {
    const error = validateSinglePasswordField(store.form, field);
    const next = { ...localErrors.value };
    if (error) {
      next[field] = error;
    } else {
      delete next[field];
    }
    localErrors.value = next;
  }

  function clearSaveError(): void {
    pageError.value = '';
    errorCode.value = null;
    serverFieldErrors.value = {};
  }

  function handleFieldErrorReset(): void {
    localErrors.value = {};
  }

  async function handleUnauthorized(): Promise<void> {
    try {
      authStore.signOut();
    } catch {
      // 隔离测试无活动 Pinia 时由 API 层清理内存令牌。
    }
    allowLeaveOnce = true;
    await router.replace({ path: '/login', query: { redirect: route.fullPath } });
  }

  async function handleSuccess(replay: boolean): Promise<void> {
    if (replay) {
      store.clearSensitive();
      handleFieldErrorReset();
      showStatus(PASSWORD_CHANGE_REPLAY_MESSAGE);
      return;
    }
    const forced = isForced.value;
    authStore.$patch({ passwordChangeRequired: false, passwordExpired: false });
    store.clearSensitive();
    handleFieldErrorReset();
    showStatus(buildSuccessMessage(forced, false));
    actions.changed();
    if (forced) {
      const target = resolvePostChangePath(route.query.redirect, true);
      if (target !== null) {
        allowLeaveOnce = true;
        await router.push(target);
      }
    }
  }

  async function handleError(error: unknown): Promise<void> {
    const code = isBusinessError(error) ? error.code : -1;
    const serverMessage = isBusinessError(error) ? error.message : '';
    if (code === 100002) {
      await handleUnauthorized();
      return;
    }
    const resolved = resolvePasswordChangeError(code, serverMessage);
    errorCode.value = code;
    pageError.value = resolved.message;
    serverFieldErrors.value = resolved.fieldErrors;
    localErrors.value = {};
    await focusErrorSummary();
  }

  async function handleSubmit(): Promise<void> {
    if (store.submitting) {
      return;
    }
    clearSaveError();
    const validationErrors = validatePasswordForm(store.form);
    localErrors.value = validationErrors;
    if (Object.keys(validationErrors).length > 0) {
      await focusErrorSummary();
      return;
    }
    try {
      const result = await store.submit({ ...store.form });
      await handleSuccess(result.replay);
    } catch (error) {
      await handleError(error);
    }
  }

  async function handleRetry(): Promise<void> {
    if (store.submitting || !store.hasPendingRetry) {
      return;
    }
    clearSaveError();
    await handleSubmitPayload();
  }

  async function handleSubmitPayload(): Promise<void> {
    try {
      const result = await store.submit({ ...store.form });
      await handleSuccess(result.replay);
    } catch (error) {
      await handleError(error);
    }
  }

  function openLogout(): void {
    if (store.submitting) {
      return;
    }
    showLogoutDialog.value = true;
  }

  function cancelLogout(): void {
    showLogoutDialog.value = false;
  }

  async function confirmLogout(): Promise<void> {
    if (store.submitting) {
      return;
    }
    showLogoutDialog.value = false;
    showDiscardDialog.value = false;
    store.clearSensitive();
    handleFieldErrorReset();
    allowLeaveOnce = true;
    authStore.signOut();
    actions.logout();
    await router.push('/login');
  }

  function handleBack(): void {
    if (store.submitting) {
      return;
    }
    actions.back();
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
    if (!targetPath) {
      return;
    }
    allowLeaveOnce = true;
    await router.push(targetPath);
  }

  function handleBeforeUnload(event: BeforeUnloadEvent): void {
    if (isDirty.value && !store.submitting) {
      event.preventDefault();
      event.returnValue = '';
    }
  }

  const componentInstance = getCurrentInstance();
  if (componentInstance) {
    onBeforeRouteLeave((to) => {
      if (allowLeaveOnce) {
        allowLeaveOnce = false;
        return true;
      }
      if (!isDirty.value || store.submitting || showLogoutDialog.value) {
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
  });

  onBeforeUnmount(() => {
    window.removeEventListener('beforeunload', handleBeforeUnload);
    if (statusTimer !== null) {
      clearTimeout(statusTimer);
    }
  });

  return {
    store,
    forcedReason,
    isForced,
    showReturn,
    warningMessage,
    displayErrors,
    fieldErrorMessages,
    showErrorSummary,
    pageError,
    statusMessage,
    errorSummaryRef,
    showRetry,
    isDirty,
    showLogoutDialog,
    logoutTriggerRef,
    showDiscardDialog,
    discardReturnFocus,
    handleFieldUpdate,
    handleFieldBlur,
    handleSubmit,
    handleRetry,
    openLogout,
    cancelLogout,
    confirmLogout,
    handleBack,
    continueEditing,
    discardAndLeave,
  };
}
