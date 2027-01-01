<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue';

defineOptions({ name: 'RoleConfirmDialog' });

const props = withDefaults(
  defineProps<{
    dialogType: 'disable' | 'delete';
    roleName: string;
    submitting?: boolean;
    returnFocusTo?: HTMLElement | null;
  }>(),
  { submitting: false, returnFocusTo: null },
);

const emit = defineEmits<{ confirm: []; cancel: [] }>();

const dialogRef = ref<HTMLElement | null>(null);
const cancelButtonRef = ref<HTMLButtonElement | null>(null);
let previouslyFocused: HTMLElement | null = null;

const title = computed(() =>
  props.dialogType === 'disable'
    ? `停用角色「${props.roleName}」？`
    : `删除角色「${props.roleName}」？`,
);
const body = computed(() =>
  props.dialogType === 'disable'
    ? '停用后该角色不再授予任何权限与数据范围，关联用户无需重新登录即立即失去该角色效果；可稍后重新启用。'
    : '删除后将同步移除该角色的权限项与数据范围配置，此操作不可撤销。',
);
const confirmLabel = computed(() => (props.dialogType === 'disable' ? '停用角色' : '删除角色'));

function focusableElements(): HTMLElement[] {
  if (!dialogRef.value) {
    return [];
  }
  return Array.from(
    dialogRef.value.querySelectorAll<HTMLElement>(
      'button:not([disabled]), [tabindex]:not([tabindex="-1"])',
    ),
  );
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
  const focusable = focusableElements();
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
      aria-labelledby="role-confirm-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <h2 id="role-confirm-title" class="dialog-title">{{ title }}</h2>
      <p class="dialog-body">{{ body }}</p>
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
          {{ props.submitting ? '处理中…' : confirmLabel }}
        </button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/RoleConfirmDialog.scss"></style>
