<script setup lang="ts">
import { getCurrentInstance } from 'vue';

import DictConfirmDialog from '@/views/config/dict/DictConfirmDialog.vue';
import DictDiscardDialog from '@/views/config/dict/DictDiscardDialog.vue';
import DictItemFormDrawer from '@/views/config/dict/DictItemFormDrawer.vue';
import DictItemPanel from '@/views/config/dict/DictItemPanel.vue';
import DictTypeFormDrawer from '@/views/config/dict/DictTypeFormDrawer.vue';
import DictTypePanel from '@/views/config/dict/DictTypePanel.vue';
import { DICT_READONLY_BANNER } from '@/views/config/dict/configDictFormat';
import { useDictManagement } from '@/views/config/dict/useDictManagement';

defineOptions({ name: 'DictManagementPage' });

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
  typeDrawer,
  itemDrawer,
  typeDrawerKey,
  itemDrawerKey,
  confirmState,
  discardAction,
  drawerError,
  drawerFieldErrors,
  drawerShowRefresh,
  drawerCanRetry,
  drawerReturnFocus,
  confirmReturnFocus,
  discardReturnFocus,
  itemFilterErrors,
  canCreate,
  canUpdate,
  canDelete,
  isReadOnlyMode,
  showCreateTypeEntry,
  isTypeForbidden,
  isTypeLoadFailed,
  loadingError,
  selectedType,
  selectedTypeId,
  deleteTypeDisabledReason,
  itemLoadError,
  modalOpen,
  handleBackFallback,
  logoutFallback,
  openCreateType,
  openEditType,
  requestCloseTypeDrawer,
  requestCloseItemDrawer,
  openCreateItem,
  openEditItem,
  confirmDiscard,
  cancelDiscard,
  handleTypeSubmit,
  handleItemSubmit,
  retryDrawerWrite,
  refreshDrawerData,
  selectType,
  queryTypes,
  clearTypeFilters,
  removeTypeFilter,
  changeTypePage,
  changeTypePageSize,
  queryItems,
  clearItemFilters,
  removeItemFilter,
  changeItemPage,
  changeItemPageSize,
  enableType,
  openDisableType,
  openDeleteType,
  openDisableItem,
  openDeleteItem,
  cancelConfirm,
  confirmDialogAction,
  enableItem,
  retryPageWrite,
  retryTypeLoad,
  retryItems,
  refreshPage,
} = useDictManagement();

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
  <main class="dict-page">
    <div
      class="dict-page-content"
      :inert="modalOpen ? true : undefined"
      :aria-hidden="modalOpen ? 'true' : undefined"
    >
      <header class="page-header">
        <div>
          <h1 class="page-title">字典管理</h1>
          <p class="page-description">
            按类型维护字典项；业务按类型编码读取时仅返回启用类型下的启用项。名称、编码筛选为精确匹配。
          </p>
        </div>
        <button
          v-if="showCreateTypeEntry"
          type="button"
          class="primary-button"
          :disabled="store.typeLoading || store.submitting"
          :aria-busy="store.submitting ? 'true' : undefined"
          @click="openCreateType"
        >
          {{ store.submitting ? '处理中…' : '新增字典类型' }}
        </button>
      </header>

      <p v-if="isReadOnlyMode && !isTypeForbidden" class="readonly-banner">{{ DICT_READONLY_BANNER }}</p>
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

      <section
        v-if="store.typeInitializing"
        class="state-card"
        role="status"
        aria-label="正在校验会话并加载权限…"
      >
        <p class="state-text">正在校验会话并加载权限…</p>
      </section>
      <section v-else-if="isTypeForbidden" class="state-card" role="alert">
        <h2 class="state-title">无权限访问</h2>
        <p class="state-text">{{ loadingError }}</p>
        <div class="state-actions">
          <button type="button" class="secondary-button" @click="handleBack">返回上一个可用页面</button>
          <button type="button" class="secondary-button" @click="handleLogout">退出登录</button>
        </div>
      </section>
      <section v-else-if="isTypeLoadFailed" class="state-card" role="alert">
        <p class="state-text">{{ loadingError }}</p>
        <div class="state-actions">
          <button type="button" class="secondary-button" @click="retryTypeLoad">重试</button>
          <button type="button" class="secondary-button" @click="handleBack">返回上一个可用页面</button>
        </div>
      </section>
      <div v-else class="dict-layout">
        <DictTypePanel
          :types="store.typeList"
          :total="store.typeTotal"
          :page-num="store.typePageNum"
          :page-size="store.typePageSize"
          :loading="store.typeLoading"
          :filters="store.typeFilters"
          :selected-type-id="selectedTypeId"
          :can-create="canCreate"
          :submitting="store.submitting"
          @query="queryTypes"
          @clear="clearTypeFilters"
          @remove-filter="removeTypeFilter"
          @select="selectType"
          @page-change="changeTypePage"
          @page-size-change="changeTypePageSize"
          @create="openCreateType"
        />
        <DictItemPanel
          :selected-type="selectedType"
          :items="store.itemList"
          :total="store.itemTotal"
          :page-num="store.itemPageNum"
          :page-size="store.itemPageSize"
          :loading="store.itemLoading || (store.typeLoading && !selectedType)"
          :error-message="itemLoadError"
          :filters="store.itemFilters"
          :filter-errors="itemFilterErrors"
          :can-create="canCreate"
          :can-update="canUpdate"
          :can-delete="canDelete"
          :submitting="store.submitting"
          :delete-type-disabled-reason="deleteTypeDisabledReason"
          @query-items="queryItems"
          @clear-item-filters="clearItemFilters"
          @remove-item-filter="removeItemFilter"
          @page-change="changeItemPage"
          @page-size-change="changeItemPageSize"
          @create-item="openCreateItem"
          @edit-type="selectedType && openEditType(selectedType)"
          @enable-type="selectedType && enableType(selectedType)"
          @disable-type="selectedType && openDisableType(selectedType)"
          @delete-type="selectedType && openDeleteType(selectedType)"
          @edit-item="openEditItem"
          @enable-item="enableItem"
          @disable-item="openDisableItem"
          @delete-item="openDeleteItem"
          @retry="retryItems"
        />
      </div>
    </div>

    <DictTypeFormDrawer
      v-if="typeDrawer"
      :key="typeDrawerKey"
      :mode="typeDrawer.mode"
      :target="typeDrawer.target"
      :submitting="store.submitting"
      :submit-error="drawerError"
      :field-errors="drawerFieldErrors"
      :show-refresh="drawerShowRefresh"
      :can-retry="drawerCanRetry"
      :return-focus-to="drawerReturnFocus"
      @submit="handleTypeSubmit"
      @request-close="requestCloseTypeDrawer"
      @retry="retryDrawerWrite"
      @refresh="refreshDrawerData"
    />

    <DictItemFormDrawer
      v-if="itemDrawer && selectedType"
      :key="itemDrawerKey"
      :mode="itemDrawer.mode"
      :dict-type="selectedType"
      :target="itemDrawer.target"
      :submitting="store.submitting"
      :submit-error="drawerError"
      :field-errors="drawerFieldErrors"
      :show-refresh="drawerShowRefresh"
      :can-retry="drawerCanRetry"
      :return-focus-to="drawerReturnFocus"
      @submit="handleItemSubmit"
      @request-close="requestCloseItemDrawer"
      @retry="retryDrawerWrite"
      @refresh="refreshDrawerData"
    />

    <DictConfirmDialog
      v-if="confirmState"
      :kind="confirmState.kind"
      :target-name="confirmState.targetName"
      :submitting="store.submitting"
      :return-focus-to="confirmReturnFocus"
      @confirm="confirmDialogAction"
      @cancel="cancelConfirm"
    />

    <DictDiscardDialog
      v-if="discardAction"
      :return-focus-to="discardReturnFocus"
      @discard="confirmDiscard"
      @cancel="cancelDiscard"
    />
  </main>
</template>

<style scoped lang="scss" src="./styles/DictManagementPage.scss"></style>
