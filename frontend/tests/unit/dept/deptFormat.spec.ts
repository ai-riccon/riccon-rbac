import { describe, expect, it } from 'vitest';

import type { DeptTreeNode } from '@/api/dept';
import {
  buildParentOptions,
  collectAncestorIds,
  collectDeptCount,
  collectParentIds,
  collectSubtreeIds,
  filterDeptTree,
  findDeptById,
  flattenVisibleTree,
  formatDeptDateTime,
  mapDeptLoadError,
  mapDeptWriteError,
  resolveDeptFieldError,
  toCreateRequest,
  toUpdateRequest,
  validateDeptForm,
} from '@/views/dept/deptFormat';

function node(
  deptId: string,
  parentId: string,
  deptName: string,
  displayOrder: number,
  children: DeptTreeNode[] = [],
  isRoot = false,
): DeptTreeNode {
  return {
    deptId,
    parentId,
    deptName,
    displayOrder,
    remark: '',
    isRoot,
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children,
  };
}

const TREE: DeptTreeNode[] = [
  node('1', '0', '根部门', 1, [
    node('2', '1', '部门A', 1, [node('4', '2', '部门A1', 1)]),
    node('3', '1', '部门B', 2),
  ], true),
];

describe('部门格式化与树工具', () => {
  it('时间按 UTC+8 显示为 YYYY-MM-DD HH:mm:ss，空值显示破折号', () => {
    expect(formatDeptDateTime('2027-01-01T10:00:00+08:00')).toBe('2027-01-01 10:00:00');
    expect(formatDeptDateTime('2026-12-31T16:30:05Z')).toBe('2027-01-01 00:30:05');
    expect(formatDeptDateTime('')).toBe('—');
    expect(formatDeptDateTime('invalid-time')).toBe('invalid-time');
  });

  it('表单校验覆盖必填、长度、正整数与有效输入分支', () => {
    expect(validateDeptForm({ parentId: '', deptName: ' ', displayOrder: '', remark: '' })).toEqual({
      parentId: '请选择上级部门。',
      deptName: '请输入部门名称。',
      displayOrder: '显示顺序必须为正整数。',
    });
    expect(validateDeptForm({
      parentId: '1',
      deptName: '部'.repeat(65),
      displayOrder: 'abc',
      remark: '备'.repeat(501),
    })).toEqual({
      deptName: '部门名称不能超过 64 个字符。',
      displayOrder: '显示顺序必须为正整数。',
      remark: '备注不能超过 500 个字符。',
    });
    expect(validateDeptForm({ parentId: '1', deptName: '部门A', displayOrder: '0', remark: '' })).toEqual({
      displayOrder: '显示顺序必须为正整数。',
    });
    expect(validateDeptForm({ parentId: '1', deptName: '部门A', displayOrder: '-1', remark: '' })).toEqual({
      displayOrder: '显示顺序必须为正整数。',
    });
    expect(validateDeptForm({ parentId: '1', deptName: '部门A', displayOrder: '1.5', remark: '' })).toEqual({
      displayOrder: '显示顺序必须为正整数。',
    });
    expect(validateDeptForm({ parentId: '1', deptName: ' 部门A ', displayOrder: '2', remark: '备注' })).toEqual({});
  });

  it('表单值转换为 camelCase 请求并携带 version', () => {
    const values = { parentId: '1', deptName: ' 部门A ', displayOrder: '2', remark: ' 备注 ' };
    expect(toCreateRequest(values)).toEqual({
      parentId: '1',
      deptName: '部门A',
      displayOrder: 2,
      remark: '备注',
    });
    expect(toUpdateRequest(values, 3)).toEqual({
      parentId: '1',
      deptName: '部门A',
      displayOrder: 2,
      remark: '备注',
      version: 3,
    });
  });

  it('加载与写入错误码映射为约定的持久提示与字段提示', () => {
    expect(mapDeptLoadError(100003)).toBe('无权限访问。当前账号缺少部门管理查询权限（sys:dept:list）。');
    expect(mapDeptLoadError(100500)).toBe('部门树加载失败。请检查网络连接后重试。');
    expect(mapDeptWriteError(100003)).toBe('无权限执行该操作。');
    expect(mapDeptWriteError(100002)).toBe('登录状态已失效，请重新登录。');
    expect(mapDeptWriteError(100004)).toBe('目标资源不存在或已被删除，请刷新列表后重试。');
    expect(mapDeptWriteError(110006)).toBe('密码已过期，请先修改密码。');
    expect(mapDeptWriteError(110007)).toBe('须先修改密码后再继续操作。');
    expect(mapDeptWriteError(100005, { hasVersion: true })).toBe(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。',
    );
    expect(mapDeptWriteError(100005, { isDelete: true })).toBe(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试。',
    );
    expect(mapDeptWriteError(100005)).toBe(
      '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。',
    );
    expect(mapDeptWriteError(100006)).toBe('请求参数与上次提交不一致，请关闭后重新操作。');
    expect(mapDeptWriteError(100007)).toBe('系统繁忙，请稍后重试。');
    expect(mapDeptWriteError(100500)).toBe('服务暂时不可用，请稍后重试；若持续出现请联系管理员。');
    expect(mapDeptWriteError(-1)).toBe('网络异常，未能完成请求。请检查网络后重试。');
    expect(mapDeptWriteError(150004)).toBe('根部门不可删除。');
    expect(mapDeptWriteError(150005)).toBe('根部门不可调整上级。');
    expect(mapDeptWriteError(150006)).toBe('存在下级部门，不可删除。');
    expect(mapDeptWriteError(150007)).toBe('存在关联用户，不可删除。');
    expect(mapDeptWriteError(150008)).toBe('被角色数据范围引用，不可删除。');
    expect(mapDeptWriteError(150009)).toBe('不可移动到自身或下级部门。');
    expect(mapDeptWriteError(100001)).toBe('请求参数不合法，请检查输入后重试。');
    expect(mapDeptWriteError(999999)).toBe('部门操作失败，请稍后重试。');
    expect(resolveDeptFieldError(150001)).toEqual({
      field: 'deptName',
      message: '同级部门名称已存在，请更换。',
    });
    expect(resolveDeptFieldError(150002)).toEqual({
      field: 'parentId',
      message: '上级部门不存在，请重新选择。',
    });
    expect(resolveDeptFieldError(150003)).toEqual({
      field: 'displayOrder',
      message: '显示顺序必须为正整数。',
    });
    expect(resolveDeptFieldError(150005)).toEqual({
      field: 'parentId',
      message: '根部门不可调整上级。',
    });
    expect(resolveDeptFieldError(150009)).toEqual({
      field: 'parentId',
      message: '不可移动到自身或下级部门。',
    });
    expect(resolveDeptFieldError(150007)).toEqual({ message: '存在关联用户，不可删除。' });
    expect(resolveDeptFieldError(100001)).toEqual({ message: '请求参数不合法，请检查输入后重试。' });
    expect(resolveDeptFieldError(100004)).toEqual({
      message: '目标资源不存在或已被删除，请刷新列表后重试。',
    });
  });

  it('本地搜索过滤保留祖先路径且不破坏原始树', () => {
    expect(filterDeptTree(TREE, '')).toBe(TREE);
    const filtered = filterDeptTree(TREE, '部门B');
    expect(filtered).toHaveLength(1);
    expect(filtered[0].deptId).toBe('1');
    expect(filtered[0].children.map((item) => item.deptId)).toEqual(['3']);
    const ancestorMatched = filterDeptTree(TREE, '部门A');
    expect(ancestorMatched[0].deptId).toBe('1');
    expect(ancestorMatched[0].children).toHaveLength(1);
    expect(ancestorMatched[0].children[0].deptId).toBe('2');
    expect(ancestorMatched[0].children[0].children[0].deptId).toBe('4');
    expect(filterDeptTree(TREE, '不存在')).toEqual([]);
    expect(TREE[0].children).toHaveLength(2);
  });

  it('树查询与展平工具返回正确深度、父子链、子树与父级选项', () => {
    expect(collectDeptCount(TREE)).toBe(4);
    expect(collectParentIds(TREE)).toEqual(['1', '2']);
    expect(findDeptById(TREE, '1')?.deptName).toBe('根部门');
    expect(findDeptById(TREE, '4')?.deptName).toBe('部门A1');
    expect(findDeptById(TREE, '999')).toBeNull();
    expect(collectAncestorIds(TREE, '4')).toEqual(['1', '2']);
    expect(collectAncestorIds(TREE, '1')).toEqual([]);
    expect(collectAncestorIds(TREE, '999')).toEqual([]);
    expect(collectSubtreeIds(TREE[0].children[0])).toEqual(['2', '4']);
    expect(collectSubtreeIds(TREE[0].children[1])).toEqual(['3']);
    expect(buildParentOptions(TREE).map((item) => [item.deptId, item.depth])).toEqual([
      ['1', 0],
      ['2', 1],
      ['4', 2],
      ['3', 1],
    ]);
    expect(buildParentOptions(TREE, new Set(['2', '4'])).map((item) => item.deptId)).toEqual(['1', '3']);

    const expandedAll = flattenVisibleTree(TREE, new Set(['1', '2']));
    expect(expandedAll.map((row) => [row.node.deptId, row.depth, row.hasChildren, row.expanded])).toEqual([
      ['1', 0, true, true],
      ['2', 1, true, true],
      ['4', 2, false, false],
      ['3', 1, false, false],
    ]);
    const collapsedRoot = flattenVisibleTree(TREE, new Set<string>());
    expect(collapsedRoot).toHaveLength(1);
    expect(collapsedRoot[0]).toMatchObject({ depth: 0, hasChildren: true, expanded: false });
  });
});
