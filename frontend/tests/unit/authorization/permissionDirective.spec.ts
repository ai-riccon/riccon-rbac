import { createApp, defineComponent, h, nextTick, withDirectives } from 'vue';
import { mount } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { afterEach, describe, expect, it, vi } from 'vitest';

import { installPermissionDirective, isPermissionGranted, vPermission } from '@/directives/permission';
import { useAuthzStore } from '@/stores/authz';

function mountWithDirective(
  permission: string | string[] | null,
  initialPermissions: string[] = [],
  modifiers: Record<string, boolean> = {},
) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const store = useAuthzStore();
  store.permissionCodes = initialPermissions;
  const component = defineComponent({
    setup() {
      return () => withDirectives(
        h('button', { type: 'button' }, '删除'),
        [[vPermission, permission, undefined, modifiers]],
      );
    },
  });
  return {
    pinia,
    wrapper: mount(component, { global: { plugins: [pinia] } }),
  };
}

describe('v-permission 权限按钮指令', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('无权限时隐藏元素并设置无障碍隐藏属性，具备权限时保持可见', async () => {
    const denied = mountWithDirective('sys:user:delete');
    const deniedButton = denied.wrapper.find('button');
    expect(deniedButton.attributes('hidden')).toBeDefined();
    expect(deniedButton.attributes('aria-hidden')).toBe('true');
    expect((deniedButton.element as HTMLElement).style.display).toBe('none');

    const store = useAuthzStore();
    store.permissionCodes = ['sys:user:list', 'sys:user:delete'];
    await nextTick();
    expect(deniedButton.attributes('hidden')).toBeUndefined();
    expect(deniedButton.attributes('aria-hidden')).toBeUndefined();
    expect((deniedButton.element as HTMLElement).style.display).toBe('');
    denied.wrapper.unmount();

    const allowed = mountWithDirective('sys:user:list', ['sys:user:list']);
    const allowedButton = allowed.wrapper.find('button');
    expect(allowedButton.attributes('hidden')).toBeUndefined();
    expect((allowedButton.element as HTMLElement).style.display).toBe('');
    allowed.wrapper.unmount();
  });

  it('权限被收回后响应式隐藏元素', async () => {
    const { wrapper, pinia } = mountWithDirective('sys:user:list', ['sys:user:list']);
    const store = useAuthzStore(pinia);
    store.permissionCodes = ['sys:user:list'];
    await nextTick();
    expect(wrapper.find('button').attributes('hidden')).toBeUndefined();

    store.permissionCodes = [];
    await nextTick();
    expect(wrapper.find('button').attributes('hidden')).toBeDefined();
    expect((wrapper.find('button').element as HTMLElement).style.display).toBe('none');
    wrapper.unmount();
  });

  it('数组默认全部满足、any 修饰符任一满足、空值默认拒绝', async () => {
    const hasPermission = (code: string) => code === 'sys:user:list' || code === 'sys:user:delete';
    expect(isPermissionGranted('sys:user:list', {}, hasPermission)).toBe(true);
    expect(isPermissionGranted('sys:user:create', {}, hasPermission)).toBe(false);
    expect(isPermissionGranted(['sys:user:list', 'sys:user:delete'], {}, hasPermission)).toBe(true);
    expect(isPermissionGranted(['sys:user:list', 'sys:user:create'], {}, hasPermission)).toBe(false);
    expect(isPermissionGranted(['sys:user:list', 'sys:user:create'], { any: true }, hasPermission)).toBe(true);
    expect(isPermissionGranted(['sys:user:create', 'sys:role:list'], { any: true }, hasPermission)).toBe(false);
    expect(isPermissionGranted([], {}, hasPermission)).toBe(false);
    expect(isPermissionGranted('', { any: true }, hasPermission)).toBe(false);
    expect(isPermissionGranted(null, { any: true }, hasPermission)).toBe(false);

    const allDenied = mountWithDirective(['sys:user:list', 'sys:user:create'], ['sys:user:list']);
    expect(allDenied.wrapper.find('button').attributes('hidden')).toBeDefined();
    allDenied.wrapper.unmount();

    const anyAllowed = mountWithDirective(
      ['sys:user:list', 'sys:user:create'],
      ['sys:user:list'],
      { any: true },
    );
    expect(anyAllowed.wrapper.find('button').attributes('hidden')).toBeUndefined();
    anyAllowed.wrapper.unmount();

    const emptyDenied = mountWithDirective(null, ['sys:user:list'], { any: true });
    expect(emptyDenied.wrapper.find('button').attributes('aria-hidden')).toBe('true');
    expect((emptyDenied.wrapper.find('button').element as HTMLElement).style.display).toBe('none');
    emptyDenied.wrapper.unmount();
  });

  it('安装助手向应用幂等注册 permission 指令', () => {
    const app = createApp({ render: () => null });
    installPermissionDirective(app);
    expect(app._context.directives.permission).toBe(vPermission);

    const directiveSpy = vi.spyOn(app, 'directive');
    installPermissionDirective(app);
    expect(directiveSpy).not.toHaveBeenCalled();
    app.unmount();
  });
});
