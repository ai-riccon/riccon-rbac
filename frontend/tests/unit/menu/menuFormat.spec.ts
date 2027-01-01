import { describe, expect, it } from 'vitest';

import type { MenuTreeNode } from '@/api/menu';
import {
  MENU_FORBIDDEN_MESSAGE,
  MENU_LOAD_FAILED_MESSAGE,
  MENU_REPLAY_MESSAGE,
  MENU_SORT_DESCRIPTION,
  allowedMenuTypes,
  buildParentOptions,
  collectAncestorIds,
  collectMenuCount,
  collectParentIds,
  collectSubtreeIds,
  filterMenuTree,
  findMenuById,
  flattenVisibleTree,
  mapMenuLoadError,
  mapMenuWriteError,
  menuTypeLabel,
  resolveMenuFieldError,
  resolveNodeStatus,
  toCreateRequest,
  toUpdateRequest,
  validateMenuForm,
  type MenuFormValues,
} from '@/views/menu/menuFormat';

function node(overrides: Partial<MenuTreeNode> = {}): MenuTreeNode {
  return {
    menuId: '2',
    parentId: '1',
    menuName: '菜单管理',
    menuType: 'MENU',
    permissionCode: 'sys:menu',
    displayOrder: 1,
    enableStatus: 'ENABLED',
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children: [],
    ...overrides,
  };
}

function sampleTree(): MenuTreeNode[] {
  return [
    node({
      menuId: '1',
      parentId: '0',
      menuName: '系统管理',
      menuType: 'DIRECTORY',
      permissionCode: null,
      children: [
        node({
          menuId: '2',
          parentId: '1',
          menuName: '菜单管理',
          permissionCode: 'sys:menu',
          children: [
            node({
              menuId: '4',
              parentId: '2',
              menuName: '新增菜单',
              menuType: 'BUTTON',
              permissionCode: 'sys:menu:create',
            }),
          ],
        }),
        node({
          menuId: '3',
          parentId: '1',
          menuName: '角色管理',
          permissionCode: 'sys:role',
          displayOrder: 2,
          enableStatus: 'DISABLED',
          children: [
            node({
              menuId: '6',
              parentId: '3',
              menuName: '新增角色',
              menuType: 'BUTTON',
              permissionCode: 'sys:role:create',
            }),
          ],
        }),
      ],
    }),
  ];
}

function form(overrides: Partial<MenuFormValues> = {}): MenuFormValues {
  return {
    parentId: '0',
    menuType: 'MENU',
    menuName: '新菜单',
    permissionCode: 'sys:new:menu',
    displayOrder: '1',
    enableStatus: 'ENABLED',
    ...overrides,
  };
}

describe('P05 菜单格式化与校验工具', () => {
  it('提供排序说明、重放与加载/无权限文案常量', () => {
    expect(MENU_SORT_DESCRIPTION).toBe('排序：同级按显示顺序升序，其次按创建时间升序');
    expect(MENU_FORBIDDEN_MESSAGE).toBe('无权限访问。当前账号缺少菜单管理查询权限（sys:menu:list）。');
    expect(MENU_LOAD_FAILED_MESSAGE).toBe('菜单树加载失败。请检查网络或稍后重试。');
    expect(MENU_REPLAY_MESSAGE).toBe('该请求已处理（重放响应），未重复执行操作。');
    expect(mapMenuLoadError(100003)).toBe(MENU_FORBIDDEN_MESSAGE);
    expect(mapMenuLoadError(100500)).toBe(MENU_LOAD_FAILED_MESSAGE);
  });

  it('映射菜单类型、启用状态与生效状态标签', () => {
    expect(menuTypeLabel('DIRECTORY')).toBe('目录');
    expect(menuTypeLabel('MENU')).toBe('菜单');
    expect(menuTypeLabel('BUTTON')).toBe('按钮');
    expect(resolveNodeStatus(node({ enableStatus: 'ENABLED' }), true)).toEqual({
      effective: true,
      statusKind: 'enabled',
      statusLabel: '启用',
    });
    expect(resolveNodeStatus(node({ enableStatus: 'DISABLED' }), true)).toEqual({
      effective: false,
      statusKind: 'disabled',
      statusLabel: '停用（不生效）',
    });
    expect(resolveNodeStatus(node({ enableStatus: 'ENABLED' }), false)).toEqual({
      effective: false,
      statusKind: 'inherited_disabled',
      statusLabel: '自身启用 · 上级停用（不生效）',
    });
  });

  it('本地筛选按名称或权限标识匹配并保留祖先路径，父节点命中保留完整子树', () => {
    const tree = sampleTree();
    const byCode = filterMenuTree(tree, 'sys:menu:create', 'ALL', 'ALL');
    expect(byCode).toHaveLength(1);
    expect(byCode[0].menuName).toBe('系统管理');
    expect(byCode[0].children.map((child) => child.menuName)).toEqual(['菜单管理']);
    expect(byCode[0].children[0].children.map((child) => child.menuName)).toEqual(['新增菜单']);

    const byName = filterMenuTree(tree, '系统', 'ALL', 'ALL');
    expect(byName[0].children.map((child) => child.menuName)).toEqual(['菜单管理', '角色管理']);

    expect(filterMenuTree(tree, '不存在', 'ALL', 'ALL')).toEqual([]);
  });

  it('类型与有效状态筛选保留祖先路径并支持组合条件', () => {
    const tree = sampleTree();
    const buttons = filterMenuTree(tree, '', 'BUTTON', 'ALL');
    expect(buttons[0].children[0].children.map((item) => item.menuName)).toEqual(['新增菜单']);
    expect(buttons[0].children.map((item) => item.menuName)).toEqual(['菜单管理', '角色管理']);

    const disabled = filterMenuTree(tree, '', 'ALL', 'DISABLED');
    expect(disabled[0].children.map((item) => item.menuName)).toEqual(['角色管理']);
    expect(disabled[0].children[0].children.map((item) => item.menuName)).toEqual(['新增角色']);
    const enabled = filterMenuTree(tree, '', 'ALL', 'ENABLED');
    expect(enabled[0].children[0].menuName).toBe('菜单管理');
    expect(enabled[0].children.some((item) => item.menuName === '角色管理')).toBe(false);
  });

  it('扁平化树时计算继承有效状态与展开行', () => {
    const rows = flattenVisibleTree(sampleTree(), new Set(['1', '2', '3']));
    expect(rows.map((row) => [row.node.menuName, row.depth, row.effective, row.statusLabel])).toEqual([
      ['系统管理', 0, true, '启用'],
      ['菜单管理', 1, true, '启用'],
      ['新增菜单', 2, true, '启用'],
      ['角色管理', 1, false, '停用（不生效）'],
      ['新增角色', 2, false, '自身启用 · 上级停用（不生效）'],
    ]);
    expect(rows[0].hasOriginalChildren).toBe(true);
    expect(flattenVisibleTree(sampleTree(), [])).toHaveLength(1);
  });

  it('提供树统计、查找、祖先路径、子树与父节点候选禁用原因', () => {
    const tree = sampleTree();
    expect(collectMenuCount(tree)).toBe(5);
    expect(collectParentIds(tree)).toEqual(['1', '2', '3']);
    expect(findMenuById(tree, '4')?.menuName).toBe('新增菜单');
    expect(findMenuById(tree, '999')).toBeNull();
    expect(collectAncestorIds(tree, '4')).toEqual(['1', '2']);
    expect(collectAncestorIds(tree, '999')).toEqual([]);
    expect(collectSubtreeIds(tree[0].children[0])).toEqual(['2', '4']);

    const options = buildParentOptions(tree, new Set(['2', '4']));
    expect(options[0]).toMatchObject({ menuId: '0', isRoot: true, disabled: false, label: '根级（无上级）' });
    expect(options.find((option) => option.menuId === '2')).toBeUndefined();
    expect(options.find((option) => option.menuId === '4')).toBeUndefined();
    expect(options.map((option) => option.menuId)).toEqual(['0', '1', '3', '6']);
    const createOptions = buildParentOptions(tree);
    expect(createOptions.find((option) => option.menuId === '4')).toMatchObject({
      disabled: true,
      disabledReason: '按钮不可包含子节点',
    });
    expect(allowedMenuTypes({ menuId: '0', isRoot: true, menuType: 'DIRECTORY' } as never))
      .toEqual(['DIRECTORY', 'MENU']);
    expect(allowedMenuTypes({ menuId: '2', isRoot: false, menuType: 'MENU' } as never))
      .toEqual(['BUTTON']);
    expect(allowedMenuTypes({ menuId: '4', isRoot: false, menuType: 'BUTTON', disabled: true } as never))
      .toEqual([]);
  });

  it('校验表单必填、长度、目录权限标识与正整数顺序', () => {
    expect(validateMenuForm(form())).toEqual({});
    const errors = validateMenuForm({
      parentId: '',
      menuType: 'MENU',
      menuName: ' ',
      permissionCode: ' ',
      displayOrder: '0',
      enableStatus: 'ENABLED',
    });
    expect(errors).toEqual({
      parentId: '请选择上级节点。',
      menuName: '请输入节点名称。',
      permissionCode: '请输入权限标识。',
      displayOrder: '显示顺序必须为正整数。',
    });
    expect(validateMenuForm(form({ menuType: 'DIRECTORY', permissionCode: 'sys:dir' })).permissionCode)
      .toBe('目录不得设置权限标识。');
    expect(validateMenuForm(form({ menuName: '名'.repeat(65) })).menuName).toBe('节点名称不能超过 64 个字符。');
    expect(validateMenuForm(form({ permissionCode: 'c'.repeat(101) })).permissionCode)
      .toBe('权限标识不能超过 100 个字符。');
    expect(validateMenuForm(form({ displayOrder: '-1' })).displayOrder).toBe('显示顺序必须为正整数。');
  });

  it('结合上级候选校验层级约束', () => {
    const options = buildParentOptions(sampleTree());
    expect(validateMenuForm(form({ parentId: '1', menuType: 'MENU' }), options)).toEqual({});
    expect(validateMenuForm(form({ parentId: '1', menuType: 'BUTTON' }), options).parentId)
      .toBe('按钮的上级必须为菜单。');
    expect(validateMenuForm(form({ parentId: '2', menuType: 'MENU', permissionCode: 'sys:x' }), options).menuType)
      .toBe('节点类型与上级层级不匹配，请调整上级或类型。');
    expect(validateMenuForm(form({ parentId: '4', menuType: 'BUTTON' }), options).parentId)
      .toBe('按钮不可包含子节点。');
  });

  it('转换为创建/编辑请求时目录权限标识置空并保留原类型状态版本', () => {
    expect(toCreateRequest(form({ menuType: 'DIRECTORY', permissionCode: 'ignored', menuName: ' 目录 ' }))).toEqual({
      parentId: '0',
      menuName: '目录',
      menuType: 'DIRECTORY',
      permissionCode: null,
      displayOrder: 1,
      enableStatus: 'ENABLED',
    });
    const target = node({ menuId: '2', menuType: 'MENU', permissionCode: 'sys:menu', version: 3, enableStatus: 'DISABLED' });
    expect(toUpdateRequest(form({
      parentId: '1',
      menuType: 'BUTTON',
      menuName: ' 菜单改 ',
      permissionCode: ' sys:menu:new ',
      displayOrder: '5',
      enableStatus: 'ENABLED',
    }), target)).toEqual({
      parentId: '1',
      menuName: '菜单改',
      menuType: 'MENU',
      permissionCode: 'sys:menu:new',
      displayOrder: 5,
      enableStatus: 'DISABLED',
      version: 3,
    });
  });

  it('映射全部菜单错误码为字段与提示文案', () => {
    expect(resolveMenuFieldError(140001)).toEqual({ field: 'permissionCode', message: '请输入权限标识。' });
    expect(resolveMenuFieldError(140002)).toEqual({ field: 'permissionCode', message: '权限标识已存在，请更换。' });
    expect(resolveMenuFieldError(140003)).toEqual({ field: 'menuName', message: '同级名称已存在，请更换。' });
    expect(resolveMenuFieldError(140004)).toEqual({ field: 'displayOrder', message: '显示顺序必须为正整数。' });
    expect(resolveMenuFieldError(140005)).toEqual({ field: 'parentId', message: '上级节点不存在，请重新选择。' });
    expect(resolveMenuFieldError(140006)).toEqual({ field: 'parentId', message: '按钮的上级必须为菜单。' });
    expect(resolveMenuFieldError(140007)).toEqual({
      field: 'menuType',
      message: '节点类型与上级层级不匹配，请调整上级或类型。',
    });
    expect(resolveMenuFieldError(140008)).toEqual({ field: 'menuType', message: '节点类型不可修改。' });
    expect(resolveMenuFieldError(140009)).toEqual({ field: 'parentId', message: '不可移动到自身或下级节点。' });
    expect(resolveMenuFieldError(140010)).toEqual({ message: '存在子节点，不可删除。' });
    expect(resolveMenuFieldError(140011)).toEqual({ message: '按钮不可包含子节点。' });
    expect(resolveMenuFieldError(140012)).toEqual({ field: 'permissionCode', message: '目录不得设置权限标识。' });
    expect(mapMenuWriteError(100003)).toBe('无权限执行该操作。');
    expect(mapMenuWriteError(100004)).toBe('目标资源不存在或已被删除，请刷新列表后重试。');
    expect(mapMenuWriteError(100005, { hasVersion: true, hasInput: true })).toBe(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试；你的输入已保留。',
    );
    expect(mapMenuWriteError(100005, { hasVersion: true, hasInput: false })).toBe(
      '数据状态已变化、当前状态不允许该操作或请求正在处理中，本次操作未生效。请刷新数据后重试。',
    );
    expect(mapMenuWriteError(100005)).toBe(
      '请求正在处理或当前状态不允许该操作，本次操作结果未确认。请稍后重试；你的输入已保留。',
    );
    expect(mapMenuWriteError(100006)).toBe('请求参数与上次提交不一致，请关闭后重新操作。');
    expect(mapMenuWriteError(100007)).toBe('系统繁忙，请稍后重试。');
    expect(mapMenuWriteError(100500)).toBe('服务暂时不可用，请稍后重试；若持续出现请联系管理员。');
    expect(mapMenuWriteError(-1)).toBe('网络异常，未能完成请求。请检查网络后重试。');
    expect(mapMenuWriteError(110006)).toBe('密码已过期，请先修改密码。');
    expect(mapMenuWriteError(110007)).toBe('须先修改密码后再继续操作。');
    expect(mapMenuWriteError(999999)).toBe('菜单操作失败，请稍后重试。');
  });
});
