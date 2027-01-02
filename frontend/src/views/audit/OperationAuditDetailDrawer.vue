<script setup lang="ts">
import { onBeforeUnmount, ref } from 'vue';

import type { OperationLogItem } from '@/api/audit';
import {
  MODULE_LABELS,
  OPERATION_LABELS,
  RESULT_LABELS,
  TARGET_LABELS,
  displayOrDash,
  formatAuditTime,
} from '@/views/audit/auditFormat';
import { useAuditOverlayFocus } from '@/views/audit/useAuditOverlayFocus';

defineOptions({ name: 'OperationAuditDetailDrawer' });

const props = withDefaults(
  defineProps<{
    open: boolean;
    item: OperationLogItem | null;
    canSensitive: boolean;
  }>(),
  { item: null },
);

const emit = defineEmits<{ close: []; 'view-full': [item: OperationLogItem] }>();
const copyMessage = ref('');
const copyFailed = ref(false);
let copyTimer: ReturnType<typeof setTimeout> | null = null;

function clearCopyMessage(): void {
  if (copyTimer !== null) {
    clearTimeout(copyTimer);
    copyTimer = null;
  }
  copyMessage.value = '';
  copyFailed.value = false;
}

function showCopyMessage(message: string, failed: boolean): void {
  clearCopyMessage();
  copyFailed.value = failed;
  copyMessage.value = message;
  if (failed) {
    return;
  }
  copyTimer = setTimeout(() => {
    copyMessage.value = '';
    copyFailed.value = false;
    copyTimer = null;
  }, 4000);
}

async function copyText(text: string): Promise<void> {
  try {
    if (!navigator.clipboard || typeof navigator.clipboard.writeText !== 'function') {
      throw new Error('clipboard unavailable');
    }
    await navigator.clipboard.writeText(text);
    showCopyMessage('已复制到剪贴板', false);
  } catch {
    showCopyMessage('复制失败，请手动选择文本复制。', true);
  }
}

function handleClose(): void {
  clearCopyMessage();
  emit('close');
}

const containerRef = useAuditOverlayFocus(() => props.open && props.item !== null, handleClose);

onBeforeUnmount(clearCopyMessage);

function snapshotText(value: string): string {
  return value.trim().length > 0 ? value : '无快照数据';
}

function copySnapshot(value: string): void {
  void copyText(snapshotText(value));
}
</script>

<template>
  <div v-if="props.open && props.item" class="audit-drawer-overlay">
    <section
      ref="containerRef"
      class="audit-drawer"
      role="dialog"
      aria-modal="true"
      aria-labelledby="operation-audit-detail-title"
      tabindex="-1"
    >
      <header class="audit-drawer__header">
        <h2 id="operation-audit-detail-title">操作审计详情</h2>
        <button type="button" aria-label="关闭详情抽屉" @click="handleClose">关闭详情抽屉</button>
      </header>
      <p class="audit-drawer__readonly">只读详情：日志不可修改或删除。</p>
      <dl class="audit-detail-list">
        <div><dt>日志标识</dt><dd>{{ props.item.logId }}</dd></div>
        <div><dt>操作时间</dt><dd>{{ formatAuditTime(props.item.operateTime) }}</dd></div>
        <div><dt>操作人</dt><dd>{{ displayOrDash(props.item.operatorAccount) }}</dd></div>
        <div><dt>操作人标识</dt><dd>{{ props.item.operatorId }}</dd></div>
        <div><dt>来源地址</dt><dd>{{ displayOrDash(props.item.sourceIp) }}</dd></div>
        <div><dt>模块</dt><dd>{{ MODULE_LABELS[props.item.moduleType] }}</dd></div>
        <div><dt>操作类型</dt><dd>{{ OPERATION_LABELS[props.item.operationType] }}</dd></div>
        <div><dt>操作对象类型</dt><dd>{{ TARGET_LABELS[props.item.targetType] }}</dd></div>
        <div><dt>操作对象标识</dt><dd>{{ displayOrDash(props.item.targetId) }}</dd></div>
        <div><dt>操作对象</dt><dd>{{ displayOrDash(props.item.targetName) }}</dd></div>
        <div><dt>结果</dt><dd>{{ RESULT_LABELS[props.item.resultStatus] }}</dd></div>
        <div><dt>失败原因</dt><dd>{{ displayOrDash(props.item.failureReason) }}</dd></div>
        <div class="audit-detail-list__json">
          <dt>变更前值</dt>
          <dd>
            <pre>{{ snapshotText(props.item.changeBefore) }}</pre>
            <button
              type="button"
              class="text-button"
              aria-label="复制变更前值 JSON"
              @click="copySnapshot(props.item.changeBefore)"
            >
              复制变更前值 JSON
            </button>
          </dd>
        </div>
        <div class="audit-detail-list__json">
          <dt>变更后值</dt>
          <dd>
            <pre>{{ snapshotText(props.item.changeAfter) }}</pre>
            <button
              type="button"
              class="text-button"
              aria-label="复制变更后值 JSON"
              @click="copySnapshot(props.item.changeAfter)"
            >
              复制变更后值 JSON
            </button>
          </dd>
        </div>
        <div class="audit-detail-list__json">
          <dt>扩展信息</dt>
          <dd>
            <pre>{{ snapshotText(props.item.extraInfo) }}</pre>
            <button
              type="button"
              class="text-button"
              aria-label="复制扩展信息 JSON"
              @click="copySnapshot(props.item.extraInfo)"
            >
              复制扩展信息 JSON
            </button>
          </dd>
        </div>
      </dl>
      <footer class="audit-drawer__footer">
        <button
          v-if="props.canSensitive"
          type="button"
          class="primary-button"
          @click="emit('view-full', props.item)"
        >
          查看完整操作人账号
        </button>
        <button type="button" aria-label="关闭详情抽屉" @click="handleClose">关闭详情抽屉</button>
      </footer>
      <div
        v-if="copyMessage"
        class="audit-copy-toast"
        :class="{ 'is-error': copyFailed }"
        :role="copyFailed ? 'alert' : 'status'"
        aria-live="polite"
      >
        <span>{{ copyMessage }}</span>
        <button type="button" aria-label="关闭复制提示" @click="clearCopyMessage">关闭</button>
      </div>
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/AuditDetailDrawer.scss"></style>
