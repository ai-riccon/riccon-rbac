<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue';

defineOptions({ name: 'SessionsConfirmDialog' });

const props = withDefaults(
  defineProps<{
    loginAccount: string;
    submitting?: boolean;
    returnFocusTo?: HTMLElement | null;
  }>(),
  {
    submitting: false,
    returnFocusTo: null,
  },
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
  'select:not([disabled])',
  'textarea:not([disabled])',
  '[tabindex]:not([tabindex="-1"])',
].join(',');

function getFocusableElements(): HTMLElement[] {
  const root = dialogRef.value;
  if (!root) {
    return [];
  }
  return Array.from(root.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR)).filter(
    (element) => !element.hasAttribute('disabled') && element.getAttribute('aria-hidden') !== 'true',
  );
}

onMounted(() => {
  previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  cancelButtonRef.value?.focus();
});

onUnmounted(() => {
  const target = props.returnFocusTo ?? previouslyFocused;
  target?.focus();
});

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
  const insideDialog = active !== null && dialogRef.value?.contains(active) === true;
  if (event.shiftKey) {
    if (!insideDialog || active === first) {
      event.preventDefault();
      last.focus();
    }
  } else if (!insideDialog || active === last) {
    event.preventDefault();
    first.focus();
  }
}
</script>

<template>
  <div class="dialog-overlay">
    <section
      ref="dialogRef"
      class="confirm-dialog"
      role="dialog"
      aria-modal="true"
      aria-labelledby="force-offline-dialog-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <h2 id="force-offline-dialog-title" class="dialog-title">
        强制下线用户「{{ loginAccount }}」？
      </h2>
      <p class="dialog-body">
        该用户全部在线会话将立即失效，后续访问需重新登录；操作将同时写入登录日志与操作审计，且不可撤销。
      </p>
      <footer class="dialog-actions">
        <button
          ref="cancelButtonRef"
          type="button"
          class="secondary-button"
          :disabled="submitting"
          @click="emit('cancel')"
        >
          取消
        </button>
        <button
          type="button"
          class="danger-button"
          :disabled="submitting"
          :aria-busy="submitting"
          @click="emit('confirm')"
        >
          强制下线
        </button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss">
.dialog-overlay {
  position: fixed;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--ric-space-16);
  background: var(--ric-color-overlay);
  z-index: 10;
}

.confirm-dialog {
  width: min(var(--ric-layout-dialog-width), 100%);
  max-height: calc(100vh - var(--ric-space-32));
  overflow-y: auto;
  padding: var(--ric-space-24);
  border: var(--ric-border-width) solid var(--ric-color-border-subtle);
  border-radius: var(--ric-radius-md);
  background: var(--ric-color-bg-surface);
  box-shadow: var(--ric-shadow-overlay);
}

.dialog-title {
  margin: 0 0 var(--ric-space-12);
  font-size: var(--ric-font-size-20);
  font-weight: var(--ric-font-weight-semibold);
  line-height: var(--ric-line-height-heading);
  overflow-wrap: anywhere;
}

.dialog-body {
  margin: 0 0 var(--ric-space-24);
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-14);
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--ric-space-12);
}

.secondary-button,
.danger-button {
  min-height: var(--ric-control-height);
  padding: 0 var(--ric-space-16);
  border-radius: var(--ric-radius-sm);
  font-size: var(--ric-font-size-14);
  cursor: pointer;
}

.secondary-button {
  border: var(--ric-border-width) solid var(--ric-color-border-control);
  background: var(--ric-color-bg-surface);
  color: var(--ric-color-text-primary);
}

.danger-button {
  border: var(--ric-border-width) solid var(--ric-color-danger-default);
  background: var(--ric-color-danger-default);
  color: var(--ric-color-on-danger);
}

.danger-button:hover:not(:disabled) {
  background: var(--ric-color-danger-hover);
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
