<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue';

import type { CreateUserRequest, UpdateUserRequest, UserItem } from '@/api/user';
import UserDiscardDialog from '@/views/user/UserDiscardDialog.vue';
import UserFormFields from '@/views/user/UserFormFields.vue';
import { useDialogFocus } from '@/views/user/useUserForm';
import type { DeptOption, OptionState, RoleOption } from '@/views/user/useUserReferenceOptions';

defineOptions({ name: 'UserFormDrawer' });

const props = withDefaults(
  defineProps<{
    mode: 'create' | 'edit';
    open: boolean;
    user?: UserItem | null;
    deptOptions: DeptOption[];
    deptState?: OptionState;
    roleOptions: RoleOption[];
    roleState?: OptionState;
    errorMessage?: string;
    fieldErrors?: Record<string, string>;
    submitting?: boolean;
    canRetry?: boolean;
  }>(),
  {
    user: null,
    deptState: 'ready',
    roleState: 'ready',
    errorMessage: '',
    fieldErrors: () => ({}),
    submitting: false,
    canRetry: false,
  },
);

const emit = defineEmits<{
  submit: [payload: CreateUserRequest | UpdateUserRequest];
  cancel: [];
  retry: [];
  'retry-roles': [];
}>();

const form = reactive({
  loginAccount: '',
  realName: '',
  deptId: '',
  roleIds: [] as string[],
  initialPassword: '',
  confirmPassword: '',
});
const errors = reactive<Record<string, string>>({});
const discardOpen = ref(false);
const drawerRef = ref<HTMLElement | null>(null);
const initialSnapshot = ref('');

function snapshot(): string {
  return JSON.stringify(form);
}

function resetForm(): void {
  for (const key of Object.keys(errors)) {
    delete errors[key];
  }
  discardOpen.value = false;
  if (props.mode === 'edit' && props.user) {
    form.loginAccount = props.user.loginAccount;
    form.realName = props.user.realName;
    form.deptId = props.user.deptId;
    form.roleIds = props.user.roles.map((role) => role.roleId);
    form.initialPassword = '';
    form.confirmPassword = '';
  } else {
    form.loginAccount = '';
    form.realName = '';
    form.deptId = '';
    form.roleIds = [];
    form.initialPassword = '';
    form.confirmPassword = '';
  }
  initialSnapshot.value = snapshot();
}

watch(
  () => [props.open, props.mode, props.user?.userId],
  () => {
    if (props.open) {
      resetForm();
    } else {
      discardOpen.value = false;
    }
  },
  { immediate: true },
);

const isDirty = computed(() => snapshot() !== initialSnapshot.value);
const createBlockedByDept = computed(() => props.mode === 'create' && props.deptState !== 'ready');

const { onKeydown } = useDialogFocus({
  open: () => props.open,
  rootRef: drawerRef,
  initialFocus: () => drawerRef.value,
  onEscape: () => {
    if (discardOpen.value) {
      discardOpen.value = false;
    } else {
      requestClose();
    }
  },
});

function requestClose(): void {
  if (props.submitting) {
    return;
  }
  if (isDirty.value) {
    discardOpen.value = true;
  } else {
    emit('cancel');
  }
}

function validate(): boolean {
  for (const key of Object.keys(errors)) {
    delete errors[key];
  }
  if (props.mode === 'create') {
    if (!form.loginAccount.trim()) {
      errors.loginAccount = '请输入登录账号。';
    }
    if (!form.realName.trim()) {
      errors.realName = '请输入姓名。';
    }
  } else if (!form.realName.trim()) {
    errors.realName = '请输入姓名。';
  }
  if (!form.deptId || createBlockedByDept.value) {
    errors.deptId = '请选择归属部门。';
  }
  if (props.mode === 'create') {
    if (!form.initialPassword) {
      errors.initialPassword = '请输入初始密码。';
    } else if (form.initialPassword !== form.confirmPassword) {
      errors.confirmPassword = '两次输入的初始密码不一致，请重新确认。';
    }
  }
  return Object.keys(errors).length === 0;
}

function submit(): void {
  if (!validate()) {
    return;
  }
  if (props.mode === 'create') {
    emit('submit', {
      loginAccount: form.loginAccount.trim(),
      realName: form.realName.trim(),
      deptId: form.deptId,
      roleIds: [...form.roleIds],
      initialPassword: form.initialPassword,
    } satisfies CreateUserRequest);
  } else if (props.user) {
    emit('submit', {
      realName: form.realName.trim(),
      deptId: form.deptId,
      roleIds: [...form.roleIds],
      enableStatus: props.user.enableStatus,
      version: props.user.version,
    } satisfies UpdateUserRequest);
  }
}
</script>

<template>
  <div v-if="open" class="user-drawer-overlay">
    <section
      ref="drawerRef"
      class="user-drawer"
      role="dialog"
      aria-modal="true"
      :aria-label="mode === 'create' ? '新增用户' : `编辑用户「${user?.realName ?? ''}」`"
      tabindex="-1"
      @keydown="onKeydown"
    >
      <header class="user-drawer-header">
        <div>
          <h2>{{ mode === 'create' ? '新增用户' : `编辑用户「${user?.realName ?? ''}」` }}</h2>
          <p v-if="mode === 'create'">创建账号、指定归属部门与角色，并设置初始密码。</p>
          <p v-else>登录账号不可修改；如需调整状态，请在列表使用启用或停用。</p>
        </div>
        <button type="button" aria-label="关闭抽屉" :disabled="submitting" @click="requestClose">关闭</button>
      </header>
      <form novalidate class="user-form" @submit.prevent="submit">
        <div v-if="errorMessage" class="form-error-summary" role="alert">{{ errorMessage }}</div>
        <UserFormFields
          :mode="mode"
          :form="form"
          :errors="errors"
          :field-errors="fieldErrors"
          :dept-options="deptOptions"
          :dept-state="deptState"
          :role-options="roleOptions"
          :role-state="roleState"
          :user="user"
          @retry-roles="emit('retry-roles')"
        />
        <div class="user-drawer-actions">
          <button type="button" :disabled="submitting" @click="requestClose">取消</button>
          <button v-if="canRetry" type="button" class="text-button" :disabled="submitting" @click="emit('retry')">
            重试提交
          </button>
          <button type="submit" class="primary-button" :disabled="submitting || createBlockedByDept">
            {{ submitting ? '正在保存…' : mode === 'create' ? '创建用户' : '保存修改' }}
          </button>
        </div>
        <p v-if="createBlockedByDept" class="field-hint">归属部门选项不可用，暂不可创建用户。</p>
      </form>
      <UserDiscardDialog
        :open="discardOpen"
        @confirm="discardOpen = false; emit('cancel')"
        @cancel="discardOpen = false"
      />
    </section>
  </div>
</template>

<style scoped lang="scss" src="./styles/UserFormDrawer.scss"></style>
