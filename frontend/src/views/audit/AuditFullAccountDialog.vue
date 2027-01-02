<script setup lang="ts">
import type { FullAccountResult } from '@/api/audit';
import { useAuditOverlayFocus } from '@/views/audit/useAuditOverlayFocus';

defineOptions({ name: 'AuditFullAccountDialog' });

const props = withDefaults(
  defineProps<{
    open: boolean;
    loading: boolean;
    data: FullAccountResult | null;
    error: string;
    info: string;
  }>(),
  { data: null, error: '', info: '' },
);

const emit = defineEmits<{ close: [] }>();
const containerRef = useAuditOverlayFocus(() => props.open, () => emit('close'));
</script>

<template>
  <div v-if="props.open" class="audit-modal-overlay">
    <section
      ref="containerRef"
      class="audit-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby="audit-full-account-title"
      :aria-busy="props.loading"
      tabindex="-1"
    >
      <h2 id="audit-full-account-title">完整审计账号</h2>
      <p class="audit-modal__hint">本次查看将记录操作审计（操作类型：查看完整信息）。</p>
      <p v-if="props.loading" role="status">正在获取完整账号…</p>
      <div v-else-if="props.data" class="audit-modal__values">
        <p v-if="props.data.operatorAccount !== null">
          操作人账号：<strong>{{ props.data.operatorAccount }}</strong>
        </p>
        <p v-if="props.data.loginAccount !== null">
          登录账号：<strong>{{ props.data.loginAccount }}</strong>
        </p>
        <p v-if="props.info" class="audit-modal__info" role="status">{{ props.info }}</p>
      </div>
      <p v-else-if="props.error" class="audit-modal__error" role="alert">{{ props.error }}</p>
      <div class="audit-modal__actions">
        <button type="button" @click="emit('close')">关闭</button>
      </div>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/AuditFullAccountDialog.scss"></style>
