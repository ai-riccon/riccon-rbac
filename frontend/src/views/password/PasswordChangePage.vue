<script setup lang="ts">
import ForbiddenLogoutDialog from '@/views/forbidden/ForbiddenLogoutDialog.vue';
import PasswordDiscardDialog from '@/views/password/PasswordDiscardDialog.vue';
import PasswordInput from '@/components/password-policy/PasswordInput.vue';
import PasswordPolicyHint from '@/components/password-policy/PasswordPolicyHint.vue';
import { PASSWORD_CHANGE_DEFAULT_DESCRIPTION } from '@/views/password/passwordFormat';
import { usePasswordChangePage } from '@/views/password/usePasswordChangePage';

defineOptions({ name: 'PasswordChangePage' });

const props = withDefaults(
  defineProps<{
    loading?: boolean;
  }>(),
  {
    loading: false,
  },
);

const emit = defineEmits<{
  changed: [];
  back: [];
  logout: [];
}>();

const {
  store,
  showReturn,
  warningMessage,
  displayErrors,
  fieldErrorMessages,
  showErrorSummary,
  pageError,
  statusMessage,
  errorSummaryRef,
  showRetry,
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
} = usePasswordChangePage({
  changed: () => emit('changed'),
  back: () => emit('back'),
  logout: () => emit('logout'),
});
</script>

<template>
  <main class="password-page">
    <section
      v-if="props.loading"
      class="password-card password-card--loading"
      role="status"
      aria-busy="true"
    >
      <h1 class="page-title">修改密码</h1>
      <p class="loading-text">正在加载…</p>
      <div class="skeleton-block" aria-hidden="true">
        <span class="skeleton-line"></span>
        <span class="skeleton-line"></span>
        <span class="skeleton-line"></span>
        <span class="skeleton-button"></span>
      </div>
    </section>

    <section
      v-else
      class="password-card"
      :inert="showLogoutDialog || showDiscardDialog ? true : undefined"
      :aria-hidden="showLogoutDialog || showDiscardDialog ? 'true' : undefined"
    >
      <h1 class="page-title">修改密码</h1>
      <p v-if="warningMessage" class="warning-banner" tabindex="-1">{{ warningMessage }}</p>
      <p v-else class="page-description">{{ PASSWORD_CHANGE_DEFAULT_DESCRIPTION }}</p>

      <div
        v-if="showErrorSummary"
        id="passwordErrorSummary"
        ref="errorSummaryRef"
        class="error-summary"
        role="alert"
        tabindex="-1"
      >
        <ul v-if="fieldErrorMessages.length > 0" class="error-summary-list">
          <li v-for="message in fieldErrorMessages" :key="message">{{ message }}</li>
        </ul>
        <p v-if="pageError" class="error-summary-detail">{{ pageError }}</p>
        <div v-if="showRetry" class="error-summary-actions">
          <button
            type="button"
            class="secondary-button"
            :disabled="store.submitting"
            @click="handleRetry"
          >
            重试
          </button>
        </div>
      </div>

      <form class="password-form" novalidate @submit.prevent="handleSubmit">
        <div class="field">
          <label for="oldPassword" class="field-label">
            原密码 <span class="required-mark" aria-hidden="true">*</span>
          </label>
          <PasswordInput
            id="oldPassword"
            :model-value="store.form.oldPassword"
            placeholder="请输入原密码"
            autocomplete="current-password"
            :required="true"
            :disabled="store.submitting"
            :invalid="Boolean(displayErrors.oldPassword)"
            :described-by="displayErrors.oldPassword ? 'oldPassword-error' : undefined"
            @update:model-value="handleFieldUpdate('oldPassword', $event)"
            @blur="handleFieldBlur('oldPassword')"
          />
          <p v-if="displayErrors.oldPassword" id="oldPassword-error" class="field-error">
            {{ displayErrors.oldPassword }}
          </p>
        </div>

        <div class="field">
          <label for="newPassword" class="field-label">
            新密码 <span class="required-mark" aria-hidden="true">*</span>
          </label>
          <PasswordInput
            id="newPassword"
            :model-value="store.form.newPassword"
            placeholder="请输入新密码"
            autocomplete="new-password"
            :required="true"
            :disabled="store.submitting"
            :invalid="Boolean(displayErrors.newPassword)"
            :described-by="displayErrors.newPassword ? 'newPassword-error' : 'passwordPolicyHint'"
            @update:model-value="handleFieldUpdate('newPassword', $event)"
            @blur="handleFieldBlur('newPassword')"
          />
          <p v-if="displayErrors.newPassword" id="newPassword-error" class="field-error">
            {{ displayErrors.newPassword }}
          </p>
          <PasswordPolicyHint id="passwordPolicyHint" :password="store.form.newPassword" />
        </div>

        <div class="field">
          <label for="confirmPassword" class="field-label">
            确认新密码 <span class="required-mark" aria-hidden="true">*</span>
          </label>
          <PasswordInput
            id="confirmPassword"
            :model-value="store.form.confirmPassword"
            placeholder="请再次输入新密码"
            autocomplete="new-password"
            :required="true"
            :disabled="store.submitting"
            :invalid="Boolean(displayErrors.confirmPassword)"
            :described-by="displayErrors.confirmPassword ? 'confirmPassword-error' : undefined"
            @update:model-value="handleFieldUpdate('confirmPassword', $event)"
            @blur="handleFieldBlur('confirmPassword')"
          />
          <p v-if="displayErrors.confirmPassword" id="confirmPassword-error" class="field-error">
            {{ displayErrors.confirmPassword }}
          </p>
        </div>

        <div class="form-actions">
          <button
            type="submit"
            class="primary-button"
            :disabled="store.submitting"
            :aria-busy="store.submitting ? 'true' : undefined"
          >
            {{ store.submitting ? '正在保存…' : '确认修改' }}
          </button>
          <button
            ref="logoutTriggerRef"
            type="button"
            class="secondary-button"
            :disabled="store.submitting"
            @click="openLogout"
          >
            退出登录
          </button>
          <button
            v-if="showReturn"
            type="button"
            class="text-button"
            :disabled="store.submitting"
            @click="handleBack"
          >
            返回上一个可用页面
          </button>
        </div>
        <p v-if="store.submitting" class="submitting-hint" role="status">
          正在提交修改，请勿关闭页面
        </p>
        <p v-if="statusMessage" class="status-message" role="status">{{ statusMessage }}</p>
      </form>
    </section>

    <ForbiddenLogoutDialog
      v-if="showLogoutDialog"
      :submitting="store.submitting"
      :return-focus-to="logoutTriggerRef"
      @confirm="confirmLogout"
      @cancel="cancelLogout"
    />
    <PasswordDiscardDialog
      v-if="showDiscardDialog"
      :return-focus-to="discardReturnFocus"
      @confirm="discardAndLeave"
      @cancel="continueEditing"
    />
  </main>
</template>

<style scoped lang="scss" src="./PasswordChangePage.scss"></style>
