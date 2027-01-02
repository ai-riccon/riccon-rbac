<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';

import type { OperationLogItem } from '@/api/audit';
import { useAuditStore, type OperationFilters } from '@/stores/audit';
import AuditFullAccountDialog from '@/views/audit/AuditFullAccountDialog.vue';
import AuditPagination from '@/views/audit/AuditPagination.vue';
import OperationAuditDetailDrawer from '@/views/audit/OperationAuditDetailDrawer.vue';
import OperationAuditFilter from '@/views/audit/OperationAuditFilter.vue';
import OperationAuditTable from '@/views/audit/OperationAuditTable.vue';
import {
  MODULE_LABELS,
  OPERATION_LABELS,
  RESULT_LABELS,
  hasOperationFilters,
  validateQueryTimeRange,
} from '@/views/audit/auditFormat';

defineOptions({ name: 'OperationAuditPanel' });
const props = defineProps<{ canSensitive: boolean }>();
const emit = defineEmits<{ back: []; logout: [] }>();
const store = useAuditStore();
const timeError = ref('');

const filters = computed(() => store.operation.filters);
const hasFilters = computed(() => hasOperationFilters(filters.value));
const isEmpty = computed(() =>
  !store.operation.initializing && !store.operation.loading
  && store.operation.errorCode === null && store.operation.list.length === 0);
const loadingError = computed(() => {
  const code = store.operation.errorCode;
  if (code === 170001 || code === 170002 || code === 100001) {
    return store.operation.errorMessage;
  }
  return '操作审计加载失败。请稍后重试；若持续失败请联系管理员。';
});
const selectedConditions = computed(() => {
  const chips: Array<{ field: keyof OperationFilters; label: string }> = [];
  const current = filters.value;
  if (current.startTime.trim()) {
    chips.push({ field: 'startTime', label: `开始时间：${current.startTime}` });
  }
  if (current.endTime.trim()) {
    chips.push({ field: 'endTime', label: `结束时间：${current.endTime}` });
  }
  if (current.operatorAccount.trim()) {
    chips.push({ field: 'operatorAccount', label: `操作人账号：${current.operatorAccount.trim()}` });
  }
  if (current.moduleType !== 'ALL') {
    chips.push({ field: 'moduleType', label: `模块：${MODULE_LABELS[current.moduleType]}` });
  }
  if (current.operationType !== 'ALL') {
    chips.push({ field: 'operationType', label: `操作类型：${OPERATION_LABELS[current.operationType]}` });
  }
  if (current.resultStatus !== 'ALL') {
    chips.push({ field: 'resultStatus', label: `结果：${RESULT_LABELS[current.resultStatus]}` });
  }
  return chips;
});

onMounted(() => {
  void store.ensureOperationLogs();
});

function onQuery(): void {
  const error = validateQueryTimeRange(filters.value.startTime, filters.value.endTime);
  timeError.value = error ?? '';
  if (error) {
    return;
  }
  void store.queryOperationLogs();
}

function onClear(): void {
  timeError.value = '';
  store.clearOperationFilters();
  void store.queryOperationLogs();
}

function removeCondition(field: keyof OperationFilters): void {
  timeError.value = '';
  if (field === 'moduleType' || field === 'operationType' || field === 'resultStatus') {
    store.setOperationFilters({ [field]: 'ALL' } as Partial<OperationFilters>);
  } else {
    store.setOperationFilters({ [field]: '' } as Partial<OperationFilters>);
  }
  void store.queryOperationLogs();
}

function openDetail(item: OperationLogItem): void {
  store.openOperationDetail(item);
}

function viewFullAccount(item: OperationLogItem): void {
  void store.openFullAccount('OPERATION_LOG', item.logId, item.operateTime);
}
</script>

<template>
  <section class="audit-panel">
    <OperationAuditFilter
      :filters="filters"
      :loading="store.operation.loading"
      :selected-conditions="selectedConditions"
      :time-error="timeError"
      @update:filters="store.setOperationFilters"
      @query="onQuery"
      @clear="onClear"
      @remove-condition="removeCondition"
    />

    <section v-if="store.isOperationForbidden" class="state-card" role="alert">
      <p>无权限访问。当前账号缺少审计日志查询权限（sys:audit:query）。</p>
      <button type="button" @click="emit('back')">返回上一个可用页面</button>
      <button type="button" @click="emit('logout')">退出登录</button>
    </section>
    <section
      v-else-if="store.operation.initializing || (store.operation.loading && store.operation.list.length === 0)"
      class="state-card"
      role="status"
      aria-busy="true"
    >
      <p>正在加载操作审计记录…</p>
    </section>
    <section v-else-if="store.operation.errorCode !== null" class="state-card" role="alert">
      <p>{{ loadingError }}</p>
      <button
        v-if="store.operation.errorCode === 170002"
        type="button"
        class="primary-button"
        @click="store.resetOperationPaging()"
      >
        回到第 1 页
      </button>
      <button
        type="button"
        :class="{ 'primary-button': store.operation.errorCode !== 170002 }"
        @click="store.loadOperationLogs()"
      >
        重试
      </button>
      <button type="button" @click="emit('back')">返回上一个可用页面</button>
    </section>
    <section v-else-if="isEmpty" class="state-card">
      <p>{{ hasFilters ? '没有符合条件的操作审计记录' : '暂无操作审计记录' }}</p>
      <p v-if="hasFilters">调整或清除筛选条件后重试。</p>
      <p v-else>管理写操作、改密、查看完整信息与导出等事件会记录在这里。</p>
      <button v-if="hasFilters" type="button" @click="onClear">清除全部筛选</button>
    </section>
    <template v-else>
      <OperationAuditTable :items="store.operation.list" @detail="openDetail" />
      <AuditPagination
        :total="store.operation.total"
        :total-capped="store.operation.totalCapped"
        :page-num="store.operation.pageNum"
        :page-size="store.operation.pageSize"
        :next-cursor="store.operation.nextCursor"
        :cursor-mode="store.operation.cursorMode"
        :can-prev-cursor="store.operation.cursorHistory.length > 0"
        :loading="store.operation.loading"
        @prev="store.setOperationPage(store.operation.pageNum - 1)"
        @next="store.nextOperationPage()"
        @prev-cursor="store.prevOperationCursorPage()"
        @reset="store.resetOperationPaging()"
        @page-size="store.setOperationPageSize($event)"
      />
    </template>

    <OperationAuditDetailDrawer
      :open="store.operation.detail !== null"
      :item="store.operation.detail"
      :can-sensitive="props.canSensitive"
      @close="store.closeOperationDetail()"
      @view-full="viewFullAccount"
    />
    <AuditFullAccountDialog
      :open="store.fullAccountOpen"
      :loading="store.fullAccountLoading"
      :data="store.fullAccountData"
      :error="store.fullAccountError"
      :info="store.fullAccountInfo"
      @close="store.closeFullAccount()"
    />
  </section>
</template>

<style scoped lang="scss" src="./styles/AuditPanels.scss"></style>
