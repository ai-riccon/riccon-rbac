<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue';

import { FORBIDDEN_LOGOUT_BODY, FORBIDDEN_LOGOUT_TITLE } from '@/views/forbidden/forbiddenFormat';

defineOptions({ name: 'ForbiddenLogoutDialog' });

const props = withDefaults(
  defineProps<{
    submitting?: boolean;
    returnFocusTo?: HTMLElement | null;
  }>(),
  { submitting: false, returnFocusTo: null },
);

const emit = defineEmits<{
  confirm: [];
  cancel: [];
}>();

const dialogRef = ref<HTMLElement | null>(null);
const cancelButtonRef = ref<HTMLButtonElement | null>(null);
let previouslyFocused: HTMLElement | null = null;

const FOCUSABLE_SELECTOR = [
  'a[href]',
  'button:not([disabled])',
  'input:not([disabled])',
  '[tabindex]:not([tabindex="-1"])',
].join(',');

function getFocusableElements(): HTMLElement[] {
  if (!dialogRef.value) {
    return [];
  }
  return Array.from(dialogRef.value.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR));
}

function handleKeydown(event: KeyboardEvent): void {
  if (event.key === 'Escape') {
    event.preventDefault();
    if (!props.submitting) {
      emit('cancel');
    }
    return;
  }
  if (event.key !== 'Tab') {
    return;
  }
  const focusable = getFocusableElements();
  if (focusable.length === 0) {
    event.preventDefault();
    dialogRef.value?.focus();
    return;
  }
  const first = focusable[0];
  const last = focusable[focusable.length - 1];
  const active = document.activeElement as HTMLElement | null;
  const inside = active !== null && dialogRef.value?.contains(active) === true;
  if (event.shiftKey) {
    if (!inside || active === first) {
      event.preventDefault();
      last.focus();
    }
  } else if (!inside || active === last) {
    event.preventDefault();
    first.focus();
  }
}

onMounted(() => {
  previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  cancelButtonRef.value?.focus();
});

onUnmounted(() => {
  const target = props.returnFocusTo ?? previouslyFocused;
  target?.focus();
});
</script>

<template>
  <div class="dialog-overlay">
    <section
      ref="dialogRef"
      class="confirm-dialog"
      role="dialog"
      aria-modal="true"
      aria-labelledby="forbidden-logout-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <h2 id="forbidden-logout-title" class="dialog-title">{{ FORBIDDEN_LOGOUT_TITLE }}</h2>
      <p class="dialog-body">{{ FORBIDDEN_LOGOUT_BODY }}</p>
      <footer class="dialog-actions">
        <button
          ref="cancelButtonRef"
          type="button"
          class="secondary-button"
          :disabled="props.submitting"
          @click="emit('cancel')"
        >
          取消
        </button>
        <button
          type="button"
          class="danger-button"
          :disabled="props.submitting"
          :aria-busy="props.submitting ? 'true' : undefined"
          @click="emit('confirm')"
        >
          退出登录
        </button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/ForbiddenLogoutDialog.scss"></style>
