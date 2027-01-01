<script setup lang="ts">
import { useSecurityPolicyPage } from '@/views/security-policy/useSecurityPolicyPage';
import SecurityPolicyDiscardDialog from '@/views/security-policy/SecurityPolicyDiscardDialog.vue';
import SecurityPolicyGroupCard from '@/views/security-policy/SecurityPolicyGroupCard.vue';
import {
  SECURITY_POLICY_GROUPS,
  SECURITY_POLICY_READONLY_MESSAGE,
} from '@/views/security-policy/securityPolicyFormat';

defineOptions({ name: 'SecurityPolicyPage' });

const props = withDefaults(
  defineProps<{
    canUpdate?: boolean;
  }>(),
  {
    canUpdate: false,
  },
);

const emit = defineEmits<{
  back: [];
  logout: [];
}>();

const {
  store,
  displayErrors,
  fieldErrorMessages,
  errorSummaryTitle,
  showErrorSummary,
  pageError,
  showSaveFailedPrefix,
  saveFailedMessage,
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
} = useSecurityPolicyPage(props);
</script>

<template>
  <main class="security-policy-page">
    <header class="page-header">
      <div>
        <h1 class="page-title">安全策略</h1>
        <p class="page-description">
          配置密码复杂度、密码有效期、登录会话、验证码与登录保护参数；保存后立即对新登录、新改密与新设置密码生效并记录审计。
        </p>
      </div>
      <div v-if="!isForbidden" class="header-actions">
        <span v-if="store.policy" class="policy-version">策略版本 v{{ store.version }}</span>
        <span v-if="!isReadOnly && store.isDirty" class="dirty-indicator">有未保存的修改</span>
        <button
          v-if="!isReadOnly"
          type="button"
          class="primary-button"
          :disabled="store.submitting || store.loading || store.initializing"
          :aria-busy="store.submitting"
          @click="handleSave"
        >
          {{ store.submitting ? '正在保存…' : '保存策略' }}
        </button>
      </div>
    </header>

    <p v-if="!isForbidden && !isReadOnly" class="info-banner">
      修改保存后立即生效，并记录变更前后值审计。
    </p>
    <p v-if="statusMessage" class="status-message" role="status">{{ statusMessage }}</p>

    <section v-if="isForbidden" class="state-card" role="alert">
      <h2 class="state-title">无权限访问</h2>
      <p class="state-text">{{ loadingError }}</p>
      <div class="state-actions">
        <button type="button" class="secondary-button" @click="emit('back')">
          返回上一个可用页面
        </button>
        <button type="button" class="secondary-button" @click="emit('logout')">
          退出登录
        </button>
      </div>
    </section>

    <section
      v-else-if="store.initializing"
      class="state-card"
      role="status"
      aria-label="正在校验会话并加载权限…"
    >
      <p class="state-text">正在校验会话并加载权限…</p>
    </section>

    <template v-else>
      <p v-if="isReadOnly" class="readonly-banner">{{ SECURITY_POLICY_READONLY_MESSAGE }}</p>

      <section
        v-if="store.loading && !store.policy"
        class="state-card"
        role="status"
        aria-label="正在加载安全策略…"
      >
        <p class="state-text">正在加载安全策略…</p>
        <div class="skeleton-grid" aria-hidden="true">
          <div v-for="card in 3" :key="card" class="policy-skeleton-card">
            <span class="skeleton-label"></span>
            <span class="skeleton-input"></span>
            <span class="skeleton-input"></span>
          </div>
        </div>
      </section>

      <section v-else-if="isLoadFailed" class="state-card" role="alert">
        <p class="state-text">{{ loadingError }}</p>
        <div class="state-actions">
          <button type="button" class="secondary-button" @click="retryLoad">重试</button>
          <button type="button" class="secondary-button" @click="emit('back')">
            返回上一个可用页面
          </button>
        </div>
      </section>

      <form
        v-else-if="store.formValues"
        class="policy-form"
        novalidate
        @submit.prevent="handleSave"
      >
        <div
          v-if="showErrorSummary"
          id="securityPolicyErrorSummary"
          ref="errorSummaryRef"
          class="error-summary"
          role="alert"
          tabindex="-1"
        >
          <h2 v-if="errorSummaryTitle" class="error-summary-title">{{ errorSummaryTitle }}</h2>
          <p v-if="showSaveFailedPrefix" class="error-summary-prefix">{{ saveFailedMessage }}</p>
          <p v-if="pageError" class="error-summary-detail">{{ pageError }}</p>
          <ul v-if="fieldErrorMessages.length > 0" class="error-summary-list">
            <li v-for="message in fieldErrorMessages" :key="message">{{ message }}</li>
          </ul>
          <div v-if="showRefresh || showRetry" class="error-summary-actions">
            <button
              v-if="showRefresh"
              type="button"
              class="secondary-button"
              :disabled="store.loading || store.submitting"
              @click="handleRefreshData"
            >
              刷新数据
            </button>
            <button
              v-if="showRetry"
              type="button"
              class="secondary-button"
              :disabled="store.submitting"
              @click="handleRetry"
            >
              重试
            </button>
          </div>
        </div>

        <div class="policy-groups">
          <SecurityPolicyGroupCard
            v-for="group in SECURITY_POLICY_GROUPS"
            :key="group.key"
            :title="group.title"
            :fields="group.fields"
            :values="formValues"
            :errors="displayErrors"
            :read-only="isReadOnly"
            :disabled="store.submitting"
            @update="handleFieldUpdate"
            @blur="handleFieldBlur"
          />
        </div>
      </form>
    </template>

    <SecurityPolicyDiscardDialog
      v-if="showDiscardDialog"
      :return-focus-to="discardReturnFocus"
      @confirm="discardAndLeave"
      @cancel="continueEditing"
    />
  </main>
</template>

<style scoped lang="scss" src="./SecurityPolicyPage.scss"></style>
