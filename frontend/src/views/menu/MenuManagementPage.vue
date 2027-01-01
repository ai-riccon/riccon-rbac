<script setup lang="ts">
import { MENU_SORT_DESCRIPTION } from '@/views/menu/menuFormat';
import { useMenuManagement } from '@/views/menu/useMenuManagement';
import MenuConfirmDialog from '@/views/menu/MenuConfirmDialog.vue';
import MenuFormDrawer from '@/views/menu/MenuFormDrawer.vue';
import MenuTreeTable from '@/views/menu/MenuTreeTable.vue';

defineOptions({ name: 'MenuManagementPage' });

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
  pageShowRefresh,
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
  hasFilters,
  selectedConditions,
  loadingError,
  isForbidden,
  isLoadFailed,
  isEmpty,
  showDeleteRetry,
  showStatusRetry,
  drawerParentOptions,
  handleSearchInput,
  handleTypeFilterChange,
  handleStatusFilterChange,
  clearFilters,
  retryLoad,
  refreshPage,
  openCreate,
  openEdit,
  closeDrawer,
  handleDrawerSubmit,
  retryDrawerWrite,
  refreshDrawerData,
  openDisableDialog,
  openDeleteDialog,
  closeConfirmDialog,
  confirmDialogAction,
  handleEnable,
  retryDelete,
  retryStatus,
} = useMenuManagement();
</script>

<template>
  <main class="menu-page">
    <header class="page-header">
      <div>
        <h1 class="page-title">菜单管理</h1>
        <p class="page-description">维护目录、菜单与按钮权限项；停用节点后其自身及全部下级不生效。</p>
      </div>
      <button
        v-if="!props.readOnly && !isForbidden"
        type="button"
        class="primary-button"
        :disabled="store.loading || store.submitting"
        @click="openCreate()"
      >
        新增菜单节点
      </button>
    </header>

    <p v-if="props.readOnly && !isForbidden" class="readonly-banner">只读模式：仅可查看菜单树与权限标识。</p>
    <p v-if="statusMessage" class="status-message" role="status">{{ statusMessage }}</p>
    <div v-if="pageError" class="page-error" role="alert">
      <span>{{ pageError }}</span>
      <button
        v-if="pageShowRefresh"
        type="button"
        class="secondary-button"
        :disabled="store.submitting"
        @click="refreshPage"
      >
        刷新数据
      </button>
      <button
        v-if="showDeleteRetry"
        type="button"
        class="secondary-button"
        :disabled="store.submitting"
        @click="retryDelete"
      >
        重试
      </button>
      <button
        v-if="showStatusRetry"
        type="button"
        class="secondary-button"
        :disabled="store.submitting"
        @click="retryStatus"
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
        <section class="filter-bar" aria-label="菜单筛选与排序说明">
          <label for="menuSearch" class="filter-label">搜索名称或权限标识</label>
          <input
            id="menuSearch"
            type="search"
            class="search-input"
            placeholder="搜索名称或权限标识"
            :value="store.searchKeyword"
            :disabled="store.loading"
            @input="handleSearchInput"
          />
          <label for="menuTypeFilter" class="filter-label">类型</label>
          <select
            id="menuTypeFilter"
            class="filter-select"
            :value="store.typeFilter"
            :disabled="store.loading"
            @change="handleTypeFilterChange"
          >
            <option value="ALL">全部</option>
            <option value="DIRECTORY">目录</option>
            <option value="MENU">菜单</option>
            <option value="BUTTON">按钮</option>
          </select>
          <label for="menuStatusFilter" class="filter-label">状态</label>
          <select
            id="menuStatusFilter"
            class="filter-select"
            :value="store.statusFilter"
            :disabled="store.loading"
            @change="handleStatusFilterChange"
          >
            <option value="ALL">全部</option>
            <option value="ENABLED">启用</option>
            <option value="DISABLED">停用</option>
          </select>
          <button
            v-if="hasFilters"
            type="button"
            class="secondary-button"
            :disabled="store.loading"
            @click="clearFilters"
          >
            清除筛选
          </button>
          <span v-if="selectedConditions.length > 0" class="selected-conditions">
            已选条件：{{ selectedConditions.join('；') }}
          </span>
          <span class="sort-description">{{ MENU_SORT_DESCRIPTION }}</span>
          <span class="menu-count">
            共 {{ store.totalCount }} 个节点；列表较长，可使用搜索定位（保留上级路径）。
          </span>
        </section>

        <section v-if="store.loading" class="state-card" role="status" aria-label="正在加载菜单树…">
          <p class="state-text">正在加载菜单树…</p>
          <div class="skeleton-table" aria-hidden="true">
            <div v-for="row in 8" :key="row" class="skeleton-row"></div>
          </div>
        </section>

        <section v-else-if="isEmpty" class="state-card">
          <template v-if="hasFilters">
            <h2 class="state-title">没有符合筛选条件的节点</h2>
            <button type="button" class="secondary-button" @click="clearFilters">清除筛选</button>
          </template>
          <template v-else>
            <h2 class="state-title">暂无菜单节点</h2>
            <p class="state-text">创建目录、菜单与按钮权限项，作为授权与导航的基础。</p>
            <button v-if="!props.readOnly" type="button" class="primary-button" @click="openCreate()">
              新增菜单节点
            </button>
          </template>
        </section>

        <MenuTreeTable
          v-else
          :rows="rows"
          :read-only="props.readOnly"
          :loading="store.loading"
          :submitting="store.submitting"
          @toggle="store.toggleExpanded"
          @add-child="openCreate($event.menuId)"
          @edit="openEdit"
          @disable="openDisableDialog"
          @enable="handleEnable"
          @delete="openDeleteDialog"
        />
      </template>
    </template>

    <MenuFormDrawer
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

    <MenuConfirmDialog
      v-if="confirmTarget"
      :dialog-type="confirmTarget.type"
      :menu-name="confirmTarget.node.menuName"
      :menu-type="confirmTarget.node.menuType"
      :submitting="store.submitting"
      :return-focus-to="confirmReturnFocus"
      @confirm="confirmDialogAction"
      @cancel="closeConfirmDialog"
    />
  </main>
</template>

<style scoped lang="scss" src="./MenuManagementPage.scss"></style>
