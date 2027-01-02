import { flushPromises, mount } from '@vue/test-utils';
import { afterEach, describe, expect, it, vi } from 'vitest';

import LoginAuditDetailDrawer from '@/views/audit/LoginAuditDetailDrawer.vue';
import LoginAuditFilter from '@/views/audit/LoginAuditFilter.vue';
import OperationAuditDetailDrawer from '@/views/audit/OperationAuditDetailDrawer.vue';
import OperationAuditFilter from '@/views/audit/OperationAuditFilter.vue';
import { loginItem, operationItem } from './testHelpers';

const originalClipboard = navigator.clipboard;

function mockClipboard(writeText: ReturnType<typeof vi.fn>): void {
  Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
}

function accessibleName(element: { attributes: (name: string) => string | undefined; text: () => string }): string {
  return (element.attributes('aria-label') ?? element.text()).trim();
}

describe('BUG-RBAC-002/003 审计页面可访问性回归', () => {
  afterEach(() => {
    Object.defineProperty(navigator, 'clipboard', { value: originalClipboard, configurable: true });
    document.body.innerHTML = '';
    document.body.style.overflow = '';
  });

  it('操作审计筛选已选条件容器使用合法 group 语义并保留 aria-label', () => {
    const wrapper = mount(OperationAuditFilter, {
      props: {
        filters: {
          startTime: '', endTime: '', operatorAccount: 'admin', moduleType: 'ALL',
          operationType: 'ALL', resultStatus: 'ALL',
        },
        loading: false,
        selectedConditions: [{ field: 'operatorAccount', label: '操作人：admin' }],
      },
    });
    const chips = wrapper.find('.audit-filter__chips');
    expect(chips.attributes('role')).toBe('group');
    expect(chips.attributes('aria-label')).toBe('已选条件');
    expect(chips.findAll('.audit-chip')).toHaveLength(1);
  });

  it('登录日志筛选已选条件容器使用合法 group 语义并保留 aria-label', () => {
    const wrapper = mount(LoginAuditFilter, {
      props: {
        filters: {
          startTime: '', endTime: '', loginAccount: 'zhangsan', sourceIp: '',
          eventType: 'ALL', resultStatus: 'ALL',
        },
        loading: false,
        selectedConditions: [{ field: 'loginAccount', label: '登录账号：zhangsan' }],
      },
    });
    const chips = wrapper.find('.audit-filter__chips');
    expect(chips.attributes('role')).toBe('group');
    expect(chips.attributes('aria-label')).toBe('已选条件');
    expect(chips.findAll('.audit-chip')).toHaveLength(1);
  });

  it('操作审计详情抽屉关闭按钮与复制按钮可见文本包含于可访问名称', async () => {
    mockClipboard(vi.fn().mockResolvedValue(undefined));
    const wrapper = mount(OperationAuditDetailDrawer, {
      props: {
        open: true,
        item: operationItem({
          changeBefore: '{"status":"ENABLED"}',
          changeAfter: '{"status":"DISABLED"}',
          extraInfo: '{"reason":"test"}',
        }),
        canSensitive: false,
      },
    });
    const closeButtons = wrapper
      .findAll('button')
      .filter((button) => accessibleName(button) === '关闭详情抽屉');
    expect(closeButtons).toHaveLength(2);
    for (const button of closeButtons) {
      expect(button.text()).toBe('关闭详情抽屉');
      expect(button.attributes('aria-label')).toBe('关闭详情抽屉');
      expect(accessibleName(button).includes(button.text())).toBe(true);
    }
    const copyButtons = [
      ['复制变更前值 JSON', '复制变更前值 JSON'],
      ['复制变更后值 JSON', '复制变更后值 JSON'],
      ['复制扩展信息 JSON', '复制扩展信息 JSON'],
    ] as const;
    for (const [label, visible] of copyButtons) {
      const button = wrapper.find(`button[aria-label="${label}"]`);
      expect(button.exists()).toBe(true);
      expect(button.text()).toBe(visible);
      expect(accessibleName(button).includes(button.text())).toBe(true);
    }

    await wrapper.find('button[aria-label="复制变更前值 JSON"]').trigger('click');
    await flushPromises();
    const toastClose = wrapper.find('.audit-copy-toast button');
    expect(toastClose.exists()).toBe(true);
    expect(toastClose.text()).toBe('关闭');
    expect(toastClose.attributes('aria-label')).toBe('关闭复制提示');
    expect(accessibleName(toastClose).includes(toastClose.text())).toBe(true);
    wrapper.unmount();
  });

  it('登录日志详情抽屉关闭按钮与复制提示关闭按钮可见文本包含于可访问名称', async () => {
    mockClipboard(vi.fn().mockResolvedValue(undefined));
    const wrapper = mount(LoginAuditDetailDrawer, {
      props: { open: true, item: loginItem(), canSensitive: false },
    });
    const closeButtons = wrapper
      .findAll('button')
      .filter((button) => accessibleName(button) === '关闭详情抽屉');
    expect(closeButtons).toHaveLength(2);
    for (const button of closeButtons) {
      expect(button.text()).toBe('关闭详情抽屉');
      expect(button.attributes('aria-label')).toBe('关闭详情抽屉');
      expect(accessibleName(button).includes(button.text())).toBe(true);
    }
    const copyButton = wrapper.findAll('button').find((button) => button.text() === '复制详情文本');
    expect(copyButton?.exists()).toBe(true);
    expect(accessibleName(copyButton!).includes(copyButton!.text())).toBe(true);

    await copyButton!.trigger('click');
    await flushPromises();
    const toastClose = wrapper.find('.audit-copy-toast button');
    expect(toastClose.exists()).toBe(true);
    expect(toastClose.text()).toBe('关闭');
    expect(toastClose.attributes('aria-label')).toBe('关闭复制提示');
    expect(accessibleName(toastClose).includes(toastClose.text())).toBe(true);
    wrapper.unmount();
  });
});
