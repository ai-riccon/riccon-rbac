import { flushPromises, mount, type VueWrapper } from '@vue/test-utils';
import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it } from 'vitest';

import type { DeptTreeNode } from '@/api/dept';
import { apiClient } from '@/api/http';
import DeptManagementPage from '@/views/dept/DeptManagementPage.vue';

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

function envelope(code: number, message: string, data: unknown) {
  return { code, message, data, traceId: 'trace-p06-delete' };
}

function sampleTree(): DeptTreeNode[] {
  return [{
    deptId: '1', parentId: '0', deptName: '根部门', displayOrder: 1, remark: '', isRoot: true,
    version: 0, createTime: '2027-01-01T10:00:00+08:00',
    children: [
      {
        deptId: '2', parentId: '1', deptName: '部门A', displayOrder: 1, remark: '备注A', isRoot: false,
        version: 0, createTime: '2027-01-01T10:01:00+08:00',
        children: [{
          deptId: '4', parentId: '2', deptName: '部门A1', displayOrder: 1, remark: '', isRoot: false,
          version: 0, createTime: '2027-01-01T10:02:00+08:00', children: [],
        }],
      },
      {
        deptId: '3', parentId: '1', deptName: '部门B', displayOrder: 2, remark: '部门B备注', isRoot: false,
        version: 0, createTime: '2027-01-01T10:03:00+08:00', children: [],
      },
    ],
  }];
}

function treeResponse(depts: DeptTreeNode[]): AxiosResponse {
  return response(envelope(0, 'success', { depts: JSON.parse(JSON.stringify(depts)) }), 200);
}

function headerOf(config: AxiosRequestConfig, name: string): string | undefined {
  const headers = config.headers as unknown as Record<string, unknown> | undefined;
  if (!headers) {
    return undefined;
  }
  const lower = name.toLowerCase();
  for (const [key, value] of Object.entries(headers)) {
    if (key.toLowerCase() === lower) {
      return value === undefined || value === null ? undefined : String(value);
    }
  }
  return undefined;
}

async function mountPage(options: { attachTo?: HTMLElement } = {}) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const wrapper = mount(DeptManagementPage, {
    global: { plugins: [pinia] },
    attachTo: options.attachTo,
  });
  await flushPromises();
  return wrapper;
}

function findRow(wrapper: VueWrapper, deptName: string) {
  return wrapper.findAll('tbody tr').find((row) => row.find('.dept-name').text() === deptName);
}

async function clickButton(root: VueWrapper | ReturnType<VueWrapper['find']>, text: string) {
  const button = root.findAll('button').find((item) => item.text() === text);
  expect(button, `未找到按钮 ${text}`).toBeDefined();
  await button!.trigger('click');
  await flushPromises();
}

describe('P06 部门管理页面删除交互', () => {
  afterEach(() => {
    apiClient.defaults.adapter = undefined;
    document.body.innerHTML = '';
  });

  it('根部门与有下级部门删除禁用并显示原因，删除普通部门需确认且支持取消与成功反馈', async () => {
    let tree = sampleTree();
    const calls: AxiosRequestConfig[] = [];
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        tree = sampleTree();
        tree[0].children = tree[0].children.filter((item) => item.deptId !== '3');
        return response(envelope(0, 'success', null), 200);
      }
      return treeResponse(tree);
    };
    const wrapper = await mountPage({ attachTo: document.body });
    const rootRow = findRow(wrapper, '根部门')!;
    const rootDelete = rootRow.findAll('button').find((button) => button.text() === '删除')!;
    expect(rootDelete.attributes('disabled')).toBeDefined();
    expect(rootRow.text()).toContain('根部门不可删除');
    const rowA = findRow(wrapper, '部门A')!;
    const aDelete = rowA.findAll('button').find((button) => button.text() === '删除')!;
    expect(aDelete.attributes('disabled')).toBeDefined();
    expect(rowA.text()).toContain('存在下级部门，不可删除');
    await clickButton(findRow(wrapper, '部门B')!, '删除');
    let dialog = wrapper.find('[role="dialog"][aria-labelledby="dept-delete-title"]');
    expect(dialog.text()).toContain('删除部门「部门B」？');
    expect(dialog.text()).toContain('删除后该部门将从部门树中移除，此操作不可撤销；存在归属用户或被角色自定义数据范围引用的部门不可删除。');
    expect(document.activeElement?.textContent).toContain('取消');
    await dialog.trigger('keydown', { key: 'Escape' });
    await flushPromises();
    expect(calls.filter((call) => call.method?.toLowerCase() === 'delete')).toHaveLength(0);
    await clickButton(findRow(wrapper, '部门B')!, '删除');
    dialog = wrapper.find('[role="dialog"][aria-labelledby="dept-delete-title"]');
    await clickButton(dialog, '删除部门');
    const deleteCall = calls.find((call) => call.method?.toLowerCase() === 'delete')!;
    expect(deleteCall.url).toBe('/v1/depts/3');
    expect(deleteCall.params).toEqual({ version: 0 });
    expect(headerOf(deleteCall, 'Idempotency-Key')).toBeTruthy();
    expect(wrapper.text()).toContain('已删除部门「部门B」。');
    expect(findRow(wrapper, '部门B')).toBeUndefined();
    wrapper.unmount();
  });

  it('删除被引用部门返回 150007/150008 时页内持久提示且列表保持不变', async () => {
    let deleteCode = 150007;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      if (config.method?.toLowerCase() === 'delete') {
        return response(envelope(deleteCode, '删除被拒', null), 409);
      }
      return treeResponse(sampleTree());
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '部门B')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除部门');
    expect(wrapper.find('.page-error').text()).toContain('存在关联用户，不可删除。');
    expect(findRow(wrapper, '部门B')).toBeDefined();
    deleteCode = 150008;
    await clickButton(findRow(wrapper, '部门B')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除部门');
    expect(wrapper.find('.page-error').text()).toContain('被角色数据范围引用，不可删除。');
    expect(findRow(wrapper, '部门B')).toBeDefined();
  });

  it('删除网络失败后可重试并复用同一幂等键，成功刷新列表', async () => {
    let tree = sampleTree();
    const calls: AxiosRequestConfig[] = [];
    let deleteAttempt = 0;
    apiClient.defaults.adapter = async (config: AxiosRequestConfig) => {
      calls.push(config);
      if (config.method?.toLowerCase() === 'delete') {
        deleteAttempt += 1;
        if (deleteAttempt === 1) {
          throw new Error('network down');
        }
        tree = sampleTree();
        tree[0].children = tree[0].children.filter((item) => item.deptId !== '3');
        return response(envelope(0, 'success', null), 200);
      }
      return treeResponse(tree);
    };
    const wrapper = await mountPage();
    await clickButton(findRow(wrapper, '部门B')!, '删除');
    await clickButton(wrapper.find('[role="dialog"]'), '删除部门');
    expect(wrapper.find('.page-error').text()).toContain('网络异常，未能完成请求。请检查网络后重试。');
    await clickButton(wrapper.find('.page-error'), '重试');
    const deleteCalls = calls.filter((call) => call.method?.toLowerCase() === 'delete');
    expect(deleteCalls).toHaveLength(2);
    expect(headerOf(deleteCalls[0], 'Idempotency-Key')).toBe(headerOf(deleteCalls[1], 'Idempotency-Key'));
    expect(wrapper.text()).toContain('已删除部门「部门B」。');
    expect(findRow(wrapper, '部门B')).toBeUndefined();
  });
});
