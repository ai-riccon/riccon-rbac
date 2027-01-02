<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRouter } from 'vue-router';

import { useAuthStore } from '@/stores/auth';
import { useAuthzStore } from '@/stores/authz';
import { useAuditStore } from '@/stores/audit';
import LoginAuditPanel from '@/views/audit/LoginAuditPanel.vue';
import OperationAuditPanel from '@/views/audit/OperationAuditPanel.vue';

defineOptions({ name: 'AuditLogPage' });

type AuditTab = 'operation' | 'login';
const router = useRouter();
const authStore = useAuthStore();
const authzStore = useAuthzStore();
const store = useAuditStore();
const activeTab = ref<AuditTab>('operation');
const canSensitive = computed(() => authzStore.hasPermission('sys:sensitive-data:view'));

function handleBack(): void {
  void router.push(authzStore.lastAvailableRoute ?? '/');
}

function handleLogout(): void {
  authStore.signOut();
  authzStore.reset();
  void router.push('/login');
}

function redirectToLogin(): void {
  authStore.signOut();
  authzStore.reset();
  const current = router.currentRoute.value;
  if (current.path !== '/login') {
    void router.replace({ path: '/login', query: { redirect: current.fullPath } });
  }
}

watch(
  () =>
    store.operation.errorCode === 100002
    || store.login.errorCode === 100002
    || store.fullAccountErrorCode === 100002,
  (unauthorized) => {
    if (unauthorized) {
      redirectToLogin();
    }
  },
);
</script>

<template>
  <main class="audit-page">
    <header class="audit-page__header">
      <h1>审计日志</h1>
      <p>查询操作审计与登录日志；日志仅支持查询与导出，不提供修改或删除。</p>
    </header>
    <p class="audit-page__banner" role="status">
      审计日志仅支持查询与导出，不提供修改或删除（含超级管理员）；保留期限不少于 180 天；查询结果中的账号默认脱敏。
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
  </main>
</template>

<style scoped lang="scss" src="./styles/AuditLogPage.scss"></style>
