<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue';

import RoleBasicFields from '@/views/role/RoleBasicFields.vue';
import RoleDataScopeSelector from '@/views/role/RoleDataScopeSelector.vue';
import RoleDiscardDialog from '@/views/role/RoleDiscardDialog.vue';
import RolePermissionTree from '@/views/role/RolePermissionTree.vue';
import {
  ROLE_CREATE_DESCRIPTION,
  ROLE_MENU_TREE_UNAVAILABLE_CREATE,
  ROLE_PERMISSION_SECTION_HINT,
  trapTabKey,
  type RoleBasicFormValues,
} from '@/views/role/roleFormat';
import { useRoleCreateDrawer } from '@/views/role/useRoleCreateDrawer';

defineOptions({ name: 'RoleCreateDrawer' });

const props = withDefaults(
  defineProps<{ returnFocusTo?: HTMLElement | null }>(),
  { returnFocusTo: null },
);
const emit = defineEmits<{
  close: [];
  created: [payload: { replay: boolean; roleName: string }];
  unauthorized: [];
}>();

const drawer = useRoleCreateDrawer({ onUnauthorized: () => emit('unauthorized') });
const {
  store,
  trees,
  form,
  dataScope,
  menuIds,
  localErrors,
  submitError,
  showRetry,
  submitting,
  deptAvailable,
  isDirty,
  submitDisabled,
  submitCreate,
  retryCreate,
  retryMenu,
  retryDept,
} = drawer;

const showDiscardConfirm = ref(false);
const errorSummaryRef = ref<HTMLElement | null>(null);
const dialogRef = ref<HTMLElement | null>(null);
const titleRef = ref<HTMLElement | null>(null);
let previouslyFocused: HTMLElement | null = null;

const summaryMessages = computed(() => {
  const messages = new Set<string>();
  for (const value of Object.values(localErrors.value)) {
    if (value) {
      messages.add(value);
    }
  }
  if (submitError.value) {
    messages.add(submitError.value);
  }
  return Array.from(messages);
});

function updateForm(value: RoleBasicFormValues): void {
  Object.assign(form, value);
}

function updateDataScope(value: { dataScopeType: typeof dataScope.dataScopeType; customDeptIds: string[] }): void {
  dataScope.dataScopeType = value.dataScopeType;
  dataScope.customDeptIds = value.customDeptIds;
}

function updateMenuIds(value: string[]): void {
  menuIds.value = value;
}

function handleBlur(field: Parameters<typeof drawer.handleBlur>[0]): void {
  drawer.handleBlur(field);
}

function handleBeforeUnload(event: BeforeUnloadEvent): void {
  if (isDirty.value && !submitting.value) {
    event.preventDefault();
    event.returnValue = '';
  }
}

async function focusErrors(): Promise<void> {
  await nextTick();
  if (summaryMessages.value.length > 0) {
    errorSummaryRef.value?.focus();
  }
}

async function handleSubmit(): Promise<void> {
  if (submitting.value || submitDisabled.value) {
    return;
  }
  const result = await submitCreate();
  if (result) {
    emit('created', result);
  } else {
    await focusErrors();
  }
}

async function handleRetry(): Promise<void> {
  const result = await retryCreate();
  if (result) {
    emit('created', result);
  } else {
    await focusErrors();
  }
}

function requestCancel(): void {
  if (submitting.value) {
    return;
  }
  if (isDirty.value) {
    showDiscardConfirm.value = true;
    return;
  }
  emit('close');
}

function continueEditing(): void {
  showDiscardConfirm.value = false;
}

function discardAndClose(): void {
  showDiscardConfirm.value = false;
  emit('close');
}

function handleKeydown(event: KeyboardEvent): void {
  if (showDiscardConfirm.value) {
    return;
  }
  trapTabKey(event, dialogRef.value);
  if (event.key === 'Escape' && !submitting.value) {
    event.preventDefault();
    requestCancel();
  }
}

onMounted(() => {
  previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  window.addEventListener('beforeunload', handleBeforeUnload);
  void drawer.loadReferenceTrees();
  void nextTick(() => titleRef.value?.focus());
});

onUnmounted(() => {
  window.removeEventListener('beforeunload', handleBeforeUnload);
  const target = props.returnFocusTo ?? previouslyFocused;
  target?.focus();
});
</script>

<template>
  <div class="drawer-overlay">
    <section
      ref="dialogRef"
      class="role-drawer"
      role="dialog"
      aria-modal="true"
      aria-labelledby="role-create-title"
      tabindex="-1"
      @keydown="handleKeydown"
    >
      <div
        class="drawer-content"
        :inert="showDiscardConfirm ? true : undefined"
        :aria-hidden="showDiscardConfirm ? 'true' : undefined"
      >
        <header class="drawer-header">
          <h2 id="role-create-title" ref="titleRef" class="drawer-title" tabindex="-1">新增角色</h2>
          <button
            type="button"
            class="close-button"
            aria-label="关闭"
            :disabled="submitting"
            @click="requestCancel"
          >
            ×
          </button>
        </header>
        <p class="drawer-description">{{ ROLE_CREATE_DESCRIPTION }}</p>
        <form class="role-form" novalidate @submit.prevent="handleSubmit">
        <div
          v-if="summaryMessages.length > 0"
          ref="errorSummaryRef"
          class="form-error-summary"
          role="alert"
          tabindex="-1"
        >
          <p class="summary-title">请修正以下问题后再提交</p>
          <ul class="summary-list">
            <li v-for="message in summaryMessages" :key="message">{{ message }}</li>
          </ul>
        </div>
        <section class="form-section">
          <h3>基本信息</h3>
          <RoleBasicFields
            :model-value="form"
            mode="create"
            :errors="localErrors"
            :submitting="submitting"
            @update:model-value="updateForm"
            @blur="handleBlur"
          />
        </section>
        <section class="form-section">
          <h3>权限项</h3>
          <p class="section-hint">{{ ROLE_PERMISSION_SECTION_HINT }}</p>
          <p v-if="trees.menuLoading.value" class="field-hint">正在加载菜单树…</p>
          <div v-else-if="trees.menuError.value" class="local-error" role="alert">
            <span>{{ ROLE_MENU_TREE_UNAVAILABLE_CREATE }}</span>
            <button type="button" class="secondary-button" @click="retryMenu">重试</button>
          </div>
          <RolePermissionTree
            v-else
            :model-value="menuIds"
            :tree="trees.menuTree.value"
            :disabled="submitting"
            @update:model-value="updateMenuIds"
          />
        </section>
        <section class="form-section">
          <h3>数据范围</h3>
          <div v-if="trees.deptError.value" class="local-error" role="alert">
            <span>部门树暂不可用，暂不可选择自定义部门</span>
            <button type="button" class="secondary-button" @click="retryDept">重试</button>
          </div>
          <RoleDataScopeSelector
            :model-value="dataScope"
            :dept-tree="trees.deptTree.value"
            :dept-available="deptAvailable"
            :disabled="submitting"
            :error="localErrors.customDeptIds"
            :error-field="localErrors.customDeptIds ? 'customDeptIds' : null"
            @update:model-value="updateDataScope"
          />
        </section>
        <footer class="drawer-actions">
          <button type="button" class="secondary-button" :disabled="submitting" @click="requestCancel">
            取消
          </button>
          <button
            v-if="showRetry"
            type="button"
            class="secondary-button"
            :disabled="submitting"
            :aria-busy="submitting ? 'true' : undefined"
            @click="handleRetry"
          >
            {{ submitting ? '处理中…' : '重试' }}
          </button>
          <button
            type="button"
            class="primary-button"
            :disabled="submitDisabled || submitting || store.submitting"
            :aria-busy="submitting ? 'true' : undefined"
            @click="handleSubmit"
          >
            {{ submitting ? '创建中…' : '创建角色' }}
          </button>
        </footer>
      </form>
      </div>
      <RoleDiscardDialog
        v-if="showDiscardConfirm"
        @continue-editing="continueEditing"
        @discard="discardAndClose"
      />
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/RoleCreateDrawer.scss"></style>
