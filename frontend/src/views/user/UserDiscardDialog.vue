<script setup lang="ts">
import { ref } from 'vue';

import { useDialogFocus } from '@/views/user/useUserForm';

defineOptions({ name: 'UserDiscardDialog' });

const props = withDefaults(
  defineProps<{
    open: boolean;
    title?: string;
    body?: string;
    confirmLabel?: string;
  }>(),
  {
    title: '放弃未保存的修改？',
    body: '当前表单有尚未保存的修改，离开后修改将丢失。',
    confirmLabel: '放弃修改',
  },
);

const emit = defineEmits<{ confirm: []; cancel: [] }>();
const dialogRef = ref<HTMLElement | null>(null);
const cancelRef = ref<HTMLButtonElement | null>(null);
const { onKeydown } = useDialogFocus({
  open: () => props.open,
  rootRef: dialogRef,
  initialFocus: () => cancelRef.value,
  onEscape: () => emit('cancel'),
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
      <div class="user-modal-actions">
        <button ref="cancelRef" type="button" @click="emit('cancel')">继续编辑</button>
        <button type="button" class="danger-button" @click="emit('confirm')">{{ confirmLabel }}</button>
      </div>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/UserConfirmDialog.scss"></style>
