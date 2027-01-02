<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue';

import type { LoginLogItem } from '@/api/audit';
import {
  EVENT_TYPE_LABELS,
  RESULT_LABELS,
  displayOrDash,
  formatAuditTime,
} from '@/views/audit/auditFormat';
import { useAuditOverlayFocus } from '@/views/audit/useAuditOverlayFocus';

defineOptions({ name: 'LoginAuditDetailDrawer' });

const props = withDefaults(
  defineProps<{
    open: boolean;
    item: LoginLogItem | null;
    canSensitive: boolean;
  }>(),
  { item: null },
);

const emit = defineEmits<{ close: []; 'view-full': [item: LoginLogItem] }>();
const copyMessage = ref('');
const copyFailed = ref(false);
let copyTimer: ReturnType<typeof setTimeout> | null = null;

const detailText = computed(() => {
  const item = props.item;
  if (!item) {
    return '';
  }
  return [
    `日志标识：${item.logId}`,
    `操作时间：${formatAuditTime(item.operateTime)}`,
    `登录账号：${displayOrDash(item.loginAccount)}`,
    `事件类型：${EVENT_TYPE_LABELS[item.eventType]}`,
    `来源地址：${displayOrDash(item.sourceIp)}`,
    `结果：${RESULT_LABELS[item.resultStatus]}`,
    `失败原因：${displayOrDash(item.failureReason)}`,
    `操作人标识：${item.operatorId}`,
    `操作人账号：${item.operatorAccount ? item.operatorAccount : '—'}`,
  ].join('\n');
});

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

async function copyDetail(): Promise<void> {
  try {
    if (!navigator.clipboard || typeof navigator.clipboard.writeText !== 'function') {
      throw new Error('clipboard unavailable');
    }
    await navigator.clipboard.writeText(detailText.value);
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
</script>

<template>
  <div v-if="props.open && props.item" class="audit-drawer-overlay">
    <section
      ref="containerRef"
      class="audit-drawer"
      role="dialog"
      aria-modal="true"
      aria-labelledby="login-audit-detail-title"
      tabindex="-1"
    >
      <header class="audit-drawer__header">
        <h2 id="login-audit-detail-title">登录日志详情</h2>
        <button type="button" aria-label="关闭详情抽屉" @click="handleClose">关闭详情抽屉</button>
      </header>
      <p class="audit-drawer__readonly">只读详情：日志不可修改或删除。</p>
      <p class="audit-drawer__readonly">登录日志不包含变更前后值；仅记录登录事件事实。</p>
      <dl class="audit-detail-list">
        <div><dt>日志标识</dt><dd>{{ props.item.logId }}</dd></div>
        <div><dt>操作时间</dt><dd>{{ formatAuditTime(props.item.operateTime) }}</dd></div>
        <div><dt>登录账号</dt><dd>{{ displayOrDash(props.item.loginAccount) }}</dd></div>
        <div><dt>事件类型</dt><dd>{{ EVENT_TYPE_LABELS[props.item.eventType] }}</dd></div>
        <div><dt>来源地址</dt><dd>{{ displayOrDash(props.item.sourceIp) }}</dd></div>
        <div><dt>结果</dt><dd>{{ RESULT_LABELS[props.item.resultStatus] }}</dd></div>
        <div><dt>失败原因</dt><dd>{{ displayOrDash(props.item.failureReason) }}</dd></div>
        <div><dt>操作人标识</dt><dd>{{ props.item.operatorId }}</dd></div>
        <div>
          <dt>操作人账号</dt>
          <dd>{{ props.item.operatorAccount ? props.item.operatorAccount : '—' }}</dd>
        </div>
      </dl>
      <div class="audit-drawer__footer">
        <button type="button" class="text-button" @click="copyDetail">复制详情文本</button>
        <button
          v-if="props.canSensitive"
          type="button"
          class="primary-button"
          @click="emit('view-full', props.item)"
        >
          查看完整账号
        </button>
        <button type="button" aria-label="关闭详情抽屉" @click="handleClose">关闭详情抽屉</button>
      </div>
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
