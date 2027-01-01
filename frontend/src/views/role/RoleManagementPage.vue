<script setup lang="ts">
import { computed, ref } from 'vue';

import RoleFilterBar from '@/views/role/components/RoleFilterBar.vue';
import RoleConfigDrawer from '@/views/role/RoleConfigDrawer.vue';
import RoleConfirmDialog from '@/views/role/RoleConfirmDialog.vue';
import RoleCreateDrawer from '@/views/role/RoleCreateDrawer.vue';
import RoleTable from '@/views/role/RoleTable.vue';
import { ROLE_READONLY_BANNER, totalPages } from '@/views/role/roleFormat';
import { useRoleManagement } from '@/views/role/useRoleManagement';

defineOptions({ name: 'RoleManagementPage' });

const props = withDefaults(
  defineProps<{
    readOnly?: boolean;
    permissions?: string[];
  }>(),
  { readOnly: false, permissions: undefined },
);

const emit = defineEmits<{
  logout: [];
  back: [];
}>();

const {
  store,
  statusMessage,
  pageError,
  pageShowRefresh,
  showPageRetry,
  createOpen,
  configRoleId,
  configKey,
  confirmTarget,
  canConfig,
  canStatus,
  canDelete,
  isReadOnlyMode,
  showCreateEntry,
  isForbidden,
  loadingError,
  isLoadFailed,
  isEmpty,
  hasFilters,
  queryRoles,
  clearAllFilters,
  retryLoad,
  refreshPage,
  goToPage,
  openCreate,
  closeCreate,
  handleCreated,
  openConfig,
  closeConfig,
  handleConfigStatus,
  openDisableDialog,
  openDeleteDialog,
  closeConfirmDialog,
  confirmDialogAction,
  handleEnable,
  retryPageWrite,
  handleUnauthorized,
} = useRoleManagement(props);

const returnFocusTo = ref<HTMLElement | null>(null);
const pageCount = computed(() => totalPages(store.total, store.pageSize));
const isInitialLoading = computed(
  () => store.initializing || (store.loading && store.list.length === 0),
);
const modalOpen = computed(
  () => createOpen.value || configRoleId.value !== null || confirmTarget.value !== null,
);

function captureFocus(): void {
  returnFocusTo.value = document.activeElement instanceof HTMLElement ? document.activeElement : null;
}

function handleOpenCreate(): void {
  captureFocus();
  openCreate();
}

function handleOpenConfig(role: Parameters<typeof openConfig>[0]): void {
  captureFocus();
  openConfig(role);
}

function handleOpenDisable(role: Parameters<typeof openDisableDialog>[0]): void {
  captureFocus();
  openDisableDialog(role);
}

function handleOpenDelete(role: Parameters<typeof openDeleteDialog>[0]): void {
  captureFocus();
  openDeleteDialog(role);
}

async function removeFilter(field: 'roleName' | 'roleCode' | 'enableStatus'): Promise<void> {
  if (field === 'enableStatus') {
    store.setFilters({ enableStatus: 'ALL' });
  } else {
    store.setFilters({ [field]: '' });
  }
  store.setPageNum(1);
  await store.loadRoles();
}

async function onPageSizeChange(event: Event): Promise<void> {
  const value = Number((event.target as HTMLSelectElement | null)?.value ?? '20');
  store.setPageSize(value);
  await store.loadRoles();
}
</script>

<template>
  <main class="role-page">
    <div
      class="role-page-content"
      :inert="modalOpen ? true : undefined"
      :aria-hidden="modalOpen ? 'true' : undefined"
    >
      <header class="page-header">
        <div>
          <h1 class="page-title">角色管理</h1>
          <p class="page-description">
            角色是权限项与数据范围的集合；变更对关联用户后续访问立即生效，无需重新登录。
          </p>
        </div>
        <button
          v-if="showCreateEntry"
          type="button"
          class="primary-button"
          :disabled="store.loading || store.submitting"
          :aria-busy="store.submitting ? 'true' : undefined"
          @click="handleOpenCreate"
        >
          {{ store.submitting ? '处理中…' : '新增角色' }}
        </button>
      </header>

      <p v-if="isReadOnlyMode && !isForbidden" class="readonly-banner">{{ ROLE_READONLY_BANNER }}</p>
      <p v-if="statusMessage" class="status-message" role="status" aria-live="polite">{{ statusMessage }}</p>
      <div v-if="pageError" class="page-error" role="alert">
        <span>{{ pageError }}</span>
        <button
          v-if="pageShowRefresh"
          type="button"
          class="secondary-button"
          :disabled="store.submitting"
          :aria-busy="store.submitting ? 'true' : undefined"
          @click="refreshPage"
        >
          {{ store.submitting ? '处理中…' : '刷新数据' }}
        </button>
        <button
          v-if="showPageRetry"
          type="button"
          class="secondary-button"
          :disabled="store.submitting"
          :aria-busy="store.submitting ? 'true' : undefined"
          @click="retryPageWrite"
        >
          {{ store.submitting ? '处理中…' : '重试' }}
        </button>
      </div>

      <section v-if="isForbidden" class="state-card" role="alert">
        <h2 class="state-title">无权限访问</h2>
        <p class="state-text">{{ loadingError }}</p>
        <div class="state-actions">
          <button type="button" class="secondary-button" @click="emit('back')">返回上一个可用页面</button>
          <button type="button" class="secondary-button" @click="emit('logout')">退出登录</button>
        </div>
      </section>
      <template v-else>
        <section v-if="isLoadFailed" class="state-card" role="alert">
          <p class="state-text">{{ loadingError }}</p>
          <div class="state-actions">
            <button type="button" class="secondary-button" @click="retryLoad">重试</button>
            <button type="button" class="secondary-button" @click="emit('back')">返回上一个可用页面</button>
          </div>
        </section>
        <template v-else>
          <RoleFilterBar
            @query="queryRoles"
            @clear="clearAllFilters"
            @remove-filter="removeFilter"
          />
          <section
            v-if="isInitialLoading"
            class="state-card skeleton-card"
            role="status"
            aria-busy="true"
            :aria-label="store.initializing ? '正在校验会话并加载权限…' : '正在加载角色列表…'"
          >
            <p class="sr-only">
              {{ store.initializing ? '正在校验会话并加载权限…' : '正在加载角色列表…' }}
            </p>
            <div v-for="row in 6" :key="row" class="skeleton-row" aria-hidden="true">
              <span class="skeleton-line"></span>
              <span class="skeleton-line"></span>
              <span class="skeleton-line"></span>
            </div>
          </section>
          <section v-else-if="isEmpty" class="state-card" role="status">
            <template v-if="hasFilters">
              <p class="state-title">没有符合筛选条件的角色</p>
              <button type="button" class="secondary-button" @click="clearAllFilters">清除全部筛选</button>
            </template>
            <template v-else>
              <p class="state-title">暂无角色</p>
              <p class="state-hint">创建角色以分配权限项与数据范围。</p>
            </template>
          </section>
          <template v-else>
            <RoleTable
              :roles="store.list"
              :read-only="isReadOnlyMode"
              :can-config="canConfig"
              :can-status="canStatus"
              :can-delete="canDelete"
              :submitting="store.submitting"
              @config="handleOpenConfig"
              @disable="handleOpenDisable"
              @enable="handleEnable"
              @delete="handleOpenDelete"
            />
            <footer class="pagination-bar" aria-label="分页">
              <button
                type="button"
                class="secondary-button"
                :disabled="store.loading || store.pageNum <= 1"
                @click="goToPage(store.pageNum - 1)"
              >
                上一页
              </button>
              <span class="page-indicator">第 {{ store.pageNum }} / {{ pageCount }} 页</span>
              <button
                type="button"
                class="secondary-button"
                :disabled="store.loading || store.pageNum >= pageCount"
                @click="goToPage(store.pageNum + 1)"
              >
                下一页
              </button>
              <label for="rolePageSize" class="page-size-label">每页条数</label>
              <select
                id="rolePageSize"
                class="filter-select"
                :value="store.pageSize"
                :disabled="store.loading"
                @change="onPageSizeChange"
              >
                <option :value="10">10</option>
                <option :value="20">20</option>
                <option :value="50">50</option>
                <option :value="100">100</option>
              </select>
            </footer>
          </template>
        </template>
      </template>
    </div>

    <RoleCreateDrawer
      v-if="createOpen"
      :return-focus-to="returnFocusTo"
      @close="closeCreate"
      @created="handleCreated"
      @unauthorized="handleUnauthorized"
    />
    <RoleConfigDrawer
      v-if="configRoleId"
      :key="configKey"
      :role-id="configRoleId"
      :permissions="props.permissions"
      :return-focus-to="returnFocusTo"
      @close="closeConfig"
      @status="handleConfigStatus"
      @unauthorized="handleUnauthorized"
    />
    <RoleConfirmDialog
      v-if="confirmTarget"
      :dialog-type="confirmTarget.type"
      :role-name="confirmTarget.role.roleName"
      :submitting="store.submitting"
      :return-focus-to="returnFocusTo"
      @confirm="confirmDialogAction"
      @cancel="closeConfirmDialog"
    />
  </main>
</template>

<style scoped lang="scss" src="./styles/RoleManagementPage.scss"></style>
