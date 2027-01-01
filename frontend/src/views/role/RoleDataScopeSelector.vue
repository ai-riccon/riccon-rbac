<script setup lang="ts">
import { computed, reactive, watch } from 'vue';

import type { DeptTreeNode } from '@/api/dept';
import type { DataScopeType } from '@/api/role';
import {
  ROLE_DEPT_TREE_UNAVAILABLE_CUSTOM,
  dataScopeOptions,
} from '@/views/role/roleFormat';
import { flattenDeptTree, toggleSelectedDeptId } from '@/views/role/roleTree';

defineOptions({ name: 'RoleDataScopeSelector' });

const props = withDefaults(
  defineProps<{
    modelValue: { dataScopeType: DataScopeType; customDeptIds: string[] };
    deptTree: DeptTreeNode[];
    deptAvailable?: boolean;
    disabled?: boolean;
    error?: string;
    errorField?: 'dataScopeType' | 'customDeptIds' | null;
  }>(),
  { deptAvailable: true, disabled: false, error: '', errorField: null },
);

const emit = defineEmits<{
  'update:modelValue': [value: { dataScopeType: DataScopeType; customDeptIds: string[] }];
}>();

const local = reactive<{ dataScopeType: DataScopeType; customDeptIds: string[] }>({
  dataScopeType: props.modelValue.dataScopeType,
  customDeptIds: [...props.modelValue.customDeptIds],
});
const deptRows = computed(() => flattenDeptTree(props.deptTree));

watch(
  () => props.modelValue,
  (value) => {
    local.dataScopeType = value.dataScopeType;
    local.customDeptIds = [...value.customDeptIds];
  },
  { deep: true },
);

function update(next: { dataScopeType: DataScopeType; customDeptIds: string[] }): void {
  local.dataScopeType = next.dataScopeType;
  local.customDeptIds = [...next.customDeptIds];
  emit('update:modelValue', next);
}

function handleTypeChange(type: DataScopeType, event: Event): void {
  const target = event.target as HTMLInputElement | null;
  if (target?.checked) {
    update({
      dataScopeType: type,
      customDeptIds: type === 'CUSTOM' ? [...local.customDeptIds] : [],
    });
  }
}

function handleDeptChange(deptId: string, event: Event): void {
  const target = event.target as HTMLInputElement | null;
  update({
    dataScopeType: local.dataScopeType,
    customDeptIds: toggleSelectedDeptId(local.customDeptIds, deptId, Boolean(target?.checked)),
  });
}

function isDeptChecked(deptId: string): boolean {
  return local.customDeptIds.includes(deptId);
}

function radioDescribedBy(option: DataScopeType): string | undefined {
  const ids: string[] = [];
  if (option === 'CUSTOM' && !props.deptAvailable) {
    ids.push('custom-dept-reason');
  }
  if (props.error && (props.errorField === 'dataScopeType' || (option === 'CUSTOM' && props.errorField === 'customDeptIds'))) {
    ids.push('data-scope-error');
  }
  return ids.length > 0 ? ids.join(' ') : undefined;
}
</script>

<template>
  <div class="data-scope-selector">
    <fieldset class="data-scope-group">
      <legend>数据范围</legend>
      <label
        v-for="option in dataScopeOptions"
        :key="option.value"
        class="data-scope-option"
        :class="{ 'is-disabled': props.disabled || (option.value === 'CUSTOM' && !props.deptAvailable) }"
      >
        <input
          type="radio"
          name="dataScopeType"
          :value="option.value"
          :checked="local.dataScopeType === option.value"
          :disabled="props.disabled || (option.value === 'CUSTOM' && !props.deptAvailable)"
          :aria-describedby="radioDescribedBy(option.value)"
          @change="handleTypeChange(option.value, $event)"
        />
        <span class="option-label">{{ option.label }}</span>
        <span class="option-description">{{ option.description }}</span>
        <span
          v-if="option.value === 'CUSTOM' && !props.deptAvailable"
          id="custom-dept-reason"
          class="option-reason"
        >
          {{ ROLE_DEPT_TREE_UNAVAILABLE_CUSTOM }}
        </span>
      </label>
    </fieldset>
    <div
      v-if="local.dataScopeType === 'CUSTOM' && props.deptAvailable"
      class="dept-tree-scroll"
      role="group"
      aria-label="自定义部门"
    >
      <label
        v-for="row in deptRows"
        :key="row.deptId"
        class="dept-row"
        :style="{ paddingLeft: `calc(var(--ric-space-8) * ${row.depth})` }"
      >
        <input
          type="checkbox"
          :data-dept-id="row.deptId"
          :checked="isDeptChecked(row.deptId)"
          :disabled="props.disabled"
          :aria-describedby="props.error && props.errorField === 'customDeptIds' ? 'data-scope-error' : undefined"
          @change="handleDeptChange(row.deptId, $event)"
        />
        <span>{{ row.deptName }}</span>
      </label>
      <p v-if="deptRows.length === 0" class="field-hint">暂无可选部门</p>
    </div>
    <p v-if="props.error" id="data-scope-error" class="field-error" role="alert" aria-live="assertive">
      {{ props.error }}
    </p>
  </div>
</template>

<style scoped lang="scss" src="./styles/RoleDataScopeSelector.scss"></style>
