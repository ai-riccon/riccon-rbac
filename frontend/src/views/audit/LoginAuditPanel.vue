<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';

import type { LoginLogItem } from '@/api/audit';
import { useAuditStore, type LoginFilters } from '@/stores/audit';
import AuditFullAccountDialog from '@/views/audit/AuditFullAccountDialog.vue';
import AuditPagination from '@/views/audit/AuditPagination.vue';
import LoginAuditDetailDrawer from '@/views/audit/LoginAuditDetailDrawer.vue';
import LoginAuditFilter from '@/views/audit/LoginAuditFilter.vue';
import LoginAuditTable from '@/views/audit/LoginAuditTable.vue';
import {
  EVENT_TYPE_LABELS,
  RESULT_LABELS,
  hasLoginFilters,
  validateQueryTimeRange,
} from '@/views/audit/auditFormat';

defineOptions({ name: 'LoginAuditPanel' });
const props = defineProps<{ canSensitive: boolean }>();
const emit = defineEmits<{ back: []; logout: [] }>();
const store = useAuditStore();
const timeError = ref('');

const filters = computed(() => store.login.filters);
const hasFilters = computed(() => hasLoginFilters(filters.value));
const isEmpty = computed(() =>
  !store.login.initializing && !store.login.loading
  && store.login.errorCode === null && store.login.list.length === 0);
const loadingError = computed(() => {
  const code = store.login.errorCode;
  if (code === 170001 || code === 170002 || code === 100001) {
    return store.login.errorMessage;
  }
  return '登录日志加载失败。请稍后重试；若持续失败请联系管理员。';
});
const selectedConditions = computed(() => {
  const chips: Array<{ field: keyof LoginFilters; label: string }> = [];
  const current = filters.value;
  if (current.startTime.trim()) {
    chips.push({ field: 'startTime', label: `开始时间：${current.startTime}` });
  }
  if (current.endTime.trim()) {
    chips.push({ field: 'endTime', label: `结束时间：${current.endTime}` });
  }
  if (current.loginAccount.trim()) {
    chips.push({ field: 'loginAccount', label: `登录账号：${current.loginAccount.trim()}` });
  }
  if (current.sourceIp.trim()) {
    chips.push({ field: 'sourceIp', label: `来源地址：${current.sourceIp.trim()}` });
  }
  if (current.eventType !== 'ALL') {
    chips.push({ field: 'eventType', label: `事件类型：${EVENT_TYPE_LABELS[current.eventType]}` });
  }
  if (current.resultStatus !== 'ALL') {
    chips.push({ field: 'resultStatus', label: `结果：${RESULT_LABELS[current.resultStatus]}` });
  }
  return chips;
});

onMounted(() => {
  void store.ensureLoginLogs();
});

function onQuery(): void {
  const error = validateQueryTimeRange(filters.value.startTime, filters.value.endTime);
  timeError.value = error ?? '';
  if (error) {
    return;
  }
  void store.queryLoginLogs();
}

function onClear(): void {
  timeError.value = '';
  store.clearLoginFilters();
  void store.queryLoginLogs();
}

function removeCondition(field: keyof LoginFilters): void {
  timeError.value = '';
  if (field === 'eventType' || field === 'resultStatus') {
    store.setLoginFilters({ [field]: 'ALL' } as Partial<LoginFilters>);
  } else {
    store.setLoginFilters({ [field]: '' } as Partial<LoginFilters>);
  }
  void store.queryLoginLogs();
}

function openDetail(item: LoginLogItem): void {
  store.openLoginDetail(item);
}

function viewFullAccount(item: LoginLogItem): void {
  void store.openFullAccount('LOGIN_LOG', item.logId, item.operateTime);
}
</script>

<template>
  <section class="audit-panel">
    <LoginAuditFilter
      :filters="filters"
      :loading="store.login.loading"
      :selected-conditions="selectedConditions"
      :time-error="timeError"
      @update:filters="store.setLoginFilters"
      @query="onQuery"
      @clear="onClear"
      @remove-condition="removeCondition"
    />

    <section v-if="store.isLoginForbidden" class="state-card" role="alert">
      <p>无权限访问。当前账号缺少审计日志查询权限（sys:audit:query）。</p>
      <button type="button" @click="emit('back')">返回上一个可用页面</button>
      <button type="button" @click="emit('logout')">退出登录</button>
    </section>
    <section
      v-else-if="store.login.initializing || (store.login.loading && store.login.list.length === 0)"
      class="state-card"
      role="status"
      aria-busy="true"
    >
      <p>正在加载登录日志…</p>
    </section>
    <section v-else-if="store.login.errorCode !== null" class="state-card" role="alert">
      <p>{{ loadingError }}</p>
      <button
        v-if="store.login.errorCode === 170002"
        type="button"
        class="primary-button"
        @click="store.resetLoginPaging()"
      >
        回到第 1 页
      </button>
      <button
        type="button"
        :class="{ 'primary-button': store.login.errorCode !== 170002 }"
        @click="store.loadLoginLogs()"
      >
        重试
      </button>
      <button type="button" @click="emit('back')">返回上一个可用页面</button>
    </section>
    <section v-else-if="isEmpty" class="state-card">
      <p>{{ hasFilters ? '没有符合条件的登录日志' : '暂无登录日志' }}</p>
      <p v-if="hasFilters">调整或清除筛选条件后重试。</p>
      <p v-else>用户登录、退出或被强制下线后会记录在此。</p>
      <button v-if="hasFilters" type="button" @click="onClear">清除全部筛选</button>
    </section>
    <template v-else>
      <LoginAuditTable :items="store.login.list" @detail="openDetail" />
      <AuditPagination
        :total="store.login.total"
        :total-capped="store.login.totalCapped"
        :page-num="store.login.pageNum"
        :page-size="store.login.pageSize"
        :next-cursor="store.login.nextCursor"
        :cursor-mode="store.login.cursorMode"
        :can-prev-cursor="store.login.cursorHistory.length > 0"
        :loading="store.login.loading"
        @prev="store.setLoginPage(store.login.pageNum - 1)"
        @next="store.nextLoginPage()"
        @prev-cursor="store.prevLoginCursorPage()"
        @reset="store.resetLoginPaging()"
        @page-size="store.setLoginPageSize($event)"
      />
    </template>

    <LoginAuditDetailDrawer
      :open="store.login.detail !== null"
      :item="store.login.detail"
      :can-sensitive="props.canSensitive"
      @close="store.closeLoginDetail()"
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
