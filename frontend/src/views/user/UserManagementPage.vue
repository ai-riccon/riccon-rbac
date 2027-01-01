<script setup lang="ts">
import type { UserItem } from '@/api/user';
import UserConfirmDialog from '@/views/user/UserConfirmDialog.vue';
import UserFilterBar from '@/views/user/UserFilterBar.vue';
import UserFormDrawer from '@/views/user/UserFormDrawer.vue';
import UserFullInfoDialog from '@/views/user/UserFullInfoDialog.vue';
import UserResetPasswordDialog from '@/views/user/UserResetPasswordDialog.vue';
import UserTable from '@/views/user/UserTable.vue';
import { useUserManagement } from '@/views/user/useUserManagement';

defineOptions({ name: 'UserManagementPage' });

const props = withDefaults(
  defineProps<{
    readOnly?: boolean;
    permissions?: string[];
  }>(),
  { readOnly: false, permissions: undefined },
);

const emit = defineEmits<{ logout: []; back: [] }>();

const {
  store,
  deptOptions,
  roleOptions,
  statusMessage,
  pageError,
  pageShowRefresh,
  drawerOpen,
  drawerMode,
  editingUser,
  drawerError,
  drawerFieldErrors,
  drawerCanRetry,
  confirmTarget,
  confirmError,
  confirmCanRetry,
  resetTarget,
  resetError,
  resetFieldError,
  resetCanRetry,
  fullInfoOpen,
  fullInfoLoading,
  fullInfoError,
  fullInfoData,
  canCreate,
  canUpdate,
  canStatus,
  canReset,
  canDelete,
  canSensitive,
  isReadOnlyMode,
  showCreateEntry,
  showReadOnlyBanner,
  isForbidden,
  loadingError,
  isLoadFailed,
  isEmpty,
  hasFilters,
  deptPartialWarning,
  roleState,
  deptState,
  selectedConditions,
  currentUserId,
  pageCanRetry,
  readOnlyBanner,
  queryUsers,
  clearAllFilters,
  retryLoad,
  refreshUsers,
  removeFilter,
  setPage,
  onPageSizeChange,
  openCreate,
  openEdit,
  closeDrawer,
  submitForm,
  openDisable,
  openDelete,
  closeConfirm,
  confirmDialogAction,
  enableUser,
  openReset,
  closeReset,
  submitReset,
  retryPendingWrite,
  openFullInfo,
  closeFullInfo,
  reloadDepts,
  reloadRoles,
} = useUserManagement(props);

function onToggleStatus(user: UserItem): void {
  if (user.enableStatus === 'ENABLED') {
    openDisable(user);
  } else {
    void enableUser(user);
  }
}

function confirmTitle(): string {
  return confirmTarget.value?.type === 'delete'
    ? `删除用户「${confirmTarget.value.user.realName}」？`
    : `停用用户「${confirmTarget.value?.user.realName ?? ''}」？`;
}

function confirmBody(): string {
  return confirmTarget.value?.type === 'delete'
    ? '删除后该用户的账号、姓名、部门与角色关联将被清除，全部在线会话立即失效且不可恢复；历史审计记录按保留要求留存。'
    : '停用后该用户将无法登录，其全部在线会话立即失效。你可以在之后重新启用该账号。';
}
</script>

<template>
  <main class="user-page">
    <header class="page-header">
      <div>
        <h1 class="page-title">用户管理</h1>
        <p class="page-description">维护用户账号、归属部门与角色；仅显示当前数据范围内的用户。</p>
        <p class="page-description">登录账号与姓名默认脱敏展示；具备敏感数据查看权限的管理员可查看完整信息。</p>
      </div>
      <button
        v-if="showCreateEntry"
        type="button"
        class="primary-button"
        :disabled="store.loading || store.submitting"
        @click="openCreate"
      >
        新增用户
      </button>
    </header>

    <p v-if="showReadOnlyBanner" class="readonly-banner" role="status">{{ readOnlyBanner }}</p>
    <p v-if="!isForbidden && deptPartialWarning" class="partial-warning" role="status">
      {{ deptPartialWarning }}
      <button type="button" class="text-button" @click="reloadDepts">重试加载</button>
    </p>
    <p v-if="statusMessage" class="status-toast" role="status" aria-live="polite">{{ statusMessage }}</p>
    <p v-if="pageError" class="page-error" role="alert">
      {{ pageError }}
      <button v-if="pageShowRefresh" type="button" class="text-button" @click="refreshUsers">刷新数据</button>
      <button v-if="pageCanRetry" type="button" class="text-button" @click="retryPendingWrite">重试上次操作</button>
    </p>

    <section v-if="isForbidden" class="state-card" role="alert">
      <p>无权限访问。当前账号缺少用户管理查询权限（sys:user:list），如需访问请联系管理员授权。</p>
      <button type="button" @click="emit('back')">返回上一个可用页面</button>
      <button type="button" @click="emit('logout')">退出登录</button>
    </section>

    <section v-else-if="store.initializing" class="state-card" role="status" aria-busy="true">
      <p>正在校验会话并加载权限…</p>
    </section>

    <section v-else-if="isLoadFailed" class="state-card" role="alert">
      <p>{{ loadingError }}</p>
      <button type="button" class="primary-button" @click="retryLoad">重试</button>
      <button type="button" @click="emit('back')">返回上一个可用页面</button>
    </section>

    <template v-else>
      <UserFilterBar
        :filters="store.filters"
        :dept-options="deptOptions"
        :dept-state="deptState"
        :loading="store.loading"
        :selected-conditions="selectedConditions"
        @update:filters="store.setFilters"
        @query="queryUsers"
        @clear="clearAllFilters"
        @remove-filter="removeFilter"
        @retry-dept="reloadDepts"
      />

      <section v-if="isEmpty" class="state-card">
        <p>{{ hasFilters ? '没有符合筛选条件的用户' : '暂无用户' }}</p>
        <p v-if="hasFilters">调整筛选条件，或清除全部筛选后重试。</p>
        <p v-else>创建用户以分配归属部门与角色。</p>
        <button v-if="hasFilters" type="button" @click="clearAllFilters">清除全部筛选</button>
        <button v-else-if="canCreate && !isReadOnlyMode" type="button" class="primary-button" @click="openCreate">
          新增用户
        </button>
      </section>

      <UserTable
        v-else
        :list="store.list"
        :total="store.total"
        :page-num="store.pageNum"
        :page-size="store.pageSize"
        :loading="store.loading"
        :can-update="canUpdate"
        :can-status="canStatus"
        :can-reset="canReset"
        :can-delete="canDelete"
        :can-sensitive="canSensitive"
        :current-user-id="currentUserId"
        @edit="openEdit"
        @reset="openReset"
        @toggle-status="onToggleStatus"
        @delete="openDelete"
        @full-info="openFullInfo"
        @page-change="setPage"
        @page-size-change="onPageSizeChange"
      />
    </template>

    <UserFormDrawer
      :open="drawerOpen"
      :mode="drawerMode"
      :user="editingUser"
      :dept-options="deptOptions"
      :dept-state="deptState"
      :role-options="roleOptions"
      :role-state="roleState"
      :error-message="drawerError"
      :field-errors="drawerFieldErrors"
      :submitting="store.submitting"
      :can-retry="drawerCanRetry"
      @submit="submitForm"
      @cancel="closeDrawer"
      @retry="retryPendingWrite"
      @retry-roles="reloadRoles"
    />

    <UserConfirmDialog
      :open="confirmTarget !== null"
      :title="confirmTitle()"
      :body="confirmBody()"
      :confirm-label="confirmTarget?.type === 'delete' ? '删除用户' : '停用用户'"
      :danger="confirmTarget?.type === 'delete'"
      :loading="store.submitting"
      :error-message="confirmError"
      :can-retry="confirmCanRetry"
      @confirm="confirmDialogAction"
      @cancel="closeConfirm"
      @retry="retryPendingWrite"
    />

    <UserResetPasswordDialog
      :open="resetTarget !== null"
      :real-name="resetTarget?.realName ?? ''"
      :error-message="resetError"
      :field-error="resetFieldError"
      :loading="store.submitting"
      :can-retry="resetCanRetry"
      @submit="submitReset"
      @cancel="closeReset"
      @retry="retryPendingWrite"
    />

    <UserFullInfoDialog
      :open="fullInfoOpen"
      :loading="fullInfoLoading"
      :data="fullInfoData"
      :error-message="fullInfoError"
      @close="closeFullInfo"
    />
  </main>
</template>

<style scoped lang="scss" src="./styles/UserManagementPage.scss"></style>
