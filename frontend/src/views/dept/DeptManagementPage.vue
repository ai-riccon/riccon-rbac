<script setup lang="ts">
import { DEPT_SORT_DESCRIPTION } from '@/views/dept/deptFormat';
import { useDeptManagement } from '@/views/dept/useDeptManagement';
import DeptConfirmDialog from '@/views/dept/DeptConfirmDialog.vue';
import DeptFormDrawer from '@/views/dept/DeptFormDrawer.vue';
import DeptTreeTable from '@/views/dept/DeptTreeTable.vue';

defineOptions({ name: 'DeptManagementPage' });

const props = withDefaults(
  defineProps<{
    readOnly?: boolean;
  }>(),
  {
    readOnly: false,
  },
);

const emit = defineEmits<{
  logout: [];
  back: [];
}>();

const {
  store,
  statusMessage,
  pageError,
  drawerMode,
  drawerTarget,
  drawerParentId,
  drawerKey,
  drawerError,
  drawerFieldErrors,
  drawerShowRefresh,
  drawerCanRetry,
  drawerReturnFocus,
  confirmTarget,
  confirmReturnFocus,
  rows,
  hasSearch,
  loadingError,
  isForbidden,
  isLoadFailed,
  isEmpty,
  showDeleteRetry,
  drawerParentOptions,
  handleSearchInput,
  clearSearch,
  retryLoad,
  openCreate,
  openEdit,
  closeDrawer,
  handleDrawerSubmit,
  retryDrawerWrite,
  refreshDrawerData,
  openDeleteDialog,
  closeConfirmDialog,
  confirmDelete,
  retryDelete,
} = useDeptManagement();
</script>

<template>
  <main class="dept-page">
    <header class="page-header">
      <div>
        <h1 class="page-title">部门管理</h1>
        <p class="page-description">维护部门树，用于用户归属与数据范围计算；根部门受保护。</p>
      </div>
      <button
        v-if="!props.readOnly && !isForbidden"
        type="button"
        class="primary-button"
        :disabled="store.loading || store.submitting"
        @click="openCreate()"
      >
        新增部门
      </button>
    </header>

    <p v-if="props.readOnly && !isForbidden" class="readonly-banner">只读模式：仅可查看部门树。</p>
    <p v-if="statusMessage" class="status-message" role="status">{{ statusMessage }}</p>
    <div v-if="pageError" class="page-error" role="alert">
      <span>{{ pageError }}</span>
      <button
        v-if="showDeleteRetry"
        type="button"
        class="secondary-button"
        :disabled="store.submitting"
        @click="retryDelete"
      >
        重试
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

    <section
      v-else-if="store.initializing"
      class="state-card"
      role="status"
      aria-label="正在校验会话并加载权限…"
    >
      <p class="state-text">正在校验会话并加载权限…</p>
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
        <section class="filter-bar" aria-label="部门筛选与排序说明">
          <label for="deptSearch" class="filter-label">搜索部门名称</label>
          <input
            id="deptSearch"
            type="search"
            class="search-input"
            placeholder="搜索部门名称"
            :value="store.searchKeyword"
            :disabled="store.loading"
            @input="handleSearchInput"
          />
          <button
            v-if="hasSearch"
            type="button"
            class="secondary-button"
            :disabled="store.loading"
            @click="clearSearch"
          >
            清除搜索
          </button>
          <span class="sort-description">{{ DEPT_SORT_DESCRIPTION }}</span>
          <span class="dept-count">共 {{ store.totalCount }} 个部门；可搜索定位（保留上级路径）。</span>
        </section>

        <section v-if="store.loading" class="state-card" role="status" aria-label="正在加载部门树…">
          <p class="state-text">正在加载部门树…</p>
          <div class="skeleton-table" aria-hidden="true">
            <div v-for="row in 6" :key="row" class="skeleton-row"></div>
          </div>
        </section>

        <section v-else-if="isEmpty" class="state-card">
          <template v-if="hasSearch">
            <h2 class="state-title">没有符合筛选条件的部门</h2>
            <button type="button" class="secondary-button" @click="clearSearch">清除搜索</button>
          </template>
          <template v-else>
            <h2 class="state-title">暂无部门</h2>
            <p class="state-text">创建部门以建立部门层级。</p>
            <button v-if="!props.readOnly" type="button" class="primary-button" @click="openCreate()">
              新增部门
            </button>
          </template>
        </section>

        <DeptTreeTable
          v-else
          :rows="rows"
          :read-only="props.readOnly"
          :loading="store.loading"
          @toggle="store.toggleExpanded"
          @add-child="openCreate($event.deptId)"
          @edit="openEdit"
          @delete="openDeleteDialog"
        />
      </template>
    </template>

    <DeptFormDrawer
      v-if="drawerMode"
      :key="drawerKey"
      :mode="drawerMode"
      :target="drawerTarget"
      :initial-parent-id="drawerParentId"
      :parent-options="drawerParentOptions"
      :submitting="store.submitting"
      :submit-error="drawerError"
      :field-errors="drawerFieldErrors"
      :show-refresh="drawerShowRefresh"
      :can-retry="drawerCanRetry"
      :return-focus-to="drawerReturnFocus"
      @submit="handleDrawerSubmit"
      @cancel="closeDrawer"
      @retry="retryDrawerWrite"
      @refresh="refreshDrawerData"
    />

    <DeptConfirmDialog
      v-if="confirmTarget"
      :dept-name="confirmTarget.deptName"
      :submitting="store.submitting"
      :return-focus-to="confirmReturnFocus"
      @confirm="confirmDelete"
      @cancel="closeConfirmDialog"
    />
  </main>
</template>

<style scoped lang="scss" src="./DeptManagementPage.scss"></style>
