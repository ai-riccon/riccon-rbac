<script setup lang="ts">
import type { RoleBasicField, RoleBasicFormValues, RoleFormErrors } from '@/views/role/roleFormat';

defineOptions({ name: 'RoleBasicFields' });

const props = withDefaults(
  defineProps<{
    modelValue: RoleBasicFormValues;
    mode: 'create' | 'edit';
    errors?: RoleFormErrors;
    submitting?: boolean;
    disabled?: boolean;
  }>(),
  { errors: () => ({}), submitting: false, disabled: false },
);

const emit = defineEmits<{
  'update:modelValue': [value: RoleBasicFormValues];
  blur: [field: RoleBasicField];
}>();

function updateField<K extends keyof RoleBasicFormValues>(field: K, value: RoleBasicFormValues[K]): void {
  emit('update:modelValue', { ...props.modelValue, [field]: value });
}

function handleInput(field: 'roleName' | 'roleCode' | 'remark', event: Event): void {
  const target = event.target as HTMLInputElement | HTMLTextAreaElement | null;
  updateField(field, target?.value ?? '');
}

function handleStatus(event: Event): void {
  const target = event.target as HTMLSelectElement | null;
  updateField('enableStatus', target?.value === 'DISABLED' ? 'DISABLED' : 'ENABLED');
}
</script>

<template>
  <div class="role-basic-fields">
    <div class="form-field">
      <label for="roleName">角色名称 <span aria-hidden="true">*</span></label>
      <input
        id="roleName"
        type="text"
        required
        aria-required="true"
        maxlength="64"
        placeholder="请输入角色名称"
        :value="props.modelValue.roleName"
        :disabled="props.submitting || props.disabled"
        :aria-invalid="props.errors.roleName ? 'true' : undefined"
        :aria-describedby="props.errors.roleName ? 'roleName-error' : undefined"
        @input="handleInput('roleName', $event)"
        @blur="emit('blur', 'roleName')"
      />
      <p v-if="props.errors.roleName" id="roleName-error" class="field-error">{{ props.errors.roleName }}</p>
    </div>
    <div class="form-field">
      <label for="roleCode">
        角色编码 <span v-if="props.mode === 'create'" aria-hidden="true">*</span>
      </label>
      <input
        id="roleCode"
        type="text"
        class="role-code-input"
        :required="props.mode === 'create'"
        :aria-required="props.mode === 'create' ? 'true' : undefined"
        maxlength="64"
        placeholder="例如 AUDITOR，创建后不可修改"
        :value="props.modelValue.roleCode"
        :disabled="props.mode === 'edit' || props.submitting || props.disabled"
        :aria-invalid="props.errors.roleCode ? 'true' : undefined"
        :aria-describedby="props.errors.roleCode ? 'roleCode-error' : undefined"
        @input="handleInput('roleCode', $event)"
        @blur="emit('blur', 'roleCode')"
      />
      <p v-if="props.mode === 'edit'" class="field-hint">角色编码创建后不可修改</p>
      <p v-if="props.errors.roleCode" id="roleCode-error" class="field-error">{{ props.errors.roleCode }}</p>
    </div>
    <div v-if="props.mode === 'create'" class="form-field">
      <label for="enableStatus">状态</label>
      <select
        id="enableStatus"
        :value="props.modelValue.enableStatus"
        :disabled="props.submitting || props.disabled"
        @change="handleStatus"
      >
        <option value="ENABLED">启用</option>
        <option value="DISABLED">停用</option>
      </select>
      <p v-if="props.errors.enableStatus" class="field-error">{{ props.errors.enableStatus }}</p>
    </div>
    <div class="form-field">
      <label for="remark">说明</label>
      <textarea
        id="remark"
        rows="3"
        maxlength="500"
        placeholder="简要说明该角色的职责与适用范围（选填）"
        :value="props.modelValue.remark"
        :disabled="props.submitting || props.disabled"
        :aria-invalid="props.errors.remark ? 'true' : undefined"
        :aria-describedby="props.errors.remark ? 'remark-error' : undefined"
        @input="handleInput('remark', $event)"
        @blur="emit('blur', 'remark')"
      ></textarea>
      <p v-if="props.errors.remark" id="remark-error" class="field-error">{{ props.errors.remark }}</p>
    </div>
  </div>
</template>

<style scoped lang="scss" src="./styles/RoleBasicFields.scss"></style>
