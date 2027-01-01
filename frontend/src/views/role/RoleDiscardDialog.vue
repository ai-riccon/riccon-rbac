<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue';

import { trapTabKey } from '@/views/role/roleFormat';

defineOptions({ name: 'RoleDiscardDialog' });

const emit = defineEmits<{ continueEditing: []; discard: [] }>();
const continueButtonRef = ref<HTMLButtonElement | null>(null);
const dialogRef = ref<HTMLElement | null>(null);
let previouslyFocused: HTMLElement | null = null;

function restoreFocus(): void {
  if (previouslyFocused && document.contains(previouslyFocused)) {
    previouslyFocused.focus();
  }
}

function handleContinue(): void {
  restoreFocus();
  emit('continueEditing');
}

function handleDiscard(): void {
  restoreFocus();
  emit('discard');
}

onMounted(() => {
  previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  continueButtonRef.value?.focus();
});

onUnmounted(() => {
  restoreFocus();
});

function handleKeydown(event: KeyboardEvent): void {
  trapTabKey(event, dialogRef.value);
  if (event.key === 'Escape') {
    event.preventDefault();
    handleContinue();
  }
}
</script>

<template>
  <div class="discard-overlay" @keydown.stop="handleKeydown">
    <section
      ref="dialogRef"
      class="discard-dialog"
      role="dialog"
      aria-modal="true"
      aria-labelledby="role-discard-title"
      tabindex="-1"
    >
      <h2 id="role-discard-title" class="drawer-title">放弃未保存的修改？</h2>
      <p class="dialog-body">你在此页面有尚未保存的内容，离开后将丢失。</p>
      <footer class="drawer-actions">
        <button
          ref="continueButtonRef"
          type="button"
          class="secondary-button"
          @click="handleContinue"
        >
          继续编辑
        </button>
        <button type="button" class="danger-button" @click="handleDiscard">放弃修改</button>
      </footer>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/RoleDiscardDialog.scss"></style>
