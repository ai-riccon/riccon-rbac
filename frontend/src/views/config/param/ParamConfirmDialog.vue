<script setup lang="ts">
import { computed, ref } from 'vue';

import { useParamOverlayFocus } from '@/views/config/param/useParamOverlayFocus';

defineOptions({ name: 'ParamConfirmDialog' });

const props = withDefaults(
  defineProps<{
    kind: 'deleteParam' | 'disableParam';
    targetName: string;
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
const cancelRef = ref<HTMLButtonElement | null>(null);
const titleId = 'paramConfirmDialogTitle';

useParamOverlayFocus({
  containerRef: dialogRef,
  initialFocusRef: cancelRef,
  returnFocusTo: () => props.returnFocusTo,
});

const title = computed(() => (
  props.kind === 'deleteParam'
    ? `删除参数「${props.targetName}」？`
    : `停用参数「${props.targetName}」？`
));
const message = computed(() => (
  props.kind === 'deleteParam'
    ? '删除后按编码读取该参数将返回未找到结果，此操作不可撤销。'
    : '停用后按编码读取将返回参数已停用且不返回参数值；可稍后重新启用。'
));
const confirmLabel = computed(() => (props.kind === 'deleteParam' ? '删除参数' : '停用参数'));

function handleCancel(): void {
  if (!props.submitting) {
    emit('cancel');
  }
}

function handleConfirm(): void {
  if (!props.submitting) {
    emit('confirm');
  }
}
</script>

<template>
  <div class="param-dialog-backdrop" @keydown.esc.stop="handleCancel">
    <section
      ref="dialogRef"
      class="param-dialog"
      role="dialog"
      aria-modal="true"
      :aria-labelledby="titleId"
      tabindex="-1"
    >
      <h2 :id="titleId" class="dialog-title">{{ title }}</h2>
      <p class="dialog-message">{{ message }}</p>
      <footer class="dialog-actions">
        <button
          ref="cancelRef"
          type="button"
          class="secondary-button"
          :disabled="submitting"
          @click="handleCancel"
        >
          取消
        </button>
        <button
          type="button"
          class="danger-button"
          :disabled="submitting"
          :aria-busy="submitting ? 'true' : undefined"
          @click="handleConfirm"
        >
          {{ submitting ? '处理中…' : confirmLabel }}
        </button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/ParamConfirmDialog.scss"></style>
