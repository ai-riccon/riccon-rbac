<script setup lang="ts">
import { computed, getCurrentInstance, reactive, watch } from 'vue';

import type { ParamFilters } from '@/stores/config-param';
import ParamConfirmDialog from '@/views/config/param/ParamConfirmDialog.vue';
import ParamDiscardDialog from '@/views/config/param/ParamDiscardDialog.vue';
import ParamFormDrawer from '@/views/config/param/ParamFormDrawer.vue';
import ParamTable from '@/views/config/param/ParamTable.vue';
import {
  PARAM_READONLY_BANNER,
  PARAM_SORT_DESCRIPTION,
  enableStatusLabel,
} from '@/views/config/param/configParamFormat';
import { useParamManagement } from '@/views/config/param/useParamManagement';

defineOptions({ name: 'ParamManagementPage' });

const emit = defineEmits<{
  back: [];
  logout: [];
}>();

const instance = getCurrentInstance();
const {
  store,
  statusMessage,
  pageError,
  pageShowRefresh,
  showPageRetry,
  drawer,
  drawerKey,
  confirmState,
  discardAction,
  drawerError,
  drawerFieldErrors,
  drawerShowRefresh,
  drawerCanRetry,
  drawerReturnFocus,
  confirmReturnFocus,
  discardReturnFocus,
  filterErrors,
  canCreate,
  canUpdate,
  canStatus,
  canDelete,
  isReadOnlyMode,
  showCreateEntry,
  isForbidden,
  isLoadFailed,
  loadingError,
  modalOpen,
  handleBackFallback,
  logoutFallback,
  openCreate,
  openEdit,
  requestCloseDrawer,
  confirmDiscard,
  cancelDiscard,
  handleSubmit,
  retryDrawerWrite,
  refreshDrawerData,
  queryParams,
  clearFilters,
  removeFilter,
  changePage,
  changePageSize,
  openDisable,
  openDelete,
  cancelConfirm,
  confirmDialogAction,
  enableParam,
  retryPageWrite,
  retryLoad,
  refreshPage,
} = useParamManagement();

const draft = reactive<ParamFilters>({ ...store.filters });
watch(
  () => store.filters,
  (next) => {
    draft.paramName = next.paramName;
    draft.paramCode = next.paramCode;
    draft.enableStatus = next.enableStatus;
  },
  { deep: true },
);
const hasFilters = computed(() => (
  store.filters.paramName.length > 0
  || store.filters.paramCode.length > 0
  || store.filters.enableStatus !== 'ALL'
));

function submitFilters(): void {
  void queryParams({ ...draft });
}

function handleBack(): void {
  emit('back');
  if (!instance?.vnode.props?.onBack) {
    handleBackFallback();
  }
}

function handleLogout(): void {
  emit('logout');
  if (!instance?.vnode.props?.onLogout) {
    logoutFallback();
  }
}
</script>

<template>
  <main class="param-page">
    <div class="param-page-content" :inert="modalOpen ? true : undefined" :aria-hidden="modalOpen ? 'true' : undefined">
      <header class="page-header">
        <div>
          <h1 class="page-title">参数管理</h1>
          <p class="page-description">
            按参数编码维护配置值；停用后按编码读取将返回参数已停用且不返回值。名称、编码筛选为精确匹配。
          </p>
        </div>
        <button
          v-if="showCreateEntry"
          type="button"
          class="primary-button"
          :disabled="store.loading || store.submitting"
          :aria-busy="store.submitting ? 'true' : undefined"
          @click="openCreate"
        >
          新增参数
        </button>
      </header>

      <p v-if="isReadOnlyMode && !isForbidden" class="readonly-banner">{{ PARAM_READONLY_BANNER }}</p>
      <p v-if="statusMessage" class="status-message" role="status" aria-live="polite">{{ statusMessage }}</p>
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
          v-if="showPageRetry"
          type="button"
          class="secondary-button"
          :disabled="store.submitting"
          @click="retryPageWrite"
        >
          重试
        </button>
      </div>

      <section v-if="store.initializing" class="state-card" role="status" aria-label="正在校验会话并加载权限…">
        <p class="state-text">正在校验会话并加载权限…</p>
      </section>
      <section v-else-if="isForbidden" class="state-card" role="alert">
        <h2 class="state-title">无权限访问</h2>
        <p class="state-text">{{ loadingError }}</p>
        <div class="state-actions">
          <button type="button" class="secondary-button" @click="handleBack">返回上一个可用页面</button>
          <button type="button" class="secondary-button" @click="handleLogout">退出登录</button>
        </div>
      </section>
      <section v-else-if="isLoadFailed" class="state-card" role="alert">
        <p class="state-text">{{ loadingError }}</p>
        <div class="state-actions">
          <button type="button" class="secondary-button" @click="retryLoad">重试</button>
          <button type="button" class="secondary-button" @click="handleBack">返回上一个可用页面</button>
        </div>
      </section>
      <template v-else>
        <form class="param-filter-form" aria-label="参数筛选条件" @submit.prevent="submitFilters">
          <div class="filter-field">
            <label for="paramNameFilter">参数名称</label>
            <input
              id="paramNameFilter"
              v-model="draft.paramName"
              type="text"
              maxlength="128"
              placeholder="精确匹配"
              :disabled="store.loading"
              :aria-invalid="filterErrors.paramName ? 'true' : undefined"
            />
            <p v-if="filterErrors.paramName" class="field-error">{{ filterErrors.paramName }}</p>
          </div>
          <div class="filter-field">
            <label for="paramCodeFilter">参数编码</label>
            <input
              id="paramCodeFilter"
              v-model="draft.paramCode"
              type="text"
              maxlength="100"
              placeholder="精确匹配"
              :disabled="store.loading"
              :aria-invalid="filterErrors.paramCode ? 'true' : undefined"
            />
            <p v-if="filterErrors.paramCode" class="field-error">{{ filterErrors.paramCode }}</p>
          </div>
          <div class="filter-field">
            <label for="paramEnableStatusFilter">状态</label>
            <select id="paramEnableStatusFilter" v-model="draft.enableStatus" :disabled="store.loading">
              <option value="ALL">全部</option>
              <option value="ENABLED">启用</option>
              <option value="DISABLED">停用</option>
            </select>
          </div>
          <div class="filter-actions">
            <button type="button" class="primary-button" :disabled="store.loading" @click="submitFilters">
              查询
            </button>
            <button type="button" class="secondary-button" :disabled="store.loading" @click="clearFilters">
              清除全部筛选
            </button>
          </div>
        </form>

        <div class="param-toolbar">
          <span class="sort-description">{{ PARAM_SORT_DESCRIPTION }}</span>
          <span>共 {{ store.total }} 条</span>
        </div>
        <div v-if="hasFilters" class="filter-chips" aria-label="已选参数筛选条件">
          <span v-if="store.filters.paramName" class="filter-chip">
            参数名称：{{ store.filters.paramName }}
            <button type="button" aria-label="移除参数名称筛选" @click="removeFilter('paramName')">×</button>
          </span>
          <span v-if="store.filters.paramCode" class="filter-chip">
            参数编码：{{ store.filters.paramCode }}
            <button type="button" aria-label="移除参数编码筛选" @click="removeFilter('paramCode')">×</button>
          </span>
          <span v-if="store.filters.enableStatus !== 'ALL'" class="filter-chip">
            状态：{{ enableStatusLabel(store.filters.enableStatus) }}
            <button type="button" aria-label="移除状态筛选" @click="removeFilter('enableStatus')">×</button>
          </span>
        </div>

        <ParamTable
          :params="store.list" :total="store.total" :page-num="store.pageNum" :page-size="store.pageSize"
          :loading="store.loading" :error-message="store.errorCode === null ? '' : loadingError"
          :filters="store.filters" :can-update="canUpdate" :can-status="canStatus" :can-delete="canDelete"
          :submitting="store.submitting" @retry="retryLoad" @clear-filters="clearFilters"
          @page-change="changePage" @page-size-change="changePageSize" @edit="openEdit"
          @enable="enableParam" @disable="openDisable" @delete="openDelete"
        />
      </template>
    </div>

    <ParamFormDrawer
      v-if="drawer" :key="drawerKey" :mode="drawer.mode" :target="drawer.target"
      :submitting="store.submitting" :submit-error="drawerError" :field-errors="drawerFieldErrors"
      :show-refresh="drawerShowRefresh" :can-retry="drawerCanRetry" :return-focus-to="drawerReturnFocus"
      @submit="handleSubmit" @request-close="requestCloseDrawer" @retry="retryDrawerWrite" @refresh="refreshDrawerData"
    />
    <ParamConfirmDialog
      v-if="confirmState" :kind="confirmState.kind" :target-name="confirmState.targetName"
      :submitting="store.submitting" :return-focus-to="confirmReturnFocus"
      @confirm="confirmDialogAction" @cancel="cancelConfirm"
    />
    <ParamDiscardDialog
      v-if="discardAction" :return-focus-to="discardReturnFocus" @discard="confirmDiscard" @cancel="cancelDiscard"
    />
  </main>
</template>

<style scoped lang="scss" src="./styles/ParamManagementPage.scss"></style>
