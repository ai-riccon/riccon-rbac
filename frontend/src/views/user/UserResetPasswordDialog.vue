<script setup lang="ts">
import { reactive, ref, watch } from 'vue';

import { useDialogFocus } from '@/views/user/useUserForm';

defineOptions({ name: 'UserResetPasswordDialog' });

const props = withDefaults(
  defineProps<{
    open: boolean;
    realName: string;
    errorMessage?: string;
    fieldError?: string;
    loading?: boolean;
    canRetry?: boolean;
  }>(),
  { errorMessage: '', fieldError: '', loading: false, canRetry: false },
);

const emit = defineEmits<{
  submit: [payload: { newPassword: string }];
  cancel: [];
  retry: [];
}>();

const form = reactive({ newPassword: '', confirmPassword: '' });
const errors = reactive<Record<string, string>>({});
const dialogRef = ref<HTMLElement | null>(null);
const cancelRef = ref<HTMLButtonElement | null>(null);

watch(
  () => props.open,
  (open) => {
    if (open) {
      form.newPassword = '';
      form.confirmPassword = '';
      delete errors.newPassword;
      delete errors.confirmPassword;
    }
  },
  { immediate: true },
);

const { onKeydown } = useDialogFocus({
  open: () => props.open,
  rootRef: dialogRef,
  initialFocus: () => cancelRef.value,
  onEscape: () => {
    if (!props.loading) {
      emit('cancel');
    }
  },
});

function submit(): void {
  delete errors.newPassword;
  delete errors.confirmPassword;
  if (!form.newPassword) {
    errors.newPassword = '请输入新密码。';
  }
  if (!form.confirmPassword) {
    errors.confirmPassword = '请再次输入新密码。';
  } else if (form.newPassword && form.newPassword !== form.confirmPassword) {
    errors.confirmPassword = '两次输入的新密码不一致，请重新确认。';
  }
  if (Object.keys(errors).length > 0) {
    return;
  }
  emit('submit', { newPassword: form.newPassword });
}
</script>

<template>
  <div v-if="open" class="user-modal-overlay">
    <section
      ref="dialogRef"
      class="user-modal"
      role="dialog"
      aria-modal="true"
      :aria-label="`重置用户「${realName}」的密码`"
      tabindex="-1"
      @keydown="onKeydown"
    >
      <h2>重置用户「{{ realName }}」的密码</h2>
      <p>重置后该用户全部在线会话立即失效，下次登录须先修改密码；此操作将记录操作审计（不含密码值）。</p>
      <form novalidate @submit.prevent="submit">
        <div v-if="errorMessage" class="form-error-summary" role="alert">{{ errorMessage }}</div>
        <label for="resetNewPassword">新密码 *</label>
        <input
          id="resetNewPassword"
          v-model="form.newPassword"
          type="password"
          autocomplete="new-password"
          maxlength="128"
          :aria-invalid="Boolean(errors.newPassword || fieldError) || undefined"
          aria-describedby="resetNewPasswordError"
        />
        <p v-if="errors.newPassword" id="resetNewPasswordError" class="field-error" role="alert">
          {{ errors.newPassword }}
        </p>
        <p v-else-if="fieldError" id="resetNewPasswordError" class="field-error" role="alert">
          {{ fieldError }}
        </p>
        <label for="resetConfirmPassword">确认新密码 *</label>
        <input id="resetConfirmPassword" v-model="form.confirmPassword" type="password" autocomplete="new-password" maxlength="128" />
        <p v-if="errors.confirmPassword" class="field-error" role="alert">{{ errors.confirmPassword }}</p>
        <div class="user-modal-actions">
          <button ref="cancelRef" type="button" :disabled="loading" @click="emit('cancel')">取消</button>
          <button v-if="canRetry" type="button" class="text-button" :disabled="loading" @click="emit('retry')">
            重试提交
          </button>
          <button type="button" class="primary-button" :disabled="loading" @click="submit">
            {{ loading ? '正在重置…' : '重置密码' }}
          </button>
        </div>
      </form>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/UserConfirmDialog.scss"></style>
