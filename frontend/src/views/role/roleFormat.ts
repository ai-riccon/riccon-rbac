import type { MenuTreeNode } from '@/api/menu';
import type {
  CreateRoleRequest,
  DataScopeType,
  RoleEnableStatus,
  RolePermissionItem,
  RoleMenuType,
  UpdateRoleDataScopeRequest,
} from '@/api/role';

export type RoleBasicField = 'roleName' | 'roleCode' | 'enableStatus' | 'remark';
export type RoleCreateField = RoleBasicField | 'dataScopeType' | 'customDeptIds' | 'permissionItems';

export interface RoleBasicFormValues {
  roleName: string;
  roleCode: string;
  enableStatus: RoleEnableStatus;
  remark: string;
}

export interface RoleCreateFormValues extends RoleBasicFormValues {
  dataScopeType: DataScopeType;
  customDeptIds: string[];
  menuIds?: string[];
}

export interface RoleFormErrors {
  roleName?: string;
  roleCode?: string;
  enableStatus?: string;
  remark?: string;
  dataScopeType?: string;
  customDeptIds?: string;
  permissionItems?: string;
}

export interface RoleWriteErrorOptions {
  hasVersion?: boolean;
  hasInput?: boolean;
}

export interface RoleFieldErrorInfo {
  field?: RoleCreateField;
  message: string;
}

export interface DataScopeOption {
  value: DataScopeType;
  label: string;
  description: string;
}

export const ROLE_SORT_DESCRIPTION = '排序：创建时间降序';
export const ROLE_FORBIDDEN_MESSAGE =
  '无权限访问。当前账号缺少角色管理查询权限（sys:role:list）。';
export const ROLE_LOAD_FAILED_MESSAGE = '角色列表加载失败。请稍后重试，或联系管理员检查服务状态。';
export const ROLE_REPLAY_MESSAGE = '该请求已处理（重放响应），未重复执行操作。';
export const ROLE_PERMISSION_SUCCESS_MESSAGE = '权限项已保存，对关联用户后续访问立即生效。';
export const ROLE_DATA_SCOPE_SUCCESS_MESSAGE = '数据范围已保存，对关联用户后续访问立即生效。';
export const ROLE_BASIC_SUCCESS_MESSAGE = '角色基本信息已保存。';
export const ROLE_SEARCH_PLACEHOLDER = '搜索名称或权限标识';
export const ROLE_BUILTIN_ROW_REASON = '内置角色：不可编辑、停用、删除或修改权限项';
export const ROLE_RELATED_USER_REASON = '存在关联用户，不可删除';
export const ROLE_PERMISSION_READONLY_HINT =
  '缺少权限项分配权限（sys:role:assign-permissions），仅可查看权限项。';
export const ROLE_DATA_SCOPE_READONLY_HINT =
  '缺少数据范围配置权限（sys:role:data-scope），仅可查看数据范围。';
export const ROLE_BASIC_READONLY_HINT =
  '缺少角色编辑权限（sys:role:update），仅可查看基本信息。';
export const ROLE_MENU_TREE_UNAVAILABLE_CREATE = '菜单树暂不可用，将按空权限项创建角色';
export const ROLE_MENU_TREE_UNAVAILABLE_CONFIG =
  '菜单树加载失败或无菜单查询权限，暂不可配置权限项。';
export const ROLE_DEPT_TREE_UNAVAILABLE_CUSTOM = '部门树暂不可用，暂不可选择自定义部门';
export const ROLE_DEPT_TREE_UNAVAILABLE_CONFIG = '部门树加载失败或无部门查询权限，暂不可配置数据范围。';
export const ROLE_PERMISSION_SECTION_HINT =
  '仅生效状态的菜单与按钮权限项可分配；目录不参与授权；保存后对关联用户后续访问立即生效。';
export const ROLE_CREATE_DESCRIPTION = '设置角色基本信息、权限项与数据范围；创建后默认启用。';
export const ROLE_READONLY_BANNER = '只读模式：当前账号仅可查看角色列表，创建与配置入口已隐藏。';

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

export const dataScopeOptions: DataScopeOption[] = [
  { value: 'ALL', label: '全部', description: '任意部门与用户的数据' },
  {
    value: 'DEPT_AND_CHILDREN',
    label: '本部门及子部门',
    description: '当前用户所属部门及其全部下级部门的数据',
  },
  { value: 'DEPT', label: '本部门', description: '归属部门为当前用户所属部门的数据' },
  { value: 'SELF', label: '仅本人', description: '仅可访问归属用户为当前用户的数据' },
  { value: 'CUSTOM', label: '自定义部门', description: '仅包含所选部门本身，不含其下级部门' },
];

export function enableStatusLabel(status: RoleEnableStatus): string {
  return status === 'ENABLED' ? '启用' : '停用';
}

export function dataScopeTypeLabel(type: DataScopeType): string {
  switch (type) {
    case 'ALL':
      return '全部';
    case 'DEPT_AND_CHILDREN':
      return '本部门及子部门';
    case 'DEPT':
      return '本部门';
    case 'SELF':
      return '仅本人';
    case 'CUSTOM':
      return '自定义部门';
  }
}

export function dataScopeDescription(type: DataScopeType): string {
  return dataScopeOptions.find((option) => option.value === type)?.description ?? '';
}

export function menuTypeLabel(type: RoleMenuType): string {
  return type === 'MENU' ? '菜单' : '按钮';
}

export function permissionSummary(item: RolePermissionItem): string {
  return `${item.menuName}（${item.menuType === 'MENU' ? '菜单' : '按钮'}）`;
}

export function mapRoleLoadError(errorCode: number | null): string {
  return errorCode === 100003 ? ROLE_FORBIDDEN_MESSAGE : ROLE_LOAD_FAILED_MESSAGE;
}

export function mapRoleWriteError(errorCode: number | null, options: RoleWriteErrorOptions = {}): string {
  switch (errorCode) {
    case 100001:
      return '请求参数不合法，请检查输入后重试。';
    case 100002:
      return '登录状态已失效，请重新登录。';
    case 100003:
      return '无权限执行该操作。';
    case 100004:
      return '目标资源不存在或已被删除，请刷新列表后重试。';
    case 100005:
      if (options.hasVersion) {
        if (options.hasInput === false) {
          return '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试。';
        }
        return '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。';
      }
      return '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。';
    case 100006:
      return '请求参数与上次提交不一致，请关闭后重新操作。';
    case 100007:
      return '系统繁忙，请稍后重试。';
    case 100500:
      return '服务暂时不可用，请稍后重试；若持续出现请联系管理员。';
    case -1:
      return NETWORK_ERROR_MESSAGE;
    case 110006:
      return '密码已过期，请先修改密码。';
    case 110007:
      return '须先修改密码后再继续操作。';
    default:
      return resolveRoleFieldError(errorCode).message;
  }
}

export function resolveRoleFieldError(errorCode: number | null): RoleFieldErrorInfo {
  switch (errorCode) {
    case 130001:
      return { field: 'roleName', message: '角色名称已存在，请更换。' };
    case 130002:
      return { field: 'roleCode', message: '角色编码已存在，请更换。' };
    case 130003:
      return { field: 'roleCode', message: '角色编码不可修改。' };
    case 130004:
      return { message: '内置角色不可修改。' };
    case 130005:
      return { message: '内置角色不可停用。' };
    case 130006:
      return { message: '内置角色不可删除。' };
    case 130007:
      return { field: 'permissionItems', message: '内置角色不可修改其权限项。' };
    case 130008:
      return { message: '角色存在关联用户，不可删除。' };
    case 130009:
      return { field: 'permissionItems', message: '仅可分配生效状态的权限项，请移除无效项后重试。' };
    case 130010:
      return { field: 'customDeptIds', message: '自定义数据范围至少选择一个部门。' };
    case 130011:
      return { field: 'customDeptIds', message: '自定义数据范围部门不存在，请重新选择。' };
    case 130012:
      return { field: 'dataScopeType', message: '数据范围类型不合法，请重新选择。' };
    case 130013:
      return { field: 'roleName', message: '请输入角色名称。' };
    case 130014:
      return { field: 'roleCode', message: '请输入角色编码。' };
    default:
      return { message: '操作失败，请稍后重试。' };
  }
}

export function validateRoleField(
  field: RoleBasicField,
  values: RoleBasicFormValues,
  mode: 'create' | 'edit',
): string | undefined {
  if (field === 'roleName') {
    const roleName = values.roleName.trim();
    if (!roleName) {
      return '请输入角色名称。';
    }
    if (roleName.length > 64) {
      return '角色名称不能超过 64 个字符。';
    }
    return undefined;
  }
  if (field === 'roleCode') {
    if (mode !== 'create') {
      return undefined;
    }
    const roleCode = values.roleCode.trim();
    if (!roleCode) {
      return '请输入角色编码。';
    }
    if (roleCode.length > 64) {
      return '角色编码不能超过 64 个字符。';
    }
    return undefined;
  }
  if (field === 'remark') {
    return values.remark.length > 500 ? '说明不能超过 500 个字符。' : undefined;
  }
  return values.enableStatus !== 'ENABLED' && values.enableStatus !== 'DISABLED'
    ? '请选择角色状态。'
    : undefined;
}

export function validateRoleBasic(
  values: RoleBasicFormValues,
  mode: 'create' | 'edit',
): RoleFormErrors {
  const errors: RoleFormErrors = {};
  const fields: RoleBasicField[] = ['roleName', 'roleCode', 'enableStatus', 'remark'];
  for (const field of fields) {
    const message = validateRoleField(field, values, mode);
    if (message) {
      errors[field] = message;
    }
  }
  return errors;
}

export function validateRoleCreate(values: RoleCreateFormValues): RoleFormErrors {
  const errors = validateRoleBasic(values, 'create');
  if (values.dataScopeType === 'CUSTOM' && values.customDeptIds.length === 0) {
    errors.customDeptIds = '自定义数据范围至少选择一个部门，请勾选部门后再保存。';
  }
  return errors;
}

export function normalizeIdList(ids: string[]): string[] {
  const unique = Array.from(new Set(ids));
  unique.sort((left, right) => Number(left) - Number(right));
  return unique;
}

export function toCreateRoleRequest(values: RoleCreateFormValues): CreateRoleRequest {
  return {
    roleName: values.roleName.trim(),
    roleCode: values.roleCode.trim(),
    enableStatus: values.enableStatus,
    dataScopeType: values.dataScopeType,
    customDeptIds: values.dataScopeType === 'CUSTOM' ? normalizeIdList(values.customDeptIds) : [],
    remark: values.remark,
    menuIds: normalizeIdList(values.menuIds ?? []),
  };
}

export function toUpdateRoleRequest(
  values: { roleName: string; remark: string },
  version: number,
): { roleName: string; remark: string; version: number } {
  return {
    roleName: values.roleName.trim(),
    remark: values.remark,
    version,
  };
}

export function toUpdateRoleDataScopeRequest(
  dataScopeType: DataScopeType,
  customDeptIds: string[],
  version: number,
): UpdateRoleDataScopeRequest {
  return {
    dataScopeType,
    customDeptIds: dataScopeType === 'CUSTOM' ? normalizeIdList(customDeptIds) : [],
    version,
  };
}

export function toAssignMenusRequest(
  menuIds: string[],
  version: number,
): { menuIds: string[]; version: number } {
  return { menuIds: normalizeIdList(menuIds), version };
}

export function totalPages(total: number, pageSize: number): number {
  if (total <= 0 || pageSize <= 0) {
    return 1;
  }
  return Math.max(1, Math.ceil(total / pageSize));
}

export function getFocusableElements(container: HTMLElement | null): HTMLElement[] {
  if (!container) {
    return [];
  }
  return Array.from(
    container.querySelectorAll<HTMLElement>(
      'button:not([disabled]), [href], input:not([disabled]), select:not([disabled]), '
        + 'textarea:not([disabled]), [tabindex]:not([tabindex="-1"])',
    ),
  ).filter((element) => element.getAttribute('aria-hidden') !== 'true');
}

export function trapTabKey(event: KeyboardEvent, container: HTMLElement | null): void {
  if (event.key !== 'Tab') {
    return;
  }
  const focusable = getFocusableElements(container);
  if (focusable.length === 0) {
    event.preventDefault();
    container?.focus();
    return;
  }
  const first = focusable[0];
  const last = focusable[focusable.length - 1];
  const active = document.activeElement as HTMLElement | null;
  const inside = active !== null && container?.contains(active) === true;
  if (event.shiftKey) {
    if (!inside || active === first) {
      event.preventDefault();
      last.focus();
    }
  } else if (!inside || active === last) {
    event.preventDefault();
    first.focus();
  }
}

export function collectMenuItems(
  nodes: MenuTreeNode[],
  lookup: Map<string, RolePermissionItem>,
): void {
  for (const node of nodes) {
    if (node.menuType !== 'DIRECTORY' && !lookup.has(node.menuId)) {
      lookup.set(node.menuId, {
        menuId: node.menuId,
        parentId: node.parentId,
        menuName: node.menuName,
        menuType: node.menuType,
        permissionCode: node.permissionCode ?? '',
      });
    }
    collectMenuItems(node.children, lookup);
  }
}

export function buildPermissionItems(
  menuIds: string[],
  existingItems: RolePermissionItem[],
  tree: MenuTreeNode[],
): RolePermissionItem[] {
  const lookup = new Map<string, RolePermissionItem>();
  for (const item of existingItems) {
    lookup.set(item.menuId, item);
  }
  collectMenuItems(tree, lookup);
  return normalizeIdList(menuIds)
    .map((menuId) => lookup.get(menuId))
    .filter((item): item is RolePermissionItem => item !== undefined);
}

export function nextVersion(data: unknown, fallback: number): number {
  if (data && typeof data === 'object' && 'version' in data) {
    const version = (data as { version?: unknown }).version;
    if (typeof version === 'number') {
      return version;
    }
  }
  return fallback;
}
