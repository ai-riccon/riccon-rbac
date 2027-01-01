import type {
  CreateMenuRequest,
  MenuEnableStatus,
  MenuTreeNode,
  MenuType,
  UpdateMenuRequest,
} from '@/api/menu';

export type MenuFormMode = 'create' | 'edit';

export interface MenuFormValues {
  parentId: string;
  menuType: MenuType;
  menuName: string;
  permissionCode: string;
  displayOrder: string;
  enableStatus: MenuEnableStatus;
}

export interface MenuFormErrors {
  parentId?: string;
  menuType?: string;
  menuName?: string;
  permissionCode?: string;
  displayOrder?: string;
  enableStatus?: string;
}

export type MenuField = 'parentId' | 'menuType' | 'menuName' | 'permissionCode' | 'displayOrder' | 'enableStatus';

export interface MenuParentOption {
  menuId: string;
  menuName: string;
  menuType: MenuType;
  depth: number;
  label: string;
  isRoot: boolean;
  disabled: boolean;
  disabledReason: string;
}

export type MenuNodeStatusKind = 'enabled' | 'disabled' | 'inherited_disabled';

export interface MenuNodeStatusInfo {
  effective: boolean;
  statusKind: MenuNodeStatusKind;
  statusLabel: string;
}

export interface MenuTreeRow {
  node: MenuTreeNode;
  depth: number;
  hasChildren: boolean;
  hasOriginalChildren: boolean;
  expanded: boolean;
  effective: boolean;
  statusKind: MenuNodeStatusKind;
  statusLabel: string;
}

export interface MenuFieldErrorInfo {
  field?: MenuField;
  message: string;
}

export interface MenuWriteErrorOptions {
  hasVersion?: boolean;
  hasInput?: boolean;
}

export const MENU_SORT_DESCRIPTION = '排序：同级按显示顺序升序，其次按创建时间升序';
export const MENU_FORBIDDEN_MESSAGE =
  '无权限访问。当前账号缺少菜单管理查询权限（sys:menu:list）。';
export const MENU_LOAD_FAILED_MESSAGE = '菜单树加载失败。请检查网络或稍后重试。';
export const MENU_REPLAY_MESSAGE = '该请求已处理（重放响应），未重复执行操作。';

const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';
const MAX_MENU_NAME_LENGTH = 64;
const MAX_PERMISSION_CODE_LENGTH = 100;
const POSITIVE_INTEGER_PATTERN = /^[1-9][0-9]*$/;
const ALL_TYPES: MenuType[] = ['DIRECTORY', 'MENU'];

export function menuTypeLabel(menuType: MenuType): string {
  switch (menuType) {
    case 'DIRECTORY':
      return '目录';
    case 'MENU':
      return '菜单';
    case 'BUTTON':
      return '按钮';
  }
}

export function enableStatusLabel(enableStatus: MenuEnableStatus): string {
  return enableStatus === 'ENABLED' ? '启用' : '停用';
}

/**
 * 计算节点生效状态与展示文案：自身启用且全部祖先启用才生效，上级停用属于继承停用。
 */
export function resolveNodeStatus(node: MenuTreeNode, ancestorEnabled: boolean): MenuNodeStatusInfo {
  if (node.enableStatus === 'DISABLED') {
    return { effective: false, statusKind: 'disabled', statusLabel: '停用（不生效）' };
  }
  if (!ancestorEnabled) {
    return { effective: false, statusKind: 'inherited_disabled', statusLabel: '自身启用 · 上级停用（不生效）' };
  }
  return { effective: true, statusKind: 'enabled', statusLabel: '启用' };
}

/**
 * 本地过滤菜单树并保留祖先路径；类型与状态筛选递归应用，关键词命中父节点时保留其符合类型/状态筛选的子树。
 */
export function filterMenuTree(
  tree: MenuTreeNode[],
  keyword: string,
  typeFilter: MenuType | 'ALL' = 'ALL',
  statusFilter: MenuEnableStatus | 'ALL' = 'ALL',
): MenuTreeNode[] {
  const query = keyword.trim().toLowerCase();
  const visit = (nodes: MenuTreeNode[], ancestorEnabled: boolean, ignoreKeyword: boolean): MenuTreeNode[] => {
    const result: MenuTreeNode[] = [];
    for (const node of nodes) {
      const effective = ancestorEnabled && node.enableStatus === 'ENABLED';
      const keywordMatch = ignoreKeyword
        || query.length === 0
        || node.menuName.toLowerCase().includes(query)
        || (node.permissionCode ?? '').toLowerCase().includes(query);
      const typeMatch = typeFilter === 'ALL' || node.menuType === typeFilter;
      const statusMatch = statusFilter === 'ALL'
        || (statusFilter === 'ENABLED' ? effective : !effective);
      const selfMatch = keywordMatch && typeMatch && statusMatch;
      const childIgnoreKeyword = ignoreKeyword || (keywordMatch && query.length > 0);
      const children = visit(node.children, effective, childIgnoreKeyword);
      if (selfMatch) {
        result.push({ ...node, children });
      } else if (children.length > 0) {
        result.push({ ...node, children });
      }
    }
    return result;
  };
  return visit(tree, true, false);
}

export function collectMenuCount(tree: MenuTreeNode[]): number {
  let count = 0;
  for (const node of tree) {
    count += 1 + collectMenuCount(node.children);
  }
  return count;
}

export function collectParentIds(tree: MenuTreeNode[]): string[] {
  const ids: string[] = [];
  for (const node of tree) {
    if (node.children.length > 0) {
      ids.push(node.menuId);
      ids.push(...collectParentIds(node.children));
    }
  }
  return ids;
}

export function findMenuById(tree: MenuTreeNode[], menuId: string): MenuTreeNode | null {
  for (const node of tree) {
    if (node.menuId === menuId) {
      return node;
    }
    const found = findMenuById(node.children, menuId);
    if (found) {
      return found;
    }
  }
  return null;
}

/**
 * 返回目标节点的全部祖先标识（从顶层到直属上级），未找到返回空数组。
 */
export function collectAncestorIds(tree: MenuTreeNode[], menuId: string): string[] {
  const path: string[] = [];
  if (findPath(tree, menuId, path)) {
    path.pop();
    return path;
  }
  return [];
}

function findPath(tree: MenuTreeNode[], menuId: string, path: string[]): boolean {
  for (const node of tree) {
    path.push(node.menuId);
    if (node.menuId === menuId) {
      return true;
    }
    if (findPath(node.children, menuId, path)) {
      return true;
    }
    path.pop();
  }
  return false;
}

export function collectSubtreeIds(node: MenuTreeNode): string[] {
  const ids = [node.menuId];
  for (const child of node.children) {
    ids.push(...collectSubtreeIds(child));
  }
  return ids;
}

/**
 * 构建上级候选选项：包含根级；按钮节点与编辑排除的自身/全部下级禁用并说明原因。
 */
export function buildParentOptions(
  tree: MenuTreeNode[],
  excludedIds: Set<string> = new Set(),
): MenuParentOption[] {
  const options: MenuParentOption[] = [{
    menuId: '0',
    menuName: '根级（无上级）',
    menuType: 'DIRECTORY',
    depth: 0,
    label: '根级（无上级）',
    isRoot: true,
    disabled: false,
    disabledReason: '',
  }];
  const visit = (nodes: MenuTreeNode[], depth: number): void => {
    for (const node of nodes) {
      if (excludedIds.has(node.menuId)) {
        continue;
      }
      const disabled = node.menuType === 'BUTTON';
      const disabledReason = disabled ? '按钮不可包含子节点' : '';
      const prefix = depth === 0 ? '' : '　'.repeat(depth);
      options.push({
        menuId: node.menuId,
        menuName: node.menuName,
        menuType: node.menuType,
        depth,
        label: `${prefix}${node.menuName}`,
        isRoot: false,
        disabled,
        disabledReason,
      });
      visit(node.children, depth + 1);
    }
  };
  visit(tree, 0);
  return options;
}

/**
 * 根据所选上级类型返回允许新增的子节点类型：根级或目录下可选目录/菜单，菜单下只可选按钮。
 */
export function allowedMenuTypes(parentOption: MenuParentOption | undefined): MenuType[] {
  if (!parentOption || parentOption.disabled) {
    return [];
  }
  if (parentOption.isRoot || parentOption.menuType === 'DIRECTORY') {
    return [...ALL_TYPES];
  }
  if (parentOption.menuType === 'MENU') {
    return ['BUTTON'];
  }
  return [];
}

export function validateMenuForm(
  values: MenuFormValues,
  parentOptions?: MenuParentOption[],
): MenuFormErrors {
  const errors: MenuFormErrors = {};
  const parentId = values.parentId.trim();
  if (!parentId) {
    errors.parentId = '请选择上级节点。';
  }
  const menuName = values.menuName.trim();
  if (!menuName) {
    errors.menuName = '请输入节点名称。';
  } else if (menuName.length > MAX_MENU_NAME_LENGTH) {
    errors.menuName = '节点名称不能超过 64 个字符。';
  }
  const permissionCode = values.permissionCode.trim();
  if (values.menuType === 'DIRECTORY') {
    if (permissionCode.length > 0) {
      errors.permissionCode = '目录不得设置权限标识。';
    }
  } else if (!permissionCode) {
    errors.permissionCode = '请输入权限标识。';
  } else if (permissionCode.length > MAX_PERMISSION_CODE_LENGTH) {
    errors.permissionCode = '权限标识不能超过 100 个字符。';
  }
  if (!POSITIVE_INTEGER_PATTERN.test(values.displayOrder.trim())) {
    errors.displayOrder = '显示顺序必须为正整数。';
  }
  if (values.enableStatus !== 'ENABLED' && values.enableStatus !== 'DISABLED') {
    errors.enableStatus = '请选择节点状态。';
  }
  validateHierarchy(values, parentId, parentOptions, errors);
  return errors;
}

function validateHierarchy(
  values: MenuFormValues,
  parentId: string,
  parentOptions: MenuParentOption[] | undefined,
  errors: MenuFormErrors,
): void {
  if (!parentOptions || !parentId) {
    return;
  }
  const parent = parentOptions.find((option) => option.menuId === parentId);
  if (!parent) {
    return;
  }
  if (parent.menuType === 'BUTTON') {
    errors.parentId = '按钮不可包含子节点。';
    return;
  }
  if (parent.disabled) {
    errors.parentId = `${parent.disabledReason}。`;
    return;
  }
  if (values.menuType === 'BUTTON') {
    if (parent.isRoot || parent.menuType !== 'MENU') {
      errors.parentId = '按钮的上级必须为菜单。';
    }
    return;
  }
  if (!parent.isRoot && parent.menuType !== 'DIRECTORY') {
    errors.menuType = '节点类型与上级层级不匹配，请调整上级或类型。';
  }
}

export function toCreateRequest(values: MenuFormValues): CreateMenuRequest {
  const trimmedPermission = values.permissionCode.trim();
  return {
    parentId: values.parentId,
    menuName: values.menuName.trim(),
    menuType: values.menuType,
    permissionCode: values.menuType === 'DIRECTORY' || trimmedPermission === '' ? null : trimmedPermission,
    displayOrder: Number(values.displayOrder.trim()),
    enableStatus: values.enableStatus,
  };
}

export function toUpdateRequest(values: MenuFormValues, target: MenuTreeNode): UpdateMenuRequest {
  const trimmedPermission = values.permissionCode.trim();
  return {
    parentId: values.parentId,
    menuName: values.menuName.trim(),
    menuType: target.menuType,
    permissionCode: target.menuType === 'DIRECTORY' || trimmedPermission === '' ? null : trimmedPermission,
    displayOrder: Number(values.displayOrder.trim()),
    enableStatus: target.enableStatus,
    version: target.version,
  };
}

export function mapMenuLoadError(errorCode: number | null): string {
  if (errorCode === 100003) {
    return MENU_FORBIDDEN_MESSAGE;
  }
  return MENU_LOAD_FAILED_MESSAGE;
}

export function mapMenuWriteError(
  errorCode: number | null,
  options: MenuWriteErrorOptions = {},
): string {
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
      return resolveMenuFieldError(errorCode).message;
  }
}

export function resolveMenuFieldError(errorCode: number | null): MenuFieldErrorInfo {
  switch (errorCode) {
    case 140001:
      return { field: 'permissionCode', message: '请输入权限标识。' };
    case 140002:
      return { field: 'permissionCode', message: '权限标识已存在，请更换。' };
    case 140003:
      return { field: 'menuName', message: '同级名称已存在，请更换。' };
    case 140004:
      return { field: 'displayOrder', message: '显示顺序必须为正整数。' };
    case 140005:
      return { field: 'parentId', message: '上级节点不存在，请重新选择。' };
    case 140006:
      return { field: 'parentId', message: '按钮的上级必须为菜单。' };
    case 140007:
      return { field: 'menuType', message: '节点类型与上级层级不匹配，请调整上级或类型。' };
    case 140008:
      return { field: 'menuType', message: '节点类型不可修改。' };
    case 140009:
      return { field: 'parentId', message: '不可移动到自身或下级节点。' };
    case 140010:
      return { message: '存在子节点，不可删除。' };
    case 140011:
      return { message: '按钮不可包含子节点。' };
    case 140012:
      return { field: 'permissionCode', message: '目录不得设置权限标识。' };
    default:
      return { message: '菜单操作失败，请稍后重试。' };
  }
}

export function flattenVisibleTree(
  tree: MenuTreeNode[],
  expandedIds: Set<string> | string[],
): MenuTreeRow[] {
  const expandedSet = expandedIds instanceof Set ? expandedIds : new Set(expandedIds);
  const rows: MenuTreeRow[] = [];
  const visit = (nodes: MenuTreeNode[], depth: number, ancestorEnabled: boolean): void => {
    for (const node of nodes) {
      const hasChildren = node.children.length > 0;
      const expanded = hasChildren && expandedSet.has(node.menuId);
      const status = resolveNodeStatus(node, ancestorEnabled);
      rows.push({
        node,
        depth,
        hasChildren,
        hasOriginalChildren: hasChildren,
        expanded,
        effective: status.effective,
        statusKind: status.statusKind,
        statusLabel: status.statusLabel,
      });
      if (expanded) {
        visit(node.children, depth + 1, status.effective);
      }
    }
  };
  visit(tree, 0, true);
  return rows;
}
