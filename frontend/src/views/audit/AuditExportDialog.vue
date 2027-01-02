<script setup lang="ts">
import { computed, ref, watch } from 'vue';

import type { AuditTab } from '@/views/audit/auditQuery';
import {
  EXPORT_PROGRESS_TEXT,
  exportConfirmBody,
  validateExportTimeRange,
  type ExportTimeRangeError,
} from '@/views/audit/auditExport';
import { useAuditOverlayFocus } from '@/views/audit/useAuditOverlayFocus';

defineOptions({ name: 'AuditExportDialog' });

const props = defineProps<{
  open: boolean;
  tab: AuditTab;
  startTime: string;
  endTime: string;
  summary: string;
  loading: boolean;
  error: string;
}>();

const emit = defineEmits<{ confirm: []; close: [] }>();
const cancelRef = ref<HTMLButtonElement | null>(null);
const closeRef = ref<HTMLButtonElement | null>(null);
const timeError = ref<ExportTimeRangeError | null>(null);
const confirmTitle = computed(() => (props.tab === 'operation' ? '导出操作审计记录？' : '导出登录日志？'));
const title = computed(() => (props.loading ? '正在导出 CSV' : confirmTitle.value));
const body = computed(() => exportConfirmBody(props.tab, props.summary));

const containerRef = useAuditOverlayFocus(
  () => props.open,
  () => {
    if (!props.loading) {
      emit('close');
    }
  },
  () => {
    if (props.loading) {
      return null;
    }
    return props.error ? closeRef.value : cancelRef.value;
  },
);

watch(
  () => [props.open, props.tab, props.startTime, props.endTime, props.loading, props.error],
  () => {
    if (!props.open || props.loading || props.error) {
      timeError.value = null;
      return;
    }
    timeError.value = validateExportTimeRange(props.startTime, props.endTime);
  },
  { immediate: true },
);

function onConfirmClick(): void {
  const error = validateExportTimeRange(props.startTime, props.endTime);
  timeError.value = error;
  if (error) {
    return;
  }
  emit('confirm');
}
</script>

<template>
  <div v-if="props.open" class="audit-export-overlay">
    <section
      ref="containerRef"
      class="audit-export-dialog"
      role="dialog"
      aria-modal="true"
      aria-labelledby="auditExportDialogTitle"
      :aria-busy="props.loading"
      tabindex="-1"
    >
      <h2 id="auditExportDialogTitle">{{ title }}</h2>
      <template v-if="props.loading">
        <p class="audit-export-dialog__progress" role="status">{{ EXPORT_PROGRESS_TEXT }}</p>
        <div class="audit-export-dialog__actions">
          <button type="button" disabled>取消</button>
          <button type="button" class="primary-button" disabled aria-busy="true">导出 CSV</button>
        </div>
      </template>
      <template v-else-if="props.error">
        <p class="audit-export-dialog__error" role="alert">{{ props.error }}</p>
        <div class="audit-export-dialog__actions">
          <button ref="closeRef" type="button" @click="emit('close')">关闭</button>
          <button type="button" class="primary-button" @click="emit('confirm')">重试</button>
        </div>
      </template>
      <template v-else>
        <p class="audit-export-dialog__body">{{ body }}</p>
        <div class="audit-export-dialog__times">
          <div class="audit-export-dialog__time">
            <span class="audit-export-dialog__label">开始时间（含）</span>
            <span class="audit-export-dialog__value">{{ props.startTime.trim() || '—' }}</span>
            <p
              v-if="timeError?.startInvalid"
              id="auditExportStartTimeError"
              class="audit-export-dialog__field-error"
              role="alert"
            >
              {{ timeError.message }}
            </p>
          </div>
          <div class="audit-export-dialog__time">
            <span class="audit-export-dialog__label">结束时间（不含）</span>
            <span class="audit-export-dialog__value">{{ props.endTime.trim() || '—' }}</span>
            <p
              v-if="timeError?.endInvalid"
              id="auditExportEndTimeError"
              class="audit-export-dialog__field-error"
              role="alert"
            >
              {{ timeError.message }}
            </p>
          </div>
        </div>
        <div class="audit-export-dialog__actions">
          <button ref="cancelRef" type="button" @click="emit('close')">取消</button>
          <button type="button" class="primary-button" @click="onConfirmClick">导出 CSV</button>
        </div>
      </template>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/AuditExportDialog.scss"></style>
