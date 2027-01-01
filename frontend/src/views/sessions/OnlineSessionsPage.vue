<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';

import type { OnlineSessionItem } from '@/api/auth-session';
import { isBusinessError } from '@/api/http';
import { useAuthSessionStore } from '@/stores/auth-session';
import SessionsConfirmDialog from '@/views/sessions/SessionsConfirmDialog.vue';
import OnlineSessionsFilterPanel from '@/views/sessions/OnlineSessionsFilterPanel.vue';
import OnlineSessionsTable from '@/views/sessions/OnlineSessionsTable.vue';
import {
  OFFSET_LIMIT_MESSAGE,
  isOffsetAllowed,
  mapForceOfflineError,
  mapOnlineSessionsLoadError,
} from '@/views/sessions/sessionFormat';

defineOptions({ name: 'OnlineSessionsPage' });

const props = withDefaults(
  defineProps<{
    canForceLogout?: boolean;
  }>(),
  {
    canForceLogout: false,
  },
);

const emit = defineEmits<{
  logout: [];
}>();

const STATUS_DURATION_MS = 4000;

const store = useAuthSessionStore();
const pageError = ref('');
const statusMessage = ref('');
const dialogTarget = ref<OnlineSessionItem | null>(null);
const dialogReturnFocus = ref<HTMLElement | null>(null);
let statusTimer: ReturnType<typeof setTimeout> | null = null;

const loadingError = computed(() =>
  store.errorCode === null ? '' : mapOnlineSessionsLoadError(store.errorCode),
);
const isForbidden = computed(() => store.errorCode === 100003);
const showRetryForceOffline = computed(
  () => store.hasPendingForceOfflineRetry && pageError.value.length > 0,
);

onMounted(() => {
  void store.refresh();
});

onBeforeUnmount(() => {
  if (statusTimer !== null) {
    clearTimeout(statusTimer);
  }
});

function showStatus(message: string): void {
  statusMessage.value = message;
  if (statusTimer !== null) {
    clearTimeout(statusTimer);
  }
  statusTimer = setTimeout(() => {
    statusMessage.value = '';
    statusTimer = null;
  }, STATUS_DURATION_MS);
}

async function runQuery(filters: { loginAccount: string; sourceIp: string }): Promise<void> {
  pageError.value = '';
  await store.query(filters);
}

async function handleClearFilters(): Promise<void> {
  pageError.value = '';
  await store.clearFilters();
}

async function handleRemoveFilter(key: 'loginAccount' | 'sourceIp'): Promise<void> {
  pageError.value = '';
  await store.removeFilter(key);
}

async function handleRefresh(): Promise<void> {
  if (store.loading) {
    return;
  }
  pageError.value = '';
  await store.refresh();
}

async function handlePageChange(pageNum: number): Promise<void> {
  if (!isOffsetAllowed(pageNum, store.pageSize)) {
    pageError.value = OFFSET_LIMIT_MESSAGE;
    return;
  }
  pageError.value = '';
  await store.setPage(pageNum);
}

async function handlePageSizeChange(pageSize: number): Promise<void> {
  pageError.value = '';
  await store.setPageSize(pageSize);
}

function openForceOfflineDialog(item: OnlineSessionItem, event: MouseEvent): void {
  pageError.value = '';
  dialogReturnFocus.value = event.currentTarget instanceof HTMLElement ? event.currentTarget : null;
  dialogTarget.value = item;
}

function closeDialog(): void {
  dialogTarget.value = null;
}

async function confirmForceOffline(): Promise<void> {
  const target = dialogTarget.value;
  if (!target || store.forceOfflineSubmitting) {
    return;
  }
  try {
    const result = await store.forceOffline({
      userId: target.userId,
      loginAccount: target.loginAccount,
    });
    dialogTarget.value = null;
    pageError.value = '';
    showStatus(
      `已强制下线「${target.loginAccount}」，共失效 ${result.invalidatedSessionCount} 个会话；已写入登录日志与操作审计。`,
    );
    await store.refresh();
  } catch (error) {
    dialogTarget.value = null;
    await handleForceOfflineError(error);
  }
}

async function retryForceOffline(): Promise<void> {
  const pending = store.pendingForceOffline;
  if (!pending || store.forceOfflineSubmitting) {
    return;
  }
  try {
    const result = await store.retryForceOffline();
    pageError.value = '';
    showStatus(
      `已强制下线「${pending.loginAccount}」，共失效 ${result.invalidatedSessionCount} 个会话；已写入登录日志与操作审计。`,
    );
    await store.refresh();
  } catch (error) {
    await handleForceOfflineError(error);
  }
}

async function handleForceOfflineError(error: unknown): Promise<void> {
  const errorCode = isBusinessError(error) ? error.code : -1;
  pageError.value = mapForceOfflineError(errorCode);
  if (errorCode === 100004 || errorCode === 100005) {
    await store.refresh();
  }
}
</script>

<template>
  <main class="online-sessions-page">
    <header class="page-header">
      <div>
        <h1 class="page-title">在线会话</h1>
        <p class="page-description">查看当前在线会话；强制下线将使用户全部在线会话立即失效。</p>
      </div>
      <button
        type="button"
        class="primary-button"
        :disabled="store.loading"
        :aria-busy="store.loading"
        @click="handleRefresh"
      >
        {{ store.loading ? '正在刷新…' : '刷新列表' }}
      </button>
    </header>

    <p v-if="!props.canForceLogout && !isForbidden" class="readonly-banner">
      只读模式：仅可查看在线会话；强制下线入口已隐藏。
    </p>

    <p v-if="statusMessage" class="status-message" role="status">{{ statusMessage }}</p>
    <div v-if="pageError" class="page-error" role="alert">
      <span>{{ pageError }}</span>
      <button
        v-if="showRetryForceOffline"
        type="button"
        class="secondary-button"
        :disabled="store.forceOfflineSubmitting"
        @click="retryForceOffline"
      >
        重试
      </button>
    </div>

    <section v-if="isForbidden" class="state-card" role="alert">
      <h2 class="state-title">无权限访问</h2>
      <p class="state-text">{{ loadingError }}</p>
      <div class="state-actions">
        <button type="button" class="secondary-button" disabled aria-disabled="true">返回上一个可用页面</button>
        <button type="button" class="secondary-button" @click="emit('logout')">退出登录</button>
      </div>
    </section>

    <template v-else>
      <OnlineSessionsFilterPanel
        :loading="store.loading"
        :applied-login-account="store.filters.loginAccount"
        :applied-source-ip="store.filters.sourceIp"
        @query="runQuery"
        @clear="handleClearFilters"
        @remove-filter="handleRemoveFilter"
      />

      <section
        v-if="store.loading && store.items.length === 0"
        class="state-card"
        role="status"
        aria-label="正在加载在线会话…"
      >
        <p class="state-text">正在加载在线会话…</p>
        <div class="skeleton-table" aria-hidden="true">
          <div v-for="row in 5" :key="row" class="skeleton-row"></div>
        </div>
      </section>

      <section v-else-if="loadingError" class="state-card" role="alert">
        <p class="state-text">{{ loadingError }}</p>
        <button type="button" class="secondary-button" @click="handleRefresh">重试</button>
      </section>

      <section v-else-if="store.items.length === 0" class="state-card">
        <h2 class="state-title">当前没有在线会话</h2>
        <p class="state-text">用户登录后会显示在这里；会话到期或被强制下线后会自动移除。</p>
        <button type="button" class="secondary-button" :disabled="store.loading" @click="handleRefresh">
          刷新列表
        </button>
      </section>

      <OnlineSessionsTable
        v-else
        :items="store.items"
        :total="store.total"
        :page-num="store.pageNum"
        :page-size="store.pageSize"
        :loading="store.loading"
        :can-force-logout="props.canForceLogout"
        @page-change="handlePageChange"
        @page-size-change="handlePageSizeChange"
        @force-offline="openForceOfflineDialog"
      />
    </template>

    <SessionsConfirmDialog
      v-if="dialogTarget"
      :login-account="dialogTarget.loginAccount"
      :submitting="store.forceOfflineSubmitting"
      :return-focus-to="dialogReturnFocus"
      @confirm="confirmForceOffline"
      @cancel="closeDialog"
    />
  </main>
</template>

<style scoped lang="scss" src="./OnlineSessionsPage.scss"></style>
