import { mount } from '@vue/test-utils';
import { describe, expect, it } from 'vitest';

import UserFormDrawer from '@/views/user/UserFormDrawer.vue';

const depts = [
  { deptId: '1', deptName: '根部门', depth: 0 },
  { deptId: '4', deptName: '子部门', depth: 1 },
];
const roles = [{ roleId: '2', roleName: '运营', roleCode: 'OP', enableStatus: 'ENABLED', dataScopeType: 'ALL', customDeptIds: [], remark: '', isBuiltin: false, userCount: 0, version: 0 }];
const editUser = {
  userId: '3', loginAccount: 'z***n', realName: '张*', deptId: '1', deptName: '根部门',
  roles: [{ roleId: '2', roleName: '运营' }], enableStatus: 'ENABLED' as const, isInitialAdmin: false,
  version: 2, createTime: '', updateTime: '',
};

describe('P03 用户新增/编辑抽屉', () => {
  it('新增校验必填与两次密码一致后提交合法载荷', async () => {
    const wrapper = mount(UserFormDrawer, {
      props: {
        mode: 'create',
        open: true,
        deptOptions: depts,
        deptState: 'ready',
        roleOptions: roles,
        roleState: 'ready',
      },
    });
    expect(wrapper.text()).toContain('新增用户');
    await wrapper.find('form').trigger('submit');
    expect(wrapper.text()).toContain('请输入登录账号。');
    await wrapper.find('#userLoginAccount').setValue('test_user');
    await wrapper.find('#userRealName').setValue('测试用户');
    await wrapper.find('#userDeptId').setValue('1');
    await wrapper.find('#userInitialPassword').setValue('Abcd1234');
    await wrapper.find('#userConfirmPassword').setValue('Abcd9999');
    await wrapper.find('form').trigger('submit');
    expect(wrapper.text()).toContain('两次输入的初始密码不一致，请重新确认。');
    await wrapper.find('#userConfirmPassword').setValue('Abcd1234');
    await wrapper.find('#userRoleIds').setValue(['2']);
    await wrapper.find('form').trigger('submit');
    const emitted = wrapper.emitted('submit');
    expect(emitted).toBeTruthy();
    expect(emitted!.at(-1)![0]).toMatchObject({
      loginAccount: 'test_user',
      realName: '测试用户',
      deptId: '1',
      roleIds: ['2'],
      initialPassword: 'Abcd1234',
    });
  });

  it('编辑模式登录账号只读、状态只读并提交当前状态与版本', async () => {
    const wrapper = mount(UserFormDrawer, {
      props: {
        mode: 'edit',
        open: true,
        user: editUser,
        deptOptions: depts,
        deptState: 'ready',
        roleOptions: roles,
        roleState: 'ready',
      },
    });
    expect(wrapper.find('#userLoginAccount').attributes('readonly')).toBeDefined();
    expect(wrapper.text()).toContain('登录账号创建后不可修改');
    expect(wrapper.text()).toContain('当前姓名（脱敏）：张*；保持默认脱敏值不变则不修改真实姓名。');
    await wrapper.find('#userRealName').setValue('李四');
    await wrapper.find('form').trigger('submit');
    expect(wrapper.emitted('submit')!.at(-1)![0]).toMatchObject({
      realName: '李四', deptId: '1', roleIds: ['2'], enableStatus: 'ENABLED', version: 2,
    });
  });

  it('编辑模式仅改部门保持脱敏姓名默认值时原样提交，由服务端保留真实姓名', async () => {
    const wrapper = mount(UserFormDrawer, {
      props: {
        mode: 'edit',
        open: true,
        user: editUser,
        deptOptions: depts,
        deptState: 'ready',
        roleOptions: roles,
        roleState: 'ready',
      },
    });
    expect((wrapper.find('#userRealName').element as HTMLInputElement).value).toBe('张*');
    await wrapper.find('#userDeptId').setValue('4');
    await wrapper.find('form').trigger('submit');
    expect(wrapper.emitted('submit')!.at(-1)![0]).toMatchObject({
      realName: '张*', deptId: '4', roleIds: ['2'], enableStatus: 'ENABLED', version: 2,
    });
  });

  it('编辑模式部门选项不可用时保留原 deptId 可保存，新增模式禁用创建并说明原因', async () => {
    const edit = mount(UserFormDrawer, {
      props: {
        mode: 'edit',
        open: true,
        user: editUser,
        deptOptions: [],
        deptState: 'error',
        roleOptions: [],
        roleState: 'forbidden',
      },
    });
    expect(edit.text()).toContain('部门选项加载失败，暂不可选择归属部门。');
    expect(edit.find('#userDeptId').attributes('disabled')).toBeDefined();
    await edit.find('form').trigger('submit');
    expect(edit.emitted('submit')!.at(-1)![0]).toMatchObject({ deptId: '1', roleIds: ['2'] });

    const create = mount(UserFormDrawer, {
      props: {
        mode: 'create',
        open: true,
        deptOptions: [],
        deptState: 'forbidden',
        roleOptions: [],
        roleState: 'forbidden',
      },
    });
    expect(create.text()).toContain('归属部门选项不可用，暂不可创建用户。');
    expect(create.findAll('button').find((b) => b.text() === '创建用户')!.attributes('disabled')).toBeDefined();
  });

  it('服务端字段错误在对应字段旁展示并支持重试按钮', async () => {
    const wrapper = mount(UserFormDrawer, {
      props: {
        mode: 'create',
        open: true,
        deptOptions: depts,
        deptState: 'ready',
        roleOptions: roles,
        roleState: 'ready',
        fieldErrors: { loginAccount: '登录账号已存在，请更换后重试。', deptId: '归属部门不存在，请重新选择。' },
        errorMessage: '登录账号已存在，请更换后重试。',
        canRetry: true,
      },
    });
    expect(wrapper.text()).toContain('登录账号已存在，请更换后重试。');
    expect(wrapper.text()).toContain('归属部门不存在，请重新选择。');
    expect(wrapper.find('#userLoginAccount').attributes('aria-invalid')).toBe('true');
    expect(wrapper.find('#userDeptId').attributes('aria-invalid')).toBe('true');
    await wrapper.findAll('button').find((b) => b.text() === '重试提交')!.trigger('click');
    expect(wrapper.emitted('retry')).toHaveLength(1);
  });

  it('未保存修改点击取消时弹出放弃确认，确认后关闭', async () => {
    const wrapper = mount(UserFormDrawer, {
      props: {
        mode: 'create',
        open: true,
        deptOptions: depts,
        deptState: 'ready',
        roleOptions: roles,
        roleState: 'ready',
      },
    });
    await wrapper.find('#userLoginAccount').setValue('dirty_user');
    await wrapper.findAll('button').find((b) => b.text() === '取消')!.trigger('click');
    expect(wrapper.text()).toContain('放弃未保存的修改？');
    await wrapper.findAll('button').find((b) => b.text() === '放弃修改')!.trigger('click');
    expect(wrapper.emitted('cancel')).toHaveLength(1);
  });
});
