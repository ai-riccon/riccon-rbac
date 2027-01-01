<script setup lang="ts">
import { ref } from 'vue';

import type { UserFullInfo } from '@/api/user';
import { useDialogFocus } from '@/views/user/useUserForm';

defineOptions({ name: 'UserFullInfoDialog' });

const props = withDefaults(
  defineProps<{
    open: boolean;
    loading: boolean;
    data?: UserFullInfo | null;
    errorMessage?: string;
  }>(),
  { data: null, errorMessage: '' },
);

const emit = defineEmits<{ close: [] }>();
const dialogRef = ref<HTMLElement | null>(null);
const closeRef = ref<HTMLButtonElement | null>(null);
const { onKeydown } = useDialogFocus({
  open: () => props.open,
  rootRef: dialogRef,
  initialFocus: () => closeRef.value,
  onEscape: () => emit('close'),
});
</script>

<template>
  <div v-if="open" class="user-modal-overlay">
    <section
      ref="dialogRef"
      class="user-modal"
      role="dialog"
      aria-modal="true"
      aria-label="用户完整信息"
      tabindex="-1"
      @keydown="onKeydown"
    >
      <h2>用户完整信息</h2>
      <p>本次查看将记录操作审计（操作类型：查看完整信息）。</p>
      <p v-if="loading" role="status">正在获取完整信息…</p>
      <div v-else-if="data" class="full-info-values">
        <p>登录账号：<strong>{{ data.loginAccount }}</strong></p>
        <p>姓名：<strong>{{ data.realName }}</strong></p>
        <p role="status">本次查看已记录操作审计（操作类型：查看完整信息）。</p>
      </div>
      <p v-else-if="errorMessage" class="field-error" role="alert">{{ errorMessage }}</p>
      <div class="user-modal-actions">
        <button ref="closeRef" type="button" @click="emit('close')">关闭</button>
      </div>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/UserFullInfoDialog.scss"></style>
