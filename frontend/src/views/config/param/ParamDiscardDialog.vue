<script setup lang="ts">
import { ref } from 'vue';

import { useParamOverlayFocus } from '@/views/config/param/useParamOverlayFocus';

defineOptions({ name: 'ParamDiscardDialog' });

const props = withDefaults(
  defineProps<{
    returnFocusTo?: HTMLElement | null;
  }>(),
  {
    returnFocusTo: null,
  },
);

const emit = defineEmits<{
  discard: [];
  cancel: [];
}>();

const dialogRef = ref<HTMLElement | null>(null);
const continueRef = ref<HTMLButtonElement | null>(null);
const titleId = 'paramDiscardDialogTitle';

useParamOverlayFocus({
  containerRef: dialogRef,
  initialFocusRef: continueRef,
  returnFocusTo: () => props.returnFocusTo,
});

function handleCancel(): void {
  emit('cancel');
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
      <h2 :id="titleId" class="dialog-title">放弃未保存的修改？</h2>
      <p class="dialog-message">你在此页面有尚未保存的内容，离开后将丢失。</p>
      <footer class="dialog-actions">
        <button ref="continueRef" type="button" class="secondary-button" @click="handleCancel">
          继续编辑
        </button>
        <button type="button" class="danger-button" @click="emit('discard')">放弃修改</button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/ParamConfirmDialog.scss"></style>
