<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElButton, ElInput } from 'element-plus';

import { createCaptcha, login, type CaptchaResponse } from '@/api/auth';
import PrivacyNoticeDialog from '@/components/PrivacyNoticeDialog.vue';
import { useAuthStore } from '@/stores/auth';
import LoginBrandPanel from '@/views/login/LoginBrandPanel.vue';
import LoginCaptchaField from '@/views/login/LoginCaptchaField.vue';
import { mapLoginError, type LoginErrorAction } from '@/views/login/loginErrorMessages';
import { validateLoginForm, validateSingleField } from '@/views/login/loginValidation';
import type { LoginFormErrors, LoginFormField, LoginFormValues } from '@/views/login/loginValidation';

defineOptions({ name: 'LoginPage' });

const CAPTCHA_ERROR_MESSAGE = '图形验证码加载失败，请检查网络后重试。';

const router = useRouter();
const route = useRoute();
const authStore = useAuthStore();

const form = reactive<LoginFormValues>({
  loginAccount: '',
  password: '',
  captchaCode: '',
  agreed: false,
});

const errors = ref<LoginFormErrors>({});
const errorSummaryRef = ref<HTMLElement | null>(null);
const privacyTriggerRef = ref<HTMLElement | null>(null);
const captcha = ref<CaptchaResponse | null>(null);
const isPreparing = ref(true);
const isCaptchaLoading = ref(false);
const isSubmitting = ref(false);
const isPasswordVisible = ref(false);
const isPrivacyOpen = ref(false);
const showErrorSummary = ref(false);
const pageError = ref('');
const captchaError = ref('');

const canSubmit = computed<boolean>(() => form.agreed && !isSubmitting.value);

const errorMessages = computed<string[]>(() => Object.values(errors.value).filter(Boolean) as string[]);

watch(
  () => form.agreed,
  (agreed) => {
    if (!agreed) {
      return;
    }
    const nextErrors = { ...errors.value };
    delete nextErrors.agreed;
    errors.value = nextErrors;
  },
);

onMounted(async () => {
  try {
    await loadCaptcha();
  } finally {
    isPreparing.value = false;
  }
});

async function loadCaptcha(): Promise<void> {
  if (isCaptchaLoading.value) {
    return;
  }
  isCaptchaLoading.value = true;
  captchaError.value = '';
  try {
    captcha.value = await createCaptcha();
  } catch {
    captcha.value = null;
    captchaError.value = CAPTCHA_ERROR_MESSAGE;
  } finally {
    isCaptchaLoading.value = false;
  }
}

async function refreshCaptcha(): Promise<void> {
  await loadCaptcha();
}

async function handleManualRefreshCaptcha(): Promise<void> {
  if (isSubmitting.value) {
    return;
  }
  form.captchaCode = '';
  clearFieldError('captchaCode');
  await refreshCaptcha();
}

function validateOnBlur(field: LoginFormField): void {
  const message = validateSingleField(form, field);
  const nextErrors = { ...errors.value };
  if (message) {
    nextErrors[field] = message;
  } else {
    delete nextErrors[field];
  }
  errors.value = nextErrors;
}

function clearFieldError(field: LoginFormField): void {
  if (!errors.value[field]) {
    return;
  }
  const nextErrors = { ...errors.value };
  delete nextErrors[field];
  errors.value = nextErrors;
}

function togglePasswordVisibility(): void {
  isPasswordVisible.value = !isPasswordVisible.value;
}

function openPrivacyNotice(): void {
  isPrivacyOpen.value = true;
}

function closePrivacyNotice(): void {
  isPrivacyOpen.value = false;
}

async function handleSubmit(): Promise<void> {
  if (isSubmitting.value) {
    return;
  }
  const validationErrors = validateLoginForm(form);
  errors.value = validationErrors;
  showErrorSummary.value = Object.keys(validationErrors).length > 0;
  pageError.value = '';
  if (showErrorSummary.value) {
    await nextTick();
    errorSummaryRef.value?.focus();
    return;
  }
  if (!captcha.value) {
    captchaError.value = CAPTCHA_ERROR_MESSAGE;
    return;
  }
  isSubmitting.value = true;
  try {
    const response = await login({
      loginAccount: form.loginAccount.trim(),
      password: form.password,
      captchaId: captcha.value.captchaId,
      captchaCode: form.captchaCode.trim(),
    });
    authStore.signIn(response);
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
      ? route.query.redirect
      : '/';
    await router.push(redirect);
  } catch (error) {
    const presentation = mapLoginError(error);
    pageError.value = presentation.message;
    await applyErrorAction(presentation.action);
  } finally {
    isSubmitting.value = false;
  }
}

async function applyErrorAction(action: LoginErrorAction): Promise<void> {
  if (action === 'clearPasswordCaptchaAndRefresh') {
    form.password = '';
    form.captchaCode = '';
    clearFieldError('password');
    clearFieldError('captchaCode');
    await refreshCaptcha();
    return;
  }
  if (action === 'clearCaptchaAndRefresh') {
    form.captchaCode = '';
    clearFieldError('captchaCode');
    await refreshCaptcha();
  }
}
</script>

<template>
  <main class="login-page">
    <div
      class="login-background"
      :inert="isPrivacyOpen ? true : undefined"
      :aria-hidden="isPrivacyOpen ? 'true' : undefined"
    >
      <LoginBrandPanel />

      <section class="login-panel">
        <div v-if="isPreparing" class="login-card">
          <h1 class="page-title">登录</h1>
          <div class="preparing" role="status">正在准备登录环境…</div>
        </div>
        <form v-else class="login-card" novalidate @submit.prevent="handleSubmit">
          <h1 class="page-title">登录</h1>
          <p class="page-purpose">使用你的账号访问 Riccon RBAC 管理端。</p>

        <div v-if="pageError" class="page-error" role="alert">{{ pageError }}</div>
        <div v-if="captchaError" class="page-error" role="alert">{{ captchaError }}</div>
        <div
          v-if="showErrorSummary"
          ref="errorSummaryRef"
          class="error-summary"
          role="alert"
          tabindex="-1"
        >
          <p class="error-summary-title">请修正以下问题后再提交：</p>
          <ul>
            <li v-for="message in errorMessages" :key="message">{{ message }}</li>
          </ul>
        </div>

        <div class="field">
          <label for="loginAccount" class="field-label">
            登录账号 <span class="required-mark" aria-hidden="true">*</span>
          </label>
          <ElInput
            id="loginAccount"
            v-model="form.loginAccount"
            placeholder="请输入登录账号"
            autocomplete="username"
            required
            aria-required="true"
            :disabled="isSubmitting"
            :aria-invalid="Boolean(errors.loginAccount)"
            :aria-describedby="errors.loginAccount ? 'loginAccount-error' : undefined"
            @blur="validateOnBlur('loginAccount')"
          />
          <p v-if="errors.loginAccount" id="loginAccount-error" class="field-error">
            {{ errors.loginAccount }}
          </p>
        </div>

        <div class="field">
          <label for="password" class="field-label">
            密码 <span class="required-mark" aria-hidden="true">*</span>
          </label>
          <div class="password-row">
            <ElInput
              id="password"
              v-model="form.password"
              :type="isPasswordVisible ? 'text' : 'password'"
              placeholder="请输入密码"
              autocomplete="current-password"
              required
              aria-required="true"
              :disabled="isSubmitting"
              :aria-invalid="Boolean(errors.password)"
              :aria-describedby="errors.password ? 'password-error' : undefined"
              @blur="validateOnBlur('password')"
            />
            <button
              type="button"
              class="text-button password-toggle"
              aria-controls="password"
              :aria-pressed="isPasswordVisible"
              :disabled="isSubmitting"
              @click="togglePasswordVisibility"
            >
              {{ isPasswordVisible ? '隐藏密码' : '显示密码' }}
            </button>
          </div>
          <p v-if="errors.password" id="password-error" class="field-error">{{ errors.password }}</p>
        </div>

        <LoginCaptchaField
          v-model="form.captchaCode"
          :captcha="captcha"
          :is-captcha-loading="isCaptchaLoading"
          :is-disabled="isSubmitting"
          :captcha-error="captchaError"
          :field-error="errors.captchaCode"
          @blur="validateOnBlur('captchaCode')"
          @refresh="handleManualRefreshCaptcha"
        />

        <div class="privacy-row">
          <label for="agreePrivacy" class="privacy-label">
            <input
              id="agreePrivacy"
              v-model="form.agreed"
              type="checkbox"
              required
              aria-required="true"
              :disabled="isSubmitting"
              :aria-describedby="errors.agreed ? 'agreePrivacy-error' : 'login-disabled-reason'"
            />
            <span>我已阅读并同意</span>
          </label>
          <button
            ref="privacyTriggerRef"
            type="button"
            class="privacy-link"
            @click="openPrivacyNotice"
          >
            《个人信息处理告知》
          </button>
        </div>
        <p v-if="errors.agreed" id="agreePrivacy-error" class="field-error">
          {{ errors.agreed }}
        </p>

        <ElButton
          class="submit-button"
          type="primary"
          native-type="submit"
          :disabled="!canSubmit"
          :loading="isSubmitting"
          :aria-busy="isSubmitting"
          aria-describedby="login-disabled-reason"
        >
          {{ isSubmitting ? '正在登录…' : '登录' }}
        </ElButton>
        <p v-if="!form.agreed" id="login-disabled-reason" class="disabled-reason">
          请先阅读并勾选同意《个人信息处理告知》。
        </p>
        <p v-else-if="isSubmitting" id="login-disabled-reason" class="disabled-reason">正在登录…</p>
      </form>
      </section>
    </div>

    <PrivacyNoticeDialog
      v-if="isPrivacyOpen"
      :return-focus-to="privacyTriggerRef"
      @close="closePrivacyNotice"
    />
  </main>
</template>

<style scoped lang="scss" src="./LoginPage.scss"></style>
