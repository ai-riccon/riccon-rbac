import { computed, reactive, ref } from 'vue';
import { isBusinessError } from '@/api/http';
import type { DataScopeType, RoleDetail } from '@/api/role';
import { useRoleStore } from '@/stores/role';
import {
  ROLE_BASIC_SUCCESS_MESSAGE,
  ROLE_DATA_SCOPE_SUCCESS_MESSAGE,
  ROLE_PERMISSION_SUCCESS_MESSAGE,
  ROLE_REPLAY_MESSAGE,
  buildPermissionItems,
  mapRoleWriteError,
  nextVersion,
  normalizeIdList,
  resolveRoleFieldError,
  toAssignMenusRequest,
  toUpdateRoleDataScopeRequest,
  toUpdateRoleRequest,
  validateRoleBasic,
  validateRoleField,
  type RoleBasicField,
  type RoleBasicFormValues,
  type RoleFormErrors,
} from '@/views/role/roleFormat';
import { useRoleReferenceTrees } from '@/views/role/useRoleReferenceTrees';
export type RoleConfigTab = 'basic' | 'permission' | 'dataScope';
export interface RoleConfigDrawerProps {
  roleId: string;
  permissions?: string[];
}
export interface RoleConfigCallbacks {
  onUnauthorized?: () => void;
  onStatus?: (message: string) => void;
}
export function useRoleConfigDrawer(props: RoleConfigDrawerProps, callbacks: RoleConfigCallbacks = {}) {
  const store = useRoleStore();
  const trees = useRoleReferenceTrees();
  const activeTab = ref<RoleConfigTab>('basic');
  const loading = ref(true);
  const loadErrorCode = ref<number | null>(null);
  const detail = computed(() => store.detail);
  const roleReady = computed(() => store.detail !== null && store.detail.roleId === props.roleId);
  const hasPermission = (code: string): boolean =>
    props.permissions === undefined || props.permissions.includes(code);
  const canUpdate = computed(() => hasPermission('sys:role:update'));
  const canAssign = computed(() => hasPermission('sys:role:assign-permissions'));
  const canDataScope = computed(() => hasPermission('sys:role:data-scope'));
  const menuAvailable = computed(() => !trees.menuLoading.value && !trees.menuError.value);
  const deptAvailable = computed(() => !trees.deptLoading.value && !trees.deptError.value);
  const basicForm = reactive<RoleBasicFormValues>({
    roleName: '',
    roleCode: '',
    enableStatus: 'ENABLED',
    remark: '',
  });
  const basicErrors = ref<RoleFormErrors>({});
  const basicError = ref('');
  const basicShowRefresh = ref(false);
  const basicShowRetry = ref(false);
  const basicInitial = ref({ roleName: '', remark: '' });
  const basicDirty = computed(() =>
    JSON.stringify({ roleName: basicForm.roleName, remark: basicForm.remark })
    !== JSON.stringify(basicInitial.value));
  const permissionSelected = ref<string[]>([]);
  const permissionInitial = ref<string[]>([]);
  const permissionError = ref('');
  const permissionShowRefresh = ref(false);
  const permissionShowRetry = ref(false);
  const permissionDirty = computed(() =>
    JSON.stringify([...permissionSelected.value].sort())
    !== JSON.stringify([...permissionInitial.value].sort()));
  const dataScope = reactive<{ dataScopeType: DataScopeType; customDeptIds: string[] }>({
    dataScopeType: 'SELF',
    customDeptIds: [],
  });
  const dataScopeInitial = ref<{ dataScopeType: DataScopeType; customDeptIds: string[] }>({
    dataScopeType: 'SELF',
    customDeptIds: [],
  });
  const dataScopeError = ref('');
  const dataScopeFieldError = ref('');
  const dataScopeFieldErrorField = ref<'dataScopeType' | 'customDeptIds' | null>(null);
  const dataScopeShowRefresh = ref(false);
  const dataScopeShowRetry = ref(false);
  const dataScopeDirty = computed(() =>
    JSON.stringify({ dataScopeType: dataScope.dataScopeType, customDeptIds: [...dataScope.customDeptIds] })
    !== JSON.stringify({ dataScopeType: dataScopeInitial.value.dataScopeType, customDeptIds: [...dataScopeInitial.value.customDeptIds] }));
  const discardVisible = ref(false);
  let pendingSwitchTab: RoleConfigTab | null = null;
  let pendingClose = false;
  const loadError = computed(() => {
    if (loadErrorCode.value === null) {
      return '';
    }
    if (loadErrorCode.value === 100003) {
      return '无权限访问。';
    }
    if (loadErrorCode.value === 100004) {
      return '目标资源不存在或已被删除，请刷新列表后重试。';
    }
    return '角色详情加载失败，请稍后重试。';
  });
  const submitting = computed(() => store.submitting);
  const anyDirty = computed(() => basicDirty.value || permissionDirty.value || dataScopeDirty.value);
  function emitStatus(message: string): void {
    callbacks.onStatus?.(message);
  }
  function resetTab(tab: RoleConfigTab): void {
    if (tab === 'basic') {
      basicForm.roleName = basicInitial.value.roleName;
      basicForm.remark = basicInitial.value.remark;
      basicErrors.value = {};
      basicError.value = '';
      basicShowRefresh.value = false;
      basicShowRetry.value = false;
    } else if (tab === 'permission') {
      permissionSelected.value = [...permissionInitial.value];
      permissionError.value = '';
      permissionShowRefresh.value = false;
      permissionShowRetry.value = false;
    } else {
      dataScope.dataScopeType = dataScopeInitial.value.dataScopeType;
      dataScope.customDeptIds = [...dataScopeInitial.value.customDeptIds];
      dataScopeError.value = '';
      dataScopeFieldError.value = '';
      dataScopeFieldErrorField.value = null;
      dataScopeShowRefresh.value = false;
      dataScopeShowRetry.value = false;
    }
  }
  function initFromDetail(): void {
    const current = store.detail;
    if (!current) {
      return;
    }
    basicForm.roleName = current.roleName;
    basicForm.roleCode = current.roleCode;
    basicForm.enableStatus = current.enableStatus;
    basicForm.remark = current.remark;
    basicInitial.value = { roleName: current.roleName, remark: current.remark };
    basicErrors.value = {};
    basicError.value = '';
    basicShowRefresh.value = false;
    basicShowRetry.value = false;
    const assignedIds = current.permissionItems.map((item) => item.menuId);
    permissionSelected.value = normalizeIdList(assignedIds);
    permissionInitial.value = [...permissionSelected.value];
    permissionError.value = '';
    permissionShowRefresh.value = false;
    permissionShowRetry.value = false;
    dataScope.dataScopeType = current.dataScopeType;
    dataScope.customDeptIds = [...current.customDeptIds];
    dataScopeInitial.value = {
      dataScopeType: current.dataScopeType,
      customDeptIds: [...current.customDeptIds],
    };
    dataScopeError.value = '';
    dataScopeFieldError.value = '';
    dataScopeFieldErrorField.value = null;
    dataScopeShowRefresh.value = false;
    dataScopeShowRetry.value = false;
  }
  async function load(): Promise<void> {
    loading.value = true;
    loadErrorCode.value = null;
    try {
      await Promise.all([store.loadRoleDetail(props.roleId), trees.loadReferenceTrees()]);
      initFromDetail();
    } catch (error) {
      const code = isBusinessError(error) ? error.code : -1;
      loadErrorCode.value = code;
      if (code === 100002) {
        callbacks.onUnauthorized?.();
      }
    } finally {
      loading.value = false;
    }
  }
  function currentTabDirty(tab: RoleConfigTab): boolean {
    if (tab === 'basic') {
      return basicDirty.value;
    }
    if (tab === 'permission') {
      return permissionDirty.value;
    }
    return dataScopeDirty.value;
  }
  function switchTab(tab: RoleConfigTab): void {
    if (store.submitting || tab === activeTab.value) {
      return;
    }
    if (currentTabDirty(activeTab.value)) {
      pendingSwitchTab = tab;
      pendingClose = false;
      discardVisible.value = true;
      return;
    }
    activeTab.value = tab;
  }
  function requestClose(): boolean {
    if (store.submitting) {
      return false;
    }
    if (anyDirty.value) {
      pendingClose = true;
      pendingSwitchTab = null;
      discardVisible.value = true;
      return false;
    }
    return true;
  }
  function continueEditing(): void {
    discardVisible.value = false;
    pendingSwitchTab = null;
    pendingClose = false;
  }
  function discardChanges(): boolean {
    if (store.submitting) {
      return false;
    }
    const close = pendingClose;
    const nextTab = pendingSwitchTab;
    discardVisible.value = false;
    pendingClose = false;
    pendingSwitchTab = null;
    if (close) {
      return true;
    }
    resetTab(activeTab.value);
    if (nextTab) {
      activeTab.value = nextTab;
    }
    return false;
  }
  function handleError(tab: RoleConfigTab, error: unknown): void {
    const code = isBusinessError(error) ? error.code : -1;
    if (code === 100002) {
      callbacks.onUnauthorized?.();
    }
    const fieldInfo = resolveRoleFieldError(code);
    if (tab === 'basic') {
      if (fieldInfo.field === 'roleName' || fieldInfo.field === 'roleCode') {
        basicErrors.value = { ...basicErrors.value, [fieldInfo.field]: fieldInfo.message };
      } else {
        basicError.value = mapRoleWriteError(code, { hasVersion: true });
      }
      basicShowRefresh.value = code === 100005;
      basicShowRetry.value = code === -1;
    } else if (tab === 'permission') {
      permissionError.value = fieldInfo.field === 'permissionItems'
        ? fieldInfo.message
        : mapRoleWriteError(code, { hasVersion: true });
      permissionShowRefresh.value = code === 100005;
      permissionShowRetry.value = code === -1;
    } else {
      if (fieldInfo.field === 'customDeptIds' || fieldInfo.field === 'dataScopeType') {
        dataScopeFieldError.value = fieldInfo.message;
        dataScopeFieldErrorField.value = fieldInfo.field;
      } else {
        dataScopeError.value = mapRoleWriteError(code, { hasVersion: true });
        dataScopeFieldErrorField.value = null;
      }
      dataScopeShowRefresh.value = code === 100005;
      dataScopeShowRetry.value = code === -1;
    }
  }
  async function saveBasic(): Promise<boolean> {
    if (!canUpdate.value || !store.detail || store.submitting) {
      return false;
    }
    const errors = validateRoleBasic({ ...basicForm, enableStatus: store.detail.enableStatus }, 'edit');
    basicErrors.value = errors;
    if (Object.keys(errors).length > 0) {
      return false;
    }
    basicError.value = '';
    basicShowRefresh.value = false;
    basicShowRetry.value = false;
    const submittedName = basicForm.roleName.trim();
    const submittedRemark = basicForm.remark;
    try {
      const result = await store.updateRole(
        store.detail.roleId,
        toUpdateRoleRequest({ roleName: submittedName, remark: submittedRemark }, store.detail.version),
      );
      basicForm.roleName = submittedName;
      basicForm.remark = submittedRemark;
      basicInitial.value = { roleName: submittedName, remark: submittedRemark };
      updateDetailPatch({ roleName: submittedName, remark: submittedRemark, version: result.data.version });
      emitStatus(result.replay ? ROLE_REPLAY_MESSAGE : ROLE_BASIC_SUCCESS_MESSAGE);
      return true;
    } catch (error) {
      handleError('basic', error);
      return false;
    }
  }
  async function savePermissions(): Promise<boolean> {
    if (!canAssign.value || !menuAvailable.value || !store.detail || store.submitting) {
      return false;
    }
    permissionError.value = '';
    permissionShowRefresh.value = false;
    permissionShowRetry.value = false;
    try {
      const result = await store.assignRoleMenus(
        store.detail.roleId,
        toAssignMenusRequest(permissionSelected.value, store.detail.version),
      );
      permissionInitial.value = [...permissionSelected.value];
      if (store.detail) {
        store.detail = {
          ...store.detail,
          version: result.data.version,
          permissionItems: buildPermissionItems(permissionSelected.value, store.detail.permissionItems, trees.menuTree.value),
        };
      }
      emitStatus(result.replay ? ROLE_REPLAY_MESSAGE : ROLE_PERMISSION_SUCCESS_MESSAGE);
      return true;
    } catch (error) {
      handleError('permission', error);
      return false;
    }
  }
  async function saveDataScope(): Promise<boolean> {
    if (!canDataScope.value || !deptAvailable.value || !store.detail || store.submitting) {
      return false;
    }
    dataScopeFieldError.value = '';
    dataScopeFieldErrorField.value = null;
    if (dataScope.dataScopeType === 'CUSTOM' && dataScope.customDeptIds.length === 0) {
      dataScopeFieldError.value = '自定义数据范围至少选择一个部门，请勾选部门后再保存。';
      dataScopeFieldErrorField.value = 'customDeptIds';
      return false;
    }
    dataScopeError.value = '';
    dataScopeShowRefresh.value = false;
    dataScopeShowRetry.value = false;
    try {
      const result = await store.updateRoleDataScope(
        store.detail.roleId,
        toUpdateRoleDataScopeRequest(
          dataScope.dataScopeType,
          dataScope.customDeptIds,
          store.detail.version,
        ),
      );
      dataScopeInitial.value = {
        dataScopeType: dataScope.dataScopeType,
        customDeptIds: [...dataScope.customDeptIds],
      };
      emitStatus(result.replay ? ROLE_REPLAY_MESSAGE : ROLE_DATA_SCOPE_SUCCESS_MESSAGE);
      return true;
    } catch (error) {
      handleError('dataScope', error);
      return false;
    }
  }
  async function refreshData(): Promise<void> {
    basicError.value = '';
    permissionError.value = '';
    dataScopeError.value = '';
    dataScopeFieldError.value = '';
    dataScopeFieldErrorField.value = null;
    await load();
  }
  async function retryTab(tab: RoleConfigTab): Promise<void> {
    if (!store.pendingWrite || store.submitting) {
      return;
    }
    const pending = store.pendingWrite;
    try {
      const response = await store.retryPendingWrite();
      if (tab === 'basic') {
        const roleName = pending.type === 'update' ? pending.input.roleName : basicForm.roleName.trim();
        const remark = pending.type === 'update' ? (pending.input.remark ?? '') : basicForm.remark;
        basicForm.roleName = roleName;
        basicForm.remark = remark;
        basicInitial.value = { roleName, remark };
        updateDetailPatch({
          roleName,
          remark,
          version: nextVersion(response.result.data, store.detail?.version ?? 0),
        });
      } else if (tab === 'permission') {
        const menuIds = pending.type === 'assignMenus' ? pending.input.menuIds : permissionSelected.value;
        permissionSelected.value = [...menuIds];
        permissionInitial.value = [...menuIds];
        updateDetailPatch({
          version: nextVersion(response.result.data, store.detail?.version ?? 0),
          permissionItems: buildPermissionItems(menuIds, store.detail?.permissionItems ?? [], trees.menuTree.value),
        });
      } else {
        const scopeType = pending.type === 'dataScope' ? pending.input.dataScopeType : dataScope.dataScopeType;
        const scopeDeptIds = pending.type === 'dataScope'
          ? [...(pending.input.customDeptIds ?? [])]
          : [...dataScope.customDeptIds];
        dataScope.dataScopeType = scopeType;
        dataScope.customDeptIds = scopeDeptIds;
        dataScopeInitial.value = { dataScopeType: scopeType, customDeptIds: [...scopeDeptIds] };
        updateDetailPatch({
          dataScopeType: scopeType,
          customDeptIds: [...scopeDeptIds],
          version: nextVersion(response.result.data, store.detail?.version ?? 0),
        });
      }
      const message = tab === 'basic'
        ? ROLE_BASIC_SUCCESS_MESSAGE
        : tab === 'permission'
          ? ROLE_PERMISSION_SUCCESS_MESSAGE
          : ROLE_DATA_SCOPE_SUCCESS_MESSAGE;
      emitStatus(response.result.replay ? ROLE_REPLAY_MESSAGE : message);
      resetTabFlags(tab);
    } catch (error) {
      handleError(tab, error);
    }
  }
  function updateDetailPatch(patch: Partial<RoleDetail>): void {
    if (store.detail) {
      store.detail = { ...store.detail, ...patch };
    }
  }
  function resetTabFlags(tab: RoleConfigTab): void {
    if (tab === 'basic') {
      basicError.value = '';
      basicErrors.value = {};
      basicShowRefresh.value = false;
      basicShowRetry.value = false;
    } else if (tab === 'permission') {
      permissionError.value = '';
      permissionShowRefresh.value = false;
      permissionShowRetry.value = false;
    } else {
      dataScopeError.value = '';
      dataScopeFieldError.value = '';
      dataScopeFieldErrorField.value = null;
      dataScopeShowRefresh.value = false;
      dataScopeShowRetry.value = false;
    }
  }
  return {
    store,
    trees,
    activeTab,
    loading,
    loadErrorCode,
    loadError,
    detail,
    roleReady,
    canUpdate,
    canAssign,
    canDataScope,
    menuAvailable,
    deptAvailable,
    basicForm,
    basicErrors,
    basicError,
    basicShowRefresh,
    basicShowRetry,
    basicDirty,
    permissionSelected,
    permissionError,
    permissionShowRefresh,
    permissionShowRetry,
    permissionDirty,
    dataScope,
    dataScopeError,
    dataScopeFieldError,
    dataScopeFieldErrorField,
    dataScopeShowRefresh,
    dataScopeShowRetry,
    dataScopeDirty,
    discardVisible,
    submitting,
    load,
    switchTab,
    requestClose,
    continueEditing,
    discardChanges,
    saveBasic,
    savePermissions,
    saveDataScope,
    refreshData,
    retryTab,
    retryMenu: trees.loadMenuTree,
    retryDept: trees.loadDeptTree,
    handleBlurBasic: (field: RoleBasicField) => {
      const values = { ...basicForm, enableStatus: store.detail?.enableStatus ?? 'ENABLED' };
      const message = validateRoleField(field, values, 'edit');
      const next = { ...basicErrors.value };
      if (message) {
        next[field] = message;
      } else {
        delete next[field];
      }
      basicErrors.value = next;
    },
  };
}
