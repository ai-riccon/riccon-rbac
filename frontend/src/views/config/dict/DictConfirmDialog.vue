<script setup lang="ts">
import { computed, ref } from 'vue';

import { useDictOverlayFocus } from '@/views/config/dict/useDictOverlayFocus';

defineOptions({ name: 'DictConfirmDialog' });

const props = withDefaults(
  defineProps<{
    kind: 'deleteType' | 'deleteItem' | 'disableType' | 'disableItem';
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
const titleId = 'dictConfirmDialogTitle';

useDictOverlayFocus({
  containerRef: dialogRef,
  initialFocusRef: cancelRef,
  returnFocusTo: () => props.returnFocusTo,
});

const title = computed(() => {
  switch (props.kind) {
    case 'deleteType':
      return `删除字典类型「${props.targetName}」？`;
    case 'deleteItem':
      return `删除字典项「${props.targetName}」？`;
    case 'disableType':
      return `停用字典类型「${props.targetName}」？`;
    case 'disableItem':
      return `停用字典项「${props.targetName}」？`;
  }
});
const message = computed(() => {
  switch (props.kind) {
    case 'deleteType':
      return '删除后该类型将从列表移除，此操作不可撤销；存在字典项时不可删除。';
    case 'deleteItem':
      return '删除后按该字典项值读取时将不再返回此项，此操作不可撤销。';
    case 'disableType':
    case 'disableItem':
      return '停用后按编码读取将不再返回该类型或该项（类型停用时返回空列表）；可稍后重新启用。';
  }
});
const confirmLabel = computed(() => {
  switch (props.kind) {
    case 'deleteType':
      return '删除字典类型';
    case 'deleteItem':
      return '删除字典项';
    case 'disableType':
    case 'disableItem':
      return '停用';
  }
});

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
  <div class="dict-dialog-backdrop" @keydown.esc.stop="handleCancel">
    <section
      ref="dialogRef"
      class="dict-dialog"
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

<style scoped lang="scss" src="./styles/DictConfirmDialog.scss"></style>
