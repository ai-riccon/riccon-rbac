<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue';

defineOptions({ name: 'PrivacyNoticeDialog' });

const props = defineProps<{
  returnFocusTo?: HTMLElement | null;
}>();

const emit = defineEmits<{
  close: [];
}>();

const dialogRef = ref<HTMLElement | null>(null);
const closeButtonRef = ref<HTMLButtonElement | null>(null);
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
  closeButtonRef.value?.focus();
});

onUnmounted(() => {
  const target = props.returnFocusTo ?? previouslyFocused;
  target?.focus();
});

function handleKeydown(event: KeyboardEvent): void {
  if (event.key === 'Escape') {
    event.preventDefault();
    emit('close');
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
  <div class="privacy-overlay">
    <section
      ref="dialogRef"
      class="privacy-dialog"
      role="dialog"
      aria-modal="true"
      aria-labelledby="privacy-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <header class="privacy-header">
        <h2 id="privacy-title" class="privacy-title">个人信息处理告知（摘要）</h2>
        <button
          ref="closeButtonRef"
          type="button"
          class="privacy-close"
          aria-label="关闭对话框"
          @click="emit('close')"
        >
          ×
        </button>
      </header>
      <ol class="privacy-list">
        <li>为提供登录认证与权限管理，我们处理你的登录账号、姓名、归属部门、角色与账号状态；</li>
        <li>登录与操作记录用于安全审计与追溯，日志保留不少于 180 天，不记录密码与图形验证码；</li>
        <li>不采集手机号、证件号等与认证无关的信息；</li>
        <li>如需查阅、更正或了解账号信息，请联系系统管理员；</li>
        <li>完整告知以企业正式发布的文本为准。</li>
      </ol>
      <footer class="privacy-actions">
        <button type="button" class="privacy-confirm" @click="emit('close')">我已了解</button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss">
.privacy-overlay {
  position: fixed;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--ric-space-16);
  background: var(--ric-color-overlay);
  z-index: 10;
}

.privacy-dialog {
  width: min(var(--ric-layout-dialog-width), 100%);
  max-height: calc(100vh - var(--ric-space-32));
  overflow-y: auto;
  padding: var(--ric-space-24);
  border: var(--ric-border-width) solid var(--ric-color-border-subtle);
  border-radius: var(--ric-radius-md);
  background: var(--ric-color-bg-surface);
  box-shadow: var(--ric-shadow-overlay);
}

.privacy-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--ric-space-12);
}

.privacy-title {
  margin: 0;
  font-size: var(--ric-font-size-20);
  font-weight: var(--ric-font-weight-semibold);
  line-height: var(--ric-line-height-heading);
}

.privacy-close {
  min-width: var(--ric-hit-target-min);
  min-height: var(--ric-hit-target-min);
  border: 0;
  background: transparent;
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-20);
  cursor: pointer;
}

.privacy-list {
  display: grid;
  gap: var(--ric-space-8);
  margin: var(--ric-space-16) 0;
  padding-left: var(--ric-space-24);
  color: var(--ric-color-text-secondary);
  font-size: var(--ric-font-size-14);
}

.privacy-actions {
  display: flex;
  justify-content: flex-end;
}

.privacy-confirm {
  min-height: var(--ric-control-height);
  padding: 0 var(--ric-space-16);
  border: var(--ric-border-width) solid var(--ric-color-primary-default);
  border-radius: var(--ric-radius-sm);
  background: var(--ric-color-primary-default);
  color: var(--ric-color-on-primary);
  font-size: var(--ric-font-size-14);
  font-weight: var(--ric-font-weight-medium);
  cursor: pointer;
}

.privacy-confirm:hover {
  background: var(--ric-color-primary-hover);
}
</style>
