<script setup lang="ts">
import type { UserItem } from '@/api/user';
import type { DeptOption, OptionState, RoleOption } from '@/views/user/useUserReferenceOptions';

defineOptions({ name: 'UserFormFields' });

const props = defineProps<{
  mode: 'create' | 'edit';
  form: {
    loginAccount: string;
    realName: string;
    deptId: string;
    roleIds: string[];
    initialPassword: string;
    confirmPassword: string;
  };
  errors: Record<string, string>;
  fieldErrors: Record<string, string>;
  deptOptions: DeptOption[];
  deptState: OptionState;
  roleOptions: RoleOption[];
  roleState: OptionState;
  user?: UserItem | null;
}>();

const emit = defineEmits<{ 'retry-roles': [] }>();

function fieldError(field: string, serverField?: string): string {
  return props.errors[field] || props.fieldErrors[field]
    || (serverField ? props.fieldErrors[serverField] : '') || '';
}

function deptStatusMessage(): string {
  if (props.deptState === 'loading') {
    return '正在加载部门选项…';
  }
  if (props.deptState === 'forbidden') {
    return '缺少部门查询权限（sys:dept:list），暂不可选择归属部门。';
  }
  if (props.deptState === 'error') {
    return '部门选项加载失败，暂不可选择归属部门。';
  }
  return '';
}

function roleStatusMessage(): string {
  if (props.roleState === 'loading') {
    return '正在加载角色选项…';
  }
  if (props.roleState === 'forbidden') {
    return '缺少角色查询权限，暂不可选择角色';
  }
  if (props.roleState === 'error') {
    return '角色选项加载失败，请重试。';
  }
  if (props.roleOptions.length === 0) {
    return '暂无可分配角色';
  }
  return '';
}

function hasCurrentDeptOption(): boolean {
  return props.deptOptions.some((dept) => dept.deptId === props.form.deptId);
}
</script>

<template>
  <div class="user-form-fields">
  <label for="userLoginAccount">登录账号 <span v-if="mode === 'create'">*</span></label>
  <input
    id="userLoginAccount"
    v-model="form.loginAccount"
    type="text"
    maxlength="64"
    :readonly="mode === 'edit'"
    :disabled="mode === 'edit'"
    placeholder="请输入登录账号"
    :aria-invalid="Boolean(fieldError('loginAccount')) || undefined"
    aria-describedby="userLoginAccountError"
  />
  <p v-if="mode === 'edit'" class="field-hint">登录账号创建后不可修改</p>
  <p v-if="fieldError('loginAccount')" id="userLoginAccountError" class="field-error" role="alert">
    {{ fieldError('loginAccount') }}
  </p>

  <label for="userRealName">姓名 *</label>
  <input
    id="userRealName"
    v-model="form.realName"
    type="text"
    maxlength="64"
    placeholder="请输入姓名"
    :aria-invalid="Boolean(fieldError('realName')) || undefined"
    aria-describedby="userRealNameError"
  />
  <p v-if="mode === 'edit'" class="field-hint">
    当前姓名（脱敏）：{{ user?.realName }}；保持默认脱敏值不变则不修改真实姓名。
  </p>
  <p v-if="fieldError('realName')" id="userRealNameError" class="field-error" role="alert">
    {{ fieldError('realName') }}
  </p>

  <label for="userDeptId">归属部门 *</label>
  <select
    id="userDeptId"
    v-model="form.deptId"
    :disabled="deptState !== 'ready'"
    :aria-invalid="Boolean(fieldError('deptId')) || undefined"
    aria-describedby="userDeptIdError"
  >
    <option value="">请选择归属部门</option>
    <option v-if="mode === 'edit' && form.deptId && !hasCurrentDeptOption()" :value="form.deptId">
      当前归属部门（{{ form.deptId }}）
    </option>
    <option v-for="dept in deptOptions" :key="dept.deptId" :value="dept.deptId">
      {{ '　'.repeat(dept.depth) + dept.deptName }}
    </option>
  </select>
  <p v-if="deptStatusMessage()" class="field-hint">{{ deptStatusMessage() }}</p>
  <p v-if="fieldError('deptId')" id="userDeptIdError" class="field-error" role="alert">
    {{ fieldError('deptId') }}
  </p>

  <label for="userRoleIds">角色</label>
  <select
    id="userRoleIds"
    v-model="form.roleIds"
    multiple
    :disabled="roleState !== 'ready'"
    :aria-invalid="Boolean(fieldError('roleIds')) || undefined"
    aria-describedby="userRoleIdsError"
  >
    <option v-for="role in roleOptions" :key="role.roleId" :value="role.roleId">
      {{ role.roleName }}
    </option>
  </select>
  <p class="field-hint">可分配零个或多个启用角色；已停用角色不可分配</p>
  <p v-if="roleStatusMessage()" class="field-hint">{{ roleStatusMessage() }}</p>
  <button v-if="roleState === 'error'" type="button" class="text-button" @click="emit('retry-roles')">
    重试加载
  </button>
  <p v-if="fieldError('roleIds')" id="userRoleIdsError" class="field-error" role="alert">
    {{ fieldError('roleIds') }}
  </p>

  <template v-if="mode === 'create'">
    <label for="userInitialPassword">初始密码 *</label>
    <input
      id="userInitialPassword"
      v-model="form.initialPassword"
      type="password"
      autocomplete="new-password"
      maxlength="128"
      :aria-invalid="Boolean(fieldError('initialPassword', 'password')) || undefined"
      aria-describedby="userInitialPasswordError"
    />
    <p
      v-if="fieldError('initialPassword', 'password')"
      id="userInitialPasswordError"
      class="field-error"
      role="alert"
    >
      {{ fieldError('initialPassword', 'password') }}
    </p>
    <label for="userConfirmPassword">确认初始密码 *</label>
    <input
      id="userConfirmPassword"
      v-model="form.confirmPassword"
      type="password"
      autocomplete="new-password"
      maxlength="128"
    />
    <p v-if="errors.confirmPassword" class="field-error" role="alert">{{ errors.confirmPassword }}</p>
  </template>
  <template v-else>
    <p class="field-hint">
      状态：{{ user?.enableStatus === 'ENABLED' ? '启用' : '停用' }}（状态变更请在列表中通过启用或停用操作完成）
    </p>
  </template>
  </div>
</template>

<style scoped lang="scss" src="./styles/UserFormFields.scss"></style>
