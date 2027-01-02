<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue';
import { useRouter } from 'vue-router';

import { useAuthStore } from '@/stores/auth';
import { useAuthzStore } from '@/stores/authz';
import { useAuditStore } from '@/stores/audit';
import AuditExportDialog from '@/views/audit/AuditExportDialog.vue';
import LoginAuditPanel from '@/views/audit/LoginAuditPanel.vue';
import OperationAuditPanel from '@/views/audit/OperationAuditPanel.vue';
import { loginExportSummary, operationExportSummary } from '@/views/audit/auditExport';

defineOptions({ name: 'AuditLogPage' });

type AuditTab = 'operation' | 'login';
const router = useRouter();
const authStore = useAuthStore();
const authzStore = useAuthzStore();
const store = useAuditStore();
const activeTab = ref<AuditTab>('operation');
const canSensitive = computed(() => authzStore.hasPermission('sys:sensitive-data:view'));
const canExport = computed(() => authzStore.hasPermission('sys:audit:export'));
const exportStartTime = computed(() => (
  store.exportTab === 'operation' ? store.operation.filters.startTime : store.login.filters.startTime
));
const exportEndTime = computed(() => (
  store.exportTab === 'operation' ? store.operation.filters.endTime : store.login.filters.endTime
));
const exportSummary = computed(() => (
  store.exportTab === 'operation'
    ? operationExportSummary(store.operation.filters)
    : loginExportSummary(store.login.filters)
));
let exportNoticeTimer: ReturnType<typeof setTimeout> | null = null;

function handleBack(): void {
  void router.push(authzStore.lastAvailableRoute ?? '/');
}

function handleLogout(): void {
  authStore.signOut();
  authzStore.reset();
  store.$reset();
  void router.push('/login');
}

function redirectToLogin(): void {
  authStore.signOut();
  authzStore.reset();
  store.$reset();
  const current = router.currentRoute.value;
  if (current.path !== '/login') {
    void router.replace({ path: '/login', query: { redirect: current.fullPath } });
  }
}

function openExport(): void {
  store.openExportDialog(activeTab.value);
}

watch(
  () =>
    store.operation.errorCode === 100002
    || store.login.errorCode === 100002
    || store.fullAccountErrorCode === 100002
    || store.exportErrorCode === 100002,
  (unauthorized) => {
    if (unauthorized) {
      redirectToLogin();
    }
  },
);

watch(
  () => store.exportNotice,
  (notice) => {
    if (exportNoticeTimer) {
      clearTimeout(exportNoticeTimer);
      exportNoticeTimer = null;
    }
    if (notice) {
      exportNoticeTimer = setTimeout(() => {
        store.clearExportNotice();
        exportNoticeTimer = null;
      }, 4000);
    }
  },
  { immediate: true },
);

onBeforeUnmount(() => {
  if (exportNoticeTimer) {
    clearTimeout(exportNoticeTimer);
    exportNoticeTimer = null;
  }
  store.clearExportNotice();
});
</script>

<template>
  <main class="audit-page">
    <header class="audit-page__header">
      <div class="audit-page__heading">
        <h1>审计日志</h1>
        <p>查询操作审计与登录日志；日志仅支持查询与导出，不提供修改或删除。</p>
      </div>
      <button v-if="canExport" type="button" class="audit-page__export" @click="openExport">
        导出 CSV
      </button>
    </header>
    <p class="audit-page__banner" role="status">
      审计日志仅支持查询与导出，不提供修改或删除（含超级管理员）；保留期限不少于 180 天；查询结果中的账号默认脱敏。
    </p>
    <p v-if="store.exportNotice" class="audit-page__toast" role="status">
      {{ store.exportNotice }}
    </p>
    <div class="audit-page__tabs" role="tablist" aria-label="审计日志标签页">
      <button
        id="auditOperationTab"
        type="button"
        role="tab"
        :aria-selected="activeTab === 'operation'"
        :class="{ 'is-active': activeTab === 'operation' }"
        @click="activeTab = 'operation'"
      >
        操作审计
      </button>
      <button
        id="auditLoginTab"
        type="button"
        role="tab"
        :aria-selected="activeTab === 'login'"
        :class="{ 'is-active': activeTab === 'login' }"
        @click="activeTab = 'login'"
      >
        登录日志
      </button>
    </div>
    <OperationAuditPanel
      v-if="activeTab === 'operation'"
      :can-sensitive="canSensitive"
      @back="handleBack"
      @logout="handleLogout"
    />
    <LoginAuditPanel
      v-else
      :can-sensitive="canSensitive"
      @back="handleBack"
      @logout="handleLogout"
    />
    <AuditExportDialog
      :open="store.exportOpen"
      :tab="store.exportTab"
      :start-time="exportStartTime"
      :end-time="exportEndTime"
      :summary="exportSummary"
      :loading="store.exportLoading"
      :error="store.exportError"
      @confirm="store.confirmExport()"
      @close="store.closeExportDialog()"
    />
  </main>
</template>

<style scoped lang="scss" src="./styles/AuditLogPage.scss"></style>
