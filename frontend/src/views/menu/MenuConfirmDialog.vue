<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue';

import type { MenuType } from '@/api/menu';

defineOptions({ name: 'MenuConfirmDialog' });

const props = withDefaults(
  defineProps<{
    dialogType: 'disable' | 'delete';
    menuName: string;
    menuType?: MenuType;
    submitting?: boolean;
    returnFocusTo?: HTMLElement | null;
  }>(),
  {
    menuType: 'MENU',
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

const title = computed(() =>
  props.dialogType === 'disable'
    ? `停用菜单节点「${props.menuName}」？`
    : `删除菜单节点「${props.menuName}」？`,
);
const body = computed(() => {
  if (props.dialogType === 'disable') {
    return '停用后该节点及其全部下级立即不生效，不再参与权限校验与导航显示；关联用户无需重新登录即失去对应权限。重新启用后，状态为启用的下级恢复生效。';
  }
  if (props.menuType === 'DIRECTORY') {
    return '删除后将从菜单树中移除该目录节点，此操作不可撤销。';
  }
  return '删除后将同步移除全部角色对该节点的权限分配，此操作不可撤销。';
});
const confirmLabel = computed(() =>
  props.dialogType === 'disable' ? '停用菜单节点' : '删除菜单节点',
);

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
      aria-labelledby="menu-confirm-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <h2 id="menu-confirm-title" class="dialog-title">{{ title }}</h2>
      <p class="dialog-body">{{ body }}</p>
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
          {{ confirmLabel }}
        </button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./MenuConfirmDialog.scss"></style>
