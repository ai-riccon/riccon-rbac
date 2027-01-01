import { describe, expect, it } from 'vitest';

import {
  ROLE_DATA_SCOPE_SUCCESS_MESSAGE,
  ROLE_PERMISSION_SUCCESS_MESSAGE,
  dataScopeDescription,
  dataScopeOptions,
  dataScopeTypeLabel,
  enableStatusLabel,
  mapRoleLoadError,
  mapRoleWriteError,
  resolveRoleFieldError,
  toCreateRoleRequest,
  toUpdateRoleDataScopeRequest,
  validateRoleBasic,
  validateRoleCreate,
} from '@/views/role/roleFormat';

describe('角色页面格式化与校验', () => {
  it('状态与数据范围标签及说明符合文案清单', () => {
    expect(enableStatusLabel('ENABLED')).toBe('启用');
    expect(enableStatusLabel('DISABLED')).toBe('停用');
    expect(dataScopeTypeLabel('ALL')).toBe('全部');
    expect(dataScopeTypeLabel('DEPT_AND_CHILDREN')).toBe('本部门及子部门');
    expect(dataScopeTypeLabel('DEPT')).toBe('本部门');
    expect(dataScopeTypeLabel('SELF')).toBe('仅本人');
    expect(dataScopeTypeLabel('CUSTOM')).toBe('自定义部门');
    expect(dataScopeDescription('SELF')).toBe('仅可访问归属用户为当前用户的数据');
    expect(dataScopeDescription('CUSTOM')).toBe('仅包含所选部门本身，不含其下级部门');
    expect(dataScopeOptions.map((item) => item.value)).toEqual([
      'ALL', 'DEPT_AND_CHILDREN', 'DEPT', 'SELF', 'CUSTOM',
    ]);
    expect(ROLE_PERMISSION_SUCCESS_MESSAGE).toBe('权限项已保存，对关联用户后续访问立即生效。');
    expect(ROLE_DATA_SCOPE_SUCCESS_MESSAGE).toBe('数据范围已保存，对关联用户后续访问立即生效。');
  });

  it('错误码映射字段与持久提示文案', () => {
    expect(resolveRoleFieldError(130001)).toMatchObject({ field: 'roleName', message: '角色名称已存在，请更换。' });
    expect(resolveRoleFieldError(130002)).toMatchObject({ field: 'roleCode', message: '角色编码已存在，请更换。' });
    expect(resolveRoleFieldError(130003)).toMatchObject({ field: 'roleCode', message: '角色编码不可修改。' });
    expect(resolveRoleFieldError(130009).message).toBe('仅可分配生效状态的权限项，请移除无效项后重试。');
    expect(resolveRoleFieldError(130010)).toMatchObject({
      field: 'customDeptIds',
      message: '自定义数据范围至少选择一个部门。',
    });
    expect(mapRoleWriteError(130010)).toBe('自定义数据范围至少选择一个部门。');
    expect(resolveRoleFieldError(130013)).toMatchObject({ field: 'roleName', message: '请输入角色名称。' });
    expect(mapRoleLoadError(100003)).toContain('sys:role:list');
    expect(mapRoleWriteError(100005, { hasVersion: true })).toContain('请刷新数据后重试');
    expect(mapRoleWriteError(100005, { hasVersion: true })).toContain('你的输入已保留');
    expect(mapRoleWriteError(100005, { hasVersion: true, hasInput: false })).not.toContain('你的输入已保留');
    expect(mapRoleWriteError(100005, { hasVersion: false })).toContain('请求正在处理或当前状态不允许该操作');
    expect(mapRoleWriteError(100006)).toBe('请求参数与上次提交不一致，请关闭后重新操作。');
    expect(mapRoleWriteError(130008)).toBe('角色存在关联用户，不可删除。');
  });

  it('基本校验覆盖必填、长度与自定义部门', () => {
    expect(validateRoleBasic({ roleName: ' ', roleCode: 'AUDITOR', enableStatus: 'ENABLED', remark: '' }, 'create'))
      .toEqual({ roleName: '请输入角色名称。' });
    expect(validateRoleBasic({ roleName: '角色', roleCode: '', enableStatus: 'ENABLED', remark: '' }, 'create'))
      .toEqual({ roleCode: '请输入角色编码。' });
    expect(validateRoleCreate({
      roleName: '角色',
      roleCode: 'ROLE',
      enableStatus: 'ENABLED',
      remark: 'x'.repeat(501),
      dataScopeType: 'CUSTOM',
      customDeptIds: [],
    })).toMatchObject({
      remark: '说明不能超过 500 个字符。',
      customDeptIds: '自定义数据范围至少选择一个部门，请勾选部门后再保存。',
    });
    expect(validateRoleCreate({
      roleName: '角色',
      roleCode: 'ROLE',
      enableStatus: 'ENABLED',
      remark: '',
      dataScopeType: 'SELF',
      customDeptIds: [],
    })).toEqual({});
  });

  it('请求构造过滤非 CUSTOM 部门并保留 CUSTOM 去重排序', () => {
    expect(toCreateRoleRequest({
      roleName: ' 运营 ',
      roleCode: ' OPERATOR ',
      enableStatus: 'ENABLED',
      remark: '说明',
      dataScopeType: 'DEPT',
      customDeptIds: ['2', '1'],
      menuIds: ['5', '3', '5'],
    })).toEqual({
      roleName: '运营',
      roleCode: 'OPERATOR',
      enableStatus: 'ENABLED',
      dataScopeType: 'DEPT',
      customDeptIds: [],
      remark: '说明',
      menuIds: ['3', '5'],
    });
    expect(toUpdateRoleDataScopeRequest('CUSTOM', ['3', '1', '3'], 2)).toEqual({
      dataScopeType: 'CUSTOM',
      customDeptIds: ['1', '3'],
      version: 2,
    });
  });
});
