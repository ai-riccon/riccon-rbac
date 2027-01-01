<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue';

defineOptions({ name: 'SecurityPolicyDiscardDialog' });

const props = withDefaults(
  defineProps<{
    returnFocusTo?: HTMLElement | null;
  }>(),
  {
    returnFocusTo: null,
  },
);

const emit = defineEmits<{
  confirm: [];
  cancel: [];
}>();

const dialogRef = ref<HTMLElement | null>(null);
const continueButtonRef = ref<HTMLButtonElement | null>(null);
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
  return Array.from(root.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR));
}

onMounted(() => {
  previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  continueButtonRef.value?.focus();
});

onUnmounted(() => {
  const target = props.returnFocusTo ?? previouslyFocused;
  target?.focus();
});

function handleKeydown(event: KeyboardEvent): void {
  if (event.key === 'Escape') {
    event.preventDefault();
    emit('cancel');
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
      class="discard-dialog"
      role="dialog"
      aria-modal="true"
      aria-labelledby="policy-discard-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <h2 id="policy-discard-title" class="dialog-title">放弃未保存的修改？</h2>
      <p class="dialog-body">安全策略有尚未保存的修改，离开后修改将丢失。</p>
      <footer class="dialog-actions">
        <button
          ref="continueButtonRef"
          type="button"
          class="secondary-button"
          @click="emit('cancel')"
        >
          继续编辑
        </button>
        <button type="button" class="danger-button" @click="emit('confirm')">放弃修改</button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./SecurityPolicyDiscardDialog.scss"></style>
