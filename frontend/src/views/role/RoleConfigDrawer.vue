<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue';
import type { DataScopeType } from '@/api/role';
import RoleConfigBasicTab from '@/views/role/components/RoleConfigBasicTab.vue';
import RoleConfigDataScopeTab from '@/views/role/components/RoleConfigDataScopeTab.vue';
import RoleConfigFeedback from '@/views/role/components/RoleConfigFeedback.vue';
import RoleConfigPermissionTab from '@/views/role/components/RoleConfigPermissionTab.vue';
import RoleDiscardDialog from '@/views/role/RoleDiscardDialog.vue';
import { trapTabKey, type RoleBasicFormValues } from '@/views/role/roleFormat';
import { useRoleConfigDrawer, type RoleConfigTab } from '@/views/role/useRoleConfigDrawer';

defineOptions({ name: 'RoleConfigDrawer' });

const props = withDefaults(
  defineProps<{
    roleId: string;
    permissions?: string[];
    returnFocusTo?: HTMLElement | null;
  }>(),
  { permissions: undefined, returnFocusTo: null },
);
const emit = defineEmits<{
  close: [];
  status: [message: string];
  unauthorized: [];
}>();

const drawer = useRoleConfigDrawer(
  { roleId: props.roleId, permissions: props.permissions },
  { onUnauthorized: () => emit('unauthorized'), onStatus: (message) => emit('status', message) },
);
const {
  trees, activeTab, loading, loadError, detail, roleReady, canUpdate, canAssign, canDataScope,
  menuAvailable, deptAvailable, basicForm, basicErrors, basicError, basicShowRefresh, basicShowRetry,
  permissionSelected, permissionError, permissionShowRefresh, permissionShowRetry, dataScope,
  dataScopeError, dataScopeFieldError, dataScopeFieldErrorField, dataScopeShowRefresh,
  dataScopeShowRetry, discardVisible, submitting, load, switchTab, requestClose, continueEditing,
  discardChanges, saveBasic, savePermissions, saveDataScope, refreshData, retryTab, retryMenu,
  retryDept, handleBlurBasic,
} = drawer;

const dialogRef = ref<HTMLElement | null>(null);
const titleRef = ref<HTMLElement | null>(null);
const tablistRef = ref<HTMLElement | null>(null);
const feedbackRef = ref<InstanceType<typeof RoleConfigFeedback> | null>(null);
let previouslyFocused: HTMLElement | null = null;
const tabs: Array<{ key: RoleConfigTab; label: string; id: string; panelId: string }> = [
  { key: 'basic', label: '基本信息', id: 'role-tab-basic', panelId: 'role-tabpanel-basic' },
  { key: 'permission', label: '权限项', id: 'role-tab-permission', panelId: 'role-tabpanel-permission' },
  { key: 'dataScope', label: '数据范围', id: 'role-tab-dataScope', panelId: 'role-tabpanel-dataScope' },
];
const roleTitle = computed(() => (detail.value ? `配置角色「${detail.value.roleName}」` : '配置角色'));
const permissionItemsText = computed(() => {
  const items = detail.value?.permissionItems ?? [];
  if (items.length === 0) {
    return '暂未分配权限项';
  }
  return items.map((item) => `${item.menuName}（${item.menuType === 'MENU' ? '菜单' : '按钮'}）`).join('、');
});
const partialDataFailed = computed(() => trees.menuError.value || trees.deptError.value);
const summaryMessages = computed(() => {
  const messages: string[] = [];
  if (activeTab.value === 'basic') {
    messages.push(...Object.values(basicErrors.value), basicError.value);
  } else if (activeTab.value === 'permission') {
    messages.push(permissionError.value);
  } else {
    messages.push(dataScopeFieldError.value, dataScopeError.value);
  }
  return Array.from(new Set(messages.filter((message) => Boolean(message))));
});

function updateBasic(value: RoleBasicFormValues): void {
  Object.assign(basicForm, value);
}
function updatePermissionSelected(value: string[]): void {
  permissionSelected.value = value;
}
function updateDataScope(value: { dataScopeType: DataScopeType; customDeptIds: string[] }): void {
  dataScope.dataScopeType = value.dataScopeType;
  dataScope.customDeptIds = value.customDeptIds;
}
function handleClose(): void {
  if (requestClose()) {
    emit('close');
  }
}
function handleDiscard(): void {
  if (discardChanges()) {
    emit('close');
  }
}
async function focusErrors(): Promise<void> {
  await nextTick();
  if (summaryMessages.value.length > 0) {
    feedbackRef.value?.focusSummary();
  }
}
async function handleSaveBasic(): Promise<void> {
  if (!(await saveBasic())) {
    await focusErrors();
  }
}
async function handleSavePermissions(): Promise<void> {
  if (!(await savePermissions())) {
    await focusErrors();
  }
}
async function handleSaveDataScope(): Promise<void> {
  if (!(await saveDataScope())) {
    await focusErrors();
  }
}
async function handleRetry(tab: RoleConfigTab): Promise<void> {
  await retryTab(tab);
  await focusErrors();
}
function focusTab(index: number): void {
  if (submitting.value) {
    return;
  }
  const buttons = tablistRef.value?.querySelectorAll<HTMLButtonElement>('[role="tab"]');
  const target = buttons?.[index];
  if (target) {
    target.focus();
    switchTab(tabs[index].key);
  }
}
function handleTabKeydown(event: KeyboardEvent, index: number): void {
  let nextIndex = -1;
  if (event.key === 'ArrowRight') {
    nextIndex = (index + 1) % tabs.length;
  } else if (event.key === 'ArrowLeft') {
    nextIndex = (index - 1 + tabs.length) % tabs.length;
  } else if (event.key === 'Home') {
    nextIndex = 0;
  } else if (event.key === 'End') {
    nextIndex = tabs.length - 1;
  }
  if (nextIndex >= 0) {
    event.preventDefault();
    focusTab(nextIndex);
  }
}
function handleKeydown(event: KeyboardEvent): void {
  if (discardVisible.value) {
    return;
  }
  trapTabKey(event, dialogRef.value);
  if (event.key === 'Escape' && !submitting.value) {
    event.preventDefault();
    handleClose();
  }
}

onMounted(() => {
  previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  void load();
  void nextTick(() => titleRef.value?.focus());
});
onUnmounted(() => {
  const target = props.returnFocusTo ?? previouslyFocused;
  target?.focus();
});
</script>

<template>
  <div class="drawer-overlay">
    <section
      ref="dialogRef"
      class="role-drawer role-config-drawer"
      role="dialog"
      aria-modal="true"
      aria-labelledby="role-config-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <div
        class="drawer-content"
        :inert="discardVisible ? true : undefined"
        :aria-hidden="discardVisible ? 'true' : undefined"
      >
        <header class="drawer-header">
          <h2 id="role-config-title" ref="titleRef" class="drawer-title" tabindex="-1">{{ roleTitle }}</h2>
          <button type="button" class="close-button" aria-label="关闭" :disabled="submitting" @click="handleClose">
            ×
          </button>
        </header>
        <p v-if="loading" class="state-text" role="status">正在加载角色配置…</p>
        <div v-else-if="!roleReady" class="state-card" role="alert">
          <p class="state-text">{{ loadError }}</p>
          <button type="button" class="secondary-button" :disabled="submitting" @click="load">
            {{ submitting ? '加载中…' : '重试' }}
          </button>
        </div>
        <template v-else>
          <div class="role-tabs" role="tablist" ref="tablistRef" aria-label="角色配置标签">
            <button
              v-for="(tab, index) in tabs" :id="tab.id" :key="tab.key" type="button" role="tab"
              class="tab-button" :aria-selected="activeTab === tab.key" :aria-controls="tab.panelId"
              :disabled="submitting"
              :tabindex="activeTab === tab.key ? 0 : -1" @click="switchTab(tab.key)"
              @keydown="handleTabKeydown($event, index)"
            >
              {{ tab.label }}
            </button>
          </div>
          <RoleConfigFeedback ref="feedbackRef" :messages="summaryMessages" :partial-failed="partialDataFailed" />
          <RoleConfigBasicTab
            v-if="activeTab === 'basic'" :form="basicForm" :errors="basicErrors" :can-update="canUpdate"
            :error="basicError" :show-refresh="basicShowRefresh" :show-retry="basicShowRetry"
            :submitting="submitting" @update:form="updateBasic" @blur="handleBlurBasic"
            @save="handleSaveBasic" @cancel="handleClose" @refresh="refreshData" @retry="handleRetry('basic')"
          />
          <RoleConfigPermissionTab
            v-if="activeTab === 'permission'" :model-value="permissionSelected"
            :tree="trees.menuTree.value" :menu-loading="trees.menuLoading.value"
            :menu-error="trees.menuError.value" :menu-available="menuAvailable" :error="permissionError"
            :show-refresh="permissionShowRefresh" :show-retry="permissionShowRetry"
            :can-assign="canAssign" :submitting="submitting" :assigned-text="permissionItemsText"
            @update:model-value="updatePermissionSelected" @save="handleSavePermissions"
            @cancel="handleClose" @refresh="refreshData" @retry="handleRetry('permission')"
            @retry-menu="retryMenu"
          />
          <RoleConfigDataScopeTab
            v-if="activeTab === 'dataScope'" :model-value="dataScope" :dept-tree="trees.deptTree.value"
            :dept-loading="trees.deptLoading.value" :dept-error="trees.deptError.value"
            :dept-available="deptAvailable" :error="dataScopeError" :field-error="dataScopeFieldError"
            :field-error-field="dataScopeFieldErrorField" :show-refresh="dataScopeShowRefresh"
            :show-retry="dataScopeShowRetry" :can-data-scope="canDataScope" :submitting="submitting"
            @update:model-value="updateDataScope" @save="handleSaveDataScope" @cancel="handleClose"
            @refresh="refreshData" @retry="handleRetry('dataScope')" @retry-dept="retryDept"
          />
        </template>
      </div>
      <RoleDiscardDialog
        v-if="discardVisible"
        @continue-editing="continueEditing"
        @discard="handleDiscard"
      />
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/RoleConfigDrawer.scss"></style>
