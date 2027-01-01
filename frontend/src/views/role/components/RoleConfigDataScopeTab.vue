<script setup lang="ts">
import type { DeptTreeNode } from '@/api/dept';
import type { DataScopeType } from '@/api/role';
import RoleDataScopeSelector from '@/views/role/RoleDataScopeSelector.vue';
import RoleInlineError from '@/views/role/components/RoleInlineError.vue';
import {
  ROLE_DATA_SCOPE_READONLY_HINT,
  ROLE_DEPT_TREE_UNAVAILABLE_CONFIG,
} from '@/views/role/roleFormat';

defineOptions({ name: 'RoleConfigDataScopeTab' });

defineProps<{
  modelValue: { dataScopeType: DataScopeType; customDeptIds: string[] };
  deptTree: DeptTreeNode[];
  deptLoading: boolean;
  deptError: boolean;
  deptAvailable: boolean;
  error: string;
  fieldError: string;
  fieldErrorField?: 'dataScopeType' | 'customDeptIds' | null;
  showRefresh: boolean;
  showRetry: boolean;
  canDataScope: boolean;
  submitting: boolean;
}>();

const emit = defineEmits<{
  'update:modelValue': [value: { dataScopeType: DataScopeType; customDeptIds: string[] }];
  save: [];
  cancel: [];
  refresh: [];
  retry: [];
  retryDept: [];
}>();
</script>

<template>
  <section id="role-tabpanel-dataScope" class="tab-panel" role="tabpanel" aria-labelledby="role-tab-dataScope">
    <h3>数据范围</h3>
    <p v-if="!canDataScope" class="readonly-hint">{{ ROLE_DATA_SCOPE_READONLY_HINT }}</p>
    <RoleInlineError
      :message="error"
      :show-refresh="showRefresh"
      :show-retry="showRetry"
      :submitting="submitting"
      @refresh="emit('refresh')"
      @retry="emit('retry')"
    />
    <p v-if="deptLoading" class="field-hint">正在加载部门树…</p>
    <div v-else-if="deptError" class="local-error" role="alert">
      <span>{{ ROLE_DEPT_TREE_UNAVAILABLE_CONFIG }}</span>
      <button type="button" class="secondary-button" @click="emit('retryDept')">重试</button>
    </div>
    <RoleDataScopeSelector
      :model-value="modelValue"
      :dept-tree="deptTree"
      :dept-available="deptAvailable"
      :disabled="!canDataScope || submitting"
      :error="fieldError"
      :error-field="fieldErrorField"
      @update:model-value="emit('update:modelValue', $event)"
    />
    <div class="tab-actions">
      <button type="button" class="secondary-button" :disabled="submitting" @click="emit('cancel')">
        取消
      </button>
      <button
        v-if="canDataScope"
        type="button"
        class="primary-button"
        :disabled="!deptAvailable || submitting"
        :aria-busy="submitting ? 'true' : undefined"
        @click="emit('save')"
      >
        {{ submitting ? '保存中…' : '保存数据范围' }}
      </button>
    </div>
  </section>
</template>
