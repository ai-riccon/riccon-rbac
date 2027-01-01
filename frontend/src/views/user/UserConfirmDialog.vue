<script setup lang="ts">
import { ref } from 'vue';

import { useDialogFocus } from '@/views/user/useUserForm';

defineOptions({ name: 'UserConfirmDialog' });

const props = withDefaults(
  defineProps<{
    open: boolean;
    title: string;
    body: string;
    confirmLabel: string;
    danger?: boolean;
    loading?: boolean;
    errorMessage?: string;
    canRetry?: boolean;
  }>(),
  { danger: false, loading: false, errorMessage: '', canRetry: false },
);

const emit = defineEmits<{
  confirm: [];
  cancel: [];
  retry: [];
}>();

const dialogRef = ref<HTMLElement | null>(null);
const cancelRef = ref<HTMLButtonElement | null>(null);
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
</script>

<template>
  <div v-if="open" class="user-modal-overlay">
    <section
      ref="dialogRef"
      class="user-modal"
      role="dialog"
      aria-modal="true"
      :aria-label="title"
      tabindex="-1"
      @keydown="onKeydown"
    >
      <h2>{{ title }}</h2>
      <p>{{ body }}</p>
      <p v-if="errorMessage" class="field-error" role="alert">{{ errorMessage }}</p>
      <div class="user-modal-actions">
        <button ref="cancelRef" type="button" :disabled="loading" @click="emit('cancel')">取消</button>
        <button
          v-if="canRetry"
          type="button"
          class="text-button"
          :disabled="loading"
          @click="emit('retry')"
        >
          重试上次操作
        </button>
        <button
          type="button"
          :class="danger ? 'danger-button' : 'primary-button'"
          :disabled="loading"
          @click="emit('confirm')"
        >
          {{ loading ? '处理中…' : confirmLabel }}
        </button>
      </div>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/UserConfirmDialog.scss"></style>
