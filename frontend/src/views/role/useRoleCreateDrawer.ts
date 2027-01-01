import { computed, reactive, ref } from 'vue';

import { isBusinessError } from '@/api/http';
import type { DataScopeType } from '@/api/role';
import { useRoleStore } from '@/stores/role';
import {
  ROLE_MENU_TREE_UNAVAILABLE_CREATE,
  mapRoleWriteError,
  resolveRoleFieldError,
  toCreateRoleRequest,
  validateRoleCreate,
  validateRoleField,
  type RoleBasicField,
  type RoleBasicFormValues,
  type RoleFormErrors,
} from '@/views/role/roleFormat';
import { useRoleReferenceTrees } from '@/views/role/useRoleReferenceTrees';

export interface RoleCreateCallbacks {
  onUnauthorized?: () => void;
}

export function useRoleCreateDrawer(callbacks: RoleCreateCallbacks = {}) {
  const store = useRoleStore();
  const trees = useRoleReferenceTrees();
  const form = reactive<RoleBasicFormValues>({
    roleName: '',
    roleCode: '',
    enableStatus: 'ENABLED',
    remark: '',
  });
  const dataScope = reactive<{ dataScopeType: DataScopeType; customDeptIds: string[] }>({
    dataScopeType: 'SELF',
    customDeptIds: [],
  });
  const menuIds = ref<string[]>([]);
  const localErrors = ref<RoleFormErrors>({});
  const submitError = ref('');
  const errorCode = ref<number | null>(null);
  const showRetry = ref(false);
  const initialSnapshot = JSON.stringify({
    roleName: '',
    roleCode: '',
    enableStatus: 'ENABLED',
    remark: '',
    dataScopeType: 'SELF',
    customDeptIds: [],
    menuIds: [],
  });

  const submitting = computed(() => store.submitting);
  const menuAvailable = computed(() => !trees.menuLoading.value && !trees.menuError.value);
  const deptAvailable = computed(() => !trees.deptLoading.value && !trees.deptError.value);
  const isDirty = computed(() =>
    JSON.stringify({
      ...form,
      dataScopeType: dataScope.dataScopeType,
      customDeptIds: dataScope.customDeptIds,
      menuIds: menuIds.value,
    }) !== initialSnapshot);
  const submitDisabled = computed(() =>
    submitting.value || (dataScope.dataScopeType === 'CUSTOM' && !deptAvailable.value));

  function loadReferenceTrees(): Promise<void> {
    return trees.loadReferenceTrees();
  }

  function handleBlur(field: RoleBasicField): void {
    const message = validateRoleField(field, form, 'create');
    const next = { ...localErrors.value };
    if (message) {
      next[field] = message;
    } else {
      delete next[field];
    }
    localErrors.value = next;
  }

  function buildValues() {
    return {
      ...form,
      dataScopeType: dataScope.dataScopeType,
      customDeptIds: [...dataScope.customDeptIds],
      menuIds: [...menuIds.value],
    };
  }

  function recordError(error: unknown): void {
    const code = isBusinessError(error) ? error.code : -1;
    errorCode.value = code;
    if (code === 100002) {
      callbacks.onUnauthorized?.();
    }
    const fieldError = resolveRoleFieldError(code);
    if (fieldError.field && fieldError.field !== 'dataScopeType' && fieldError.field !== 'permissionItems') {
      localErrors.value = { ...localErrors.value, [fieldError.field]: fieldError.message };
      submitError.value = '';
    } else {
      submitError.value = mapRoleWriteError(code, { hasVersion: false });
    }
    showRetry.value = code === -1;
  }

  async function submitCreate(): Promise<{ replay: boolean; roleName: string } | null> {
    if (submitting.value || submitDisabled.value) {
      return null;
    }
    const errors = validateRoleCreate(buildValues());
    localErrors.value = errors;
    submitError.value = '';
    errorCode.value = null;
    showRetry.value = false;
    if (Object.keys(errors).length > 0) {
      return null;
    }
    try {
      const request = toCreateRoleRequest(buildValues());
      const result = await store.createRole(request);
      return { replay: result.replay, roleName: request.roleName };
    } catch (error) {
      recordError(error);
      return null;
    }
  }

  async function retryCreate(): Promise<{ replay: boolean; roleName: string } | null> {
    if (!store.pendingWrite || store.pendingWrite.type !== 'create' || store.submitting) {
      return null;
    }
    const request = store.pendingWrite.input;
    Object.assign(form, {
      roleName: request.roleName,
      roleCode: request.roleCode,
      enableStatus: request.enableStatus ?? 'ENABLED',
      remark: request.remark ?? '',
    });
    dataScope.dataScopeType = request.dataScopeType ?? 'SELF';
    dataScope.customDeptIds = [...(request.customDeptIds ?? [])];
    menuIds.value = [...(request.menuIds ?? [])];
    try {
      const response = await store.retryPendingWrite();
      submitError.value = '';
      showRetry.value = false;
      return { replay: response.result.replay, roleName: request.roleName };
    } catch (error) {
      recordError(error);
      return null;
    }
  }

  return {
    store,
    trees,
    form,
    dataScope,
    menuIds,
    localErrors,
    submitError,
    errorCode,
    showRetry,
    submitting,
    menuAvailable,
    deptAvailable,
    isDirty,
    submitDisabled,
    menuUnavailableMessage: ROLE_MENU_TREE_UNAVAILABLE_CREATE,
    loadReferenceTrees,
    handleBlur,
    submitCreate,
    retryCreate,
    retryMenu: trees.loadMenuTree,
    retryDept: trees.loadDeptTree,
  };
}
