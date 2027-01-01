import type { CreateDeptRequest, DeptTreeNode, UpdateDeptRequest } from '@/api/dept';

export type DeptFormMode = 'create' | 'edit';

export interface DeptFormValues {
  parentId: string;
  deptName: string;
  displayOrder: string;
  remark: string;
}

export interface DeptFormErrors {
  parentId?: string;
  deptName?: string;
  displayOrder?: string;
  remark?: string;
}

export type DeptField = 'parentId' | 'deptName' | 'displayOrder' | 'remark';

export interface DeptParentOption {
  deptId: string;
  deptName: string;
  depth: number;
  label: string;
}

export interface DeptTreeRow {
  node: DeptTreeNode;
  depth: number;
  hasChildren: boolean;
  expanded: boolean;
}

export interface DeptFieldErrorInfo {
  field?: DeptField;
  message: string;
}

export interface DeptWriteErrorOptions {
  hasVersion?: boolean;
  isDelete?: boolean;
}

export const DEPT_SORT_DESCRIPTION = '排序：同级按显示顺序升序，其次按创建时间升序';
export const DEPT_FORBIDDEN_MESSAGE =
  '无权限访问。当前账号缺少部门管理查询权限（sys:dept:list）。';
export const DEPT_LOAD_FAILED_MESSAGE = '部门树加载失败。请检查网络连接后重试。';
export const DEPT_REPLAY_MESSAGE = '该请求已处理（重放响应），未重复执行操作。';
const NETWORK_ERROR_MESSAGE = '网络异常，未能完成请求。请检查网络后重试。';

const MAX_DEPT_NAME_LENGTH = 64;
const MAX_REMARK_LENGTH = 500;
const POSITIVE_INTEGER_PATTERN = /^[1-9][0-9]*$/;

/**
 * 将接口时间统一按 UTC+8 展示为 YYYY-MM-DD HH:mm:ss，空值显示「—」，非法值原样返回。
 */
export function formatDeptDateTime(value: string): string {
  if (!value) {
    return '—';
  }
  const timestamp = Date.parse(value);
  if (Number.isNaN(timestamp)) {
    return value;
  }
  const shifted = new Date(timestamp + 8 * 60 * 60 * 1000);
  return shifted.toISOString().slice(0, 19).replace('T', ' ');
}

/**
 * 校验部门表单（可脱离组件运行）：必填、长度与正整数显示顺序。
 */
export function validateDeptForm(values: DeptFormValues): DeptFormErrors {
  const errors: DeptFormErrors = {};
  if (!values.parentId.trim()) {
    errors.parentId = '请选择上级部门。';
  }
  if (!values.deptName.trim()) {
    errors.deptName = '请输入部门名称。';
  } else if (values.deptName.trim().length > MAX_DEPT_NAME_LENGTH) {
    errors.deptName = '部门名称不能超过 64 个字符。';
  }
  const orderText = values.displayOrder.trim();
  if (!POSITIVE_INTEGER_PATTERN.test(orderText)) {
    errors.displayOrder = '显示顺序必须为正整数。';
  }
  if (values.remark.length > MAX_REMARK_LENGTH) {
    errors.remark = '备注不能超过 500 个字符。';
  }
  return errors;
}

export function toCreateRequest(values: DeptFormValues): CreateDeptRequest {
  return {
    parentId: values.parentId,
    deptName: values.deptName.trim(),
    displayOrder: Number(values.displayOrder.trim()),
    remark: values.remark.trim(),
  };
}

export function toUpdateRequest(values: DeptFormValues, version: number): UpdateDeptRequest {
  return {
    ...toCreateRequest(values),
    version,
  };
}

export function mapDeptLoadError(errorCode: number | null): string {
  if (errorCode === 100003) {
    return DEPT_FORBIDDEN_MESSAGE;
  }
  return DEPT_LOAD_FAILED_MESSAGE;
}

export function mapDeptWriteError(
  errorCode: number | null,
  options: DeptWriteErrorOptions = {},
): string {
  switch (errorCode) {
    case 100002:
      return '登录状态已失效，请重新登录。';
    case 100003:
      return '无权限执行该操作。';
    case 100004:
      return '目标资源不存在或已被删除，请刷新列表后重试。';
    case 100005:
      if (options.isDelete) {
        return '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试。';
      }
      if (options.hasVersion) {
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
    case 150004:
      return '根部门不可删除。';
    case 150005:
      return '根部门不可调整上级。';
    case 150006:
      return '存在下级部门，不可删除。';
    case 150007:
      return '存在关联用户，不可删除。';
    case 150008:
      return '被角色数据范围引用，不可删除。';
    case 150009:
      return '不可移动到自身或下级部门。';
    case 100001:
      return '请求参数不合法，请检查输入后重试。';
    case 110006:
      return '密码已过期，请先修改密码。';
    case 110007:
      return '须先修改密码后再继续操作。';
    default:
      return '部门操作失败，请稍后重试。';
  }
}

export function resolveDeptFieldError(errorCode: number | null): DeptFieldErrorInfo {
  switch (errorCode) {
    case 150001:
      return { field: 'deptName', message: '同级部门名称已存在，请更换。' };
    case 150002:
      return { field: 'parentId', message: '上级部门不存在，请重新选择。' };
    case 150003:
      return { field: 'displayOrder', message: '显示顺序必须为正整数。' };
    case 150005:
      return { field: 'parentId', message: '根部门不可调整上级。' };
    case 150009:
      return { field: 'parentId', message: '不可移动到自身或下级部门。' };
    default:
      return { message: mapDeptWriteError(errorCode) };
  }
}

/**
 * 本地搜索过滤部门树并保留祖先路径；父节点命中时保留其完整子树。
 */
export function filterDeptTree(tree: DeptTreeNode[], keyword: string): DeptTreeNode[] {
  const query = keyword.trim().toLowerCase();
  if (!query) {
    return tree;
  }
  const result: DeptTreeNode[] = [];
  for (const node of tree) {
    const filtered = filterNode(node, query);
    if (filtered) {
      result.push(filtered);
    }
  }
  return result;
}

function filterNode(node: DeptTreeNode, query: string): DeptTreeNode | null {
  if (node.deptName.toLowerCase().includes(query)) {
    return node;
  }
  const children = node.children
    .map((child) => filterNode(child, query))
    .filter((child): child is DeptTreeNode => child !== null);
  if (children.length === 0) {
    return null;
  }
  return { ...node, children };
}

export function collectDeptCount(tree: DeptTreeNode[]): number {
  let count = 0;
  for (const node of tree) {
    count += 1 + collectDeptCount(node.children);
  }
  return count;
}

export function collectParentIds(tree: DeptTreeNode[]): string[] {
  const ids: string[] = [];
  for (const node of tree) {
    if (node.children.length > 0) {
      ids.push(node.deptId);
      ids.push(...collectParentIds(node.children));
    }
  }
  return ids;
}

export function findDeptById(tree: DeptTreeNode[], deptId: string): DeptTreeNode | null {
  for (const node of tree) {
    if (node.deptId === deptId) {
      return node;
    }
    const found = findDeptById(node.children, deptId);
    if (found) {
      return found;
    }
  }
  return null;
}

/**
 * 返回目标部门的全部祖先标识（从顶层到直属上级），未找到返回空数组。
 */
export function collectAncestorIds(tree: DeptTreeNode[], deptId: string): string[] {
  const path: string[] = [];
  if (findPath(tree, deptId, path)) {
    path.pop();
    return path;
  }
  return [];
}

function findPath(tree: DeptTreeNode[], deptId: string, path: string[]): boolean {
  for (const node of tree) {
    path.push(node.deptId);
    if (node.deptId === deptId) {
      return true;
    }
    if (findPath(node.children, deptId, path)) {
      return true;
    }
    path.pop();
  }
  return false;
}

/**
 * 收集节点自身与全部下级部门标识（含自身）。
 */
export function collectSubtreeIds(node: DeptTreeNode): string[] {
  const ids = [node.deptId];
  for (const child of node.children) {
    ids.push(...collectSubtreeIds(child));
  }
  return ids;
}

export function buildParentOptions(
  tree: DeptTreeNode[],
  excludedIds: Set<string> = new Set(),
): DeptParentOption[] {
  const options: DeptParentOption[] = [];
  const visit = (nodes: DeptTreeNode[], depth: number): void => {
    for (const node of nodes) {
      if (excludedIds.has(node.deptId)) {
        continue;
      }
      options.push({
        deptId: node.deptId,
        deptName: node.deptName,
        depth,
        label: `${'　'.repeat(depth)}${node.deptName}`,
      });
      visit(node.children, depth + 1);
    }
  };
  visit(tree, 0);
  return options;
}

export function flattenVisibleTree(
  tree: DeptTreeNode[],
  expandedIds: Set<string> | string[],
): DeptTreeRow[] {
  const expandedSet = expandedIds instanceof Set ? expandedIds : new Set(expandedIds);
  const rows: DeptTreeRow[] = [];
  const visit = (nodes: DeptTreeNode[], depth: number): void => {
    for (const node of nodes) {
      const hasChildren = node.children.length > 0;
      const expanded = hasChildren && expandedSet.has(node.deptId);
      rows.push({ node, depth, hasChildren, expanded });
      if (expanded) {
        visit(node.children, depth + 1);
      }
    }
  };
  visit(tree, 0);
  return rows;
}
