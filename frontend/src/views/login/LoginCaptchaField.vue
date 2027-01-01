<script setup lang="ts">
import { computed } from 'vue';
import { ElInput } from 'element-plus';

import type { CaptchaResponse } from '@/api/auth';

defineOptions({ name: 'LoginCaptchaField' });

const props = defineProps<{
  modelValue: string;
  captcha: CaptchaResponse | null;
  isCaptchaLoading: boolean;
  isDisabled: boolean;
  captchaError: string;
  fieldError?: string;
}>();

const emit = defineEmits<{
  'update:modelValue': [value: string];
  blur: [];
  refresh: [];
}>();

const captchaImageUrl = computed<string>(() =>
  props.captcha ? `data:image/png;base64,${props.captcha.imageBase64}` : '',
);
</script>

<template>
  <div class="field">
    <label for="captchaCode" class="field-label">
      图形验证码 <span class="required-mark" aria-hidden="true">*</span>
    </label>
    <div class="captcha-row">
      <ElInput
        id="captchaCode"
        :model-value="modelValue"
        placeholder="请输入图中字符"
        autocomplete="off"
        required
        aria-required="true"
        :maxlength="10"
        :disabled="isDisabled"
        :aria-invalid="Boolean(fieldError)"
        :aria-describedby="fieldError ? 'captchaCode-error' : undefined"
        @update:model-value="emit('update:modelValue', $event)"
        @blur="emit('blur')"
      />
      <div class="captcha-area">
        <button
          v-if="captcha"
          type="button"
          class="captcha-image-button"
          aria-label="图形验证码，点击刷新"
          :disabled="isDisabled"
          @click="emit('refresh')"
        >
          <img :src="captchaImageUrl" alt="图形验证码，点击刷新" width="132" height="44" />
        </button>
        <div v-else class="captcha-placeholder">
          <span>{{ captchaError || '验证码加载中…' }}</span>
          <button
            type="button"
            class="text-button"
            :disabled="isCaptchaLoading || isDisabled"
            @click="emit('refresh')"
          >
            重新加载验证码
          </button>
        </div>
        <button
          type="button"
          class="text-button"
          :disabled="isCaptchaLoading || isDisabled"
          @click="emit('refresh')"
        >
          刷新图形验证码
        </button>
      </div>
    </div>
    <p v-if="fieldError" id="captchaCode-error" class="field-error">{{ fieldError }}</p>
  </div>
</template>

<style scoped lang="scss">
.field {
  display: flex;
  flex-direction: column;
  gap: var(--ric-space-4);
}

.field-label {
  color: var(--ric-color-text-primary);
  font-size: var(--ric-font-size-14);
  font-weight: var(--ric-font-weight-medium);
}

.required-mark {
  color: var(--ric-color-danger-default);
}

.captcha-row {
  display: flex;
  align-items: flex-start;
  gap: var(--ric-space-12);
}

.captcha-area {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: var(--ric-space-4);
}

.captcha-image-button {
  display: inline-flex;
  padding: 0;
  border: var(--ric-border-width) solid var(--ric-color-border-control);
  border-radius: var(--ric-radius-sm);
  background: var(--ric-color-bg-subtle);
  cursor: pointer;
}

.captcha-image-button img {
  display: block;
  width: 132px;
  height: 44px;
}

.captcha-placeholder {
  display: flex;
  align-items: center;
  gap: var(--ric-space-8);
  min-height: 44px;
  color: var(--ric-color-text-muted);
  font-size: var(--ric-font-size-12);
}

.text-button {
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--ric-color-primary-default);
  font-size: var(--ric-font-size-12);
  cursor: pointer;
}

.text-button:hover:not(:disabled) {
  color: var(--ric-color-primary-hover);
  text-decoration: underline;
}

.text-button:disabled {
  color: var(--ric-color-text-disabled);
  cursor: not-allowed;
}

.field-error {
  margin: 0;
  color: var(--ric-color-danger-text);
  font-size: var(--ric-font-size-12);
}

@media (max-width: 767px) {
  .captcha-row {
    flex-direction: column;
  }
}
</style>
