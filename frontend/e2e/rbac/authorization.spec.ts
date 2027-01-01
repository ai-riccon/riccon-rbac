import { expect, test, type Page, type Route } from '@playwright/test';

type EffectiveStatus = 'ENABLED' | 'DISABLED';

interface MenuNodeFixture {
  menuId: string;
  parentId: string;
  menuName: string;
  menuType: 'DIRECTORY' | 'MENU' | 'BUTTON';
  permissionCode: string | null;
  displayOrder: number;
  enableStatus: EffectiveStatus;
  version: number;
  createTime: string;
  children: MenuNodeFixture[];
}

interface AuthorizationScenario {
  loginAccount: string;
  permissionCodes: string[];
  menuCatalog: MenuNodeFixture[];
}

const BASE_URL = process.env.E2E_BASE_URL ?? 'http://127.0.0.1:5173';

function getE2ePassword(): string {
  const password = process.env.E2E_PASSWORD;
  if (!password || password.trim().length === 0) {
    throw new Error('缺少 E2E_PASSWORD 环境变量：测试密码须由受控测试环境注入，禁止写入脚本或文档');
  }
  return password;
}

function menuNode(
  menuId: string,
  menuName: string,
  menuType: MenuNodeFixture['menuType'],
  permissionCode: string | null,
  displayOrder: number,
  children: MenuNodeFixture[] = [],
  options: { parentId?: string; enableStatus?: EffectiveStatus } = {},
): MenuNodeFixture {
  return {
    menuId,
    parentId: options.parentId ?? '0',
    menuName,
    menuType,
    permissionCode,
    displayOrder,
    enableStatus: options.enableStatus ?? 'ENABLED',
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children,
  };
}

function effectiveMenuTree(nodes: MenuNodeFixture[]): MenuNodeFixture[] {
  const result: MenuNodeFixture[] = [];
  for (const node of nodes) {
    if (node.enableStatus !== 'ENABLED') {
      continue;
    }
    const children = effectiveMenuTree(node.children);
    if (node.menuType === 'DIRECTORY' && children.length === 0) {
      continue;
    }
    result.push({ ...node, children });
  }
  return result;
}

function collectMenuNames(nodes: MenuNodeFixture[]): string[] {
  return nodes.flatMap((node) => [node.menuName, ...collectMenuNames(node.children)]);
}

function userItem(userId: string, loginAccount: string, realName: string) {
  return {
    userId,
    loginAccount,
    realName,
    deptId: '1',
    deptName: '根部门',
    roles: [],
    enableStatus: 'ENABLED',
    isInitialAdmin: false,
    version: 0,
    createTime: '2027-01-01T10:00:00+08:00',
    updateTime: '2027-01-01T10:00:00+08:00',
  };
}

async function fulfillEnvelope(
  route: Route,
  data: unknown,
  status = 200,
  code = 0,
  message = 'success',
): Promise<void> {
  await route.fulfill({
    status,
    contentType: 'application/json',
    body: JSON.stringify({ code, message, data, traceId: 'trace-e2e-authz' }),
  });
}

async function installAuthorizationApiMock(
  page: Page,
  scenario: AuthorizationScenario,
): Promise<{ userListRequests: string[] }> {
  const password = getE2ePassword();
  const userListRequests: string[] = [];
  await page.route('**/v1/**', async (route) => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;
    if (path === '/v1/auth/captcha') {
      await fulfillEnvelope(route, {
        captchaId: 'captcha-e2e',
        imageBase64: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
        expireSeconds: 300,
      });
      return;
    }
    if (path === '/v1/auth/login') {
      const payload = (request.postDataJSON() ?? {}) as { loginAccount?: string; password?: string };
      if (payload.loginAccount !== scenario.loginAccount || payload.password !== password) {
        await fulfillEnvelope(route, null, 400, 110002, '账号或密码错误');
        return;
      }
      await fulfillEnvelope(route, {
        token: 'e2e-memory-token',
        expiresAt: '2027-01-01T18:00:00+08:00',
        passwordChangeRequired: false,
        passwordExpired: false,
        user: {
          userId: scenario.permissionCodes.length > 3 ? '3' : '2',
          loginAccount: scenario.loginAccount === 'zhangsan' ? 'z***n' : 'l***i',
          realName: scenario.loginAccount === 'zhangsan' ? '张*' : '李*',
          deptId: '1',
        },
      });
      return;
    }
    if (path === '/v1/authz/permissions') {
      await fulfillEnvelope(route, { permissionCodes: scenario.permissionCodes });
      return;
    }
    if (path === '/v1/authz/menus') {
      await fulfillEnvelope(route, { menus: effectiveMenuTree(scenario.menuCatalog) });
      return;
    }
    if (path === '/v1/users') {
      userListRequests.push(`${request.method()} ${url.pathname}`);
      if (!scenario.permissionCodes.includes('sys:user:list')) {
        await fulfillEnvelope(route, null, 403, 100003, '无操作权限');
        return;
      }
      await fulfillEnvelope(route, {
        total: 2,
        list: [
          userItem('2', 'z***n', '张*'),
          userItem('3', 'l***i', '李*'),
        ],
      });
      return;
    }
    if (path === '/v1/roles') {
      await fulfillEnvelope(route, { total: 0, list: [] });
      return;
    }
    await fulfillEnvelope(route, null);
  });
  return { userListRequests };
}

async function loginThroughUi(page: Page, loginAccount: string): Promise<void> {
  await page.goto(`${BASE_URL}/login`);
  await page.locator('#loginAccount').fill(loginAccount);
  await page.locator('#password').fill(getE2ePassword());
  await page.locator('#captchaCode').fill('ABCD');
  await page.locator('#agreePrivacy').check();
  await page.getByRole('button', { name: '登录' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
}

async function navigateWithinApp(page: Page, path: string): Promise<void> {
  await page.evaluate((targetPath) => {
    window.history.pushState({}, '', targetPath);
    window.dispatchEvent(new PopStateEvent('popstate'));
  }, path);
}

test('menuAndButtonVisibilityMatchesPermissions', async ({ page }) => {
  await installAuthorizationApiMock(page, {
    loginAccount: 'zhangsan',
    permissionCodes: ['sys:user:list'],
    menuCatalog: [
      menuNode('1', '用户管理', 'MENU', 'sys:user:list', 1),
    ],
  });
  const menuResponsePromise = page.waitForResponse(
    (response) => response.url().includes('/v1/authz/menus') && response.request().method() === 'GET',
  );

  await loginThroughUi(page, 'zhangsan');
  const menuBody = (await (await menuResponsePromise).json()) as {
    data: { menus: MenuNodeFixture[] };
  };
  expect(collectMenuNames(menuBody.data.menus)).toEqual(['用户管理']);

  await expect(page).toHaveURL(/\/users$/);
  await expect(page.getByRole('navigation', { name: '主导航' })).toContainText('用户管理');
  await expect(page.getByRole('heading', { level: 1, name: '用户管理' })).toBeVisible();
  await expect(page.getByRole('button', { name: '查询' })).toBeVisible();
  await expect(page.getByRole('button', { name: '新增用户' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: '删除' })).toHaveCount(0);
});

test('hiddenMenuAndDirectRouteDenied', async ({ page }) => {
  const { userListRequests } = await installAuthorizationApiMock(page, {
    loginAccount: 'lisi',
    permissionCodes: ['sys:role:list'],
    menuCatalog: [
      menuNode('2', '角色管理', 'MENU', 'sys:role:list', 1),
    ],
  });

  await loginThroughUi(page, 'lisi');
  await expect(page).toHaveURL(/\/roles$/);
  await expect(page.getByRole('navigation', { name: '主导航' })).not.toContainText('用户管理');

  await navigateWithinApp(page, '/users');
  await expect(page).toHaveURL(/\/forbidden$/);
  await expect(page.getByRole('heading', { level: 1, name: '无权限访问' })).toBeVisible();
  await expect(page.getByText('sys:user:list')).toBeVisible();
  expect(userListRequests).toEqual([]);
  await expect(page.getByRole('button', { name: '新增用户' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: '编辑' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: '删除' })).toHaveCount(0);

  const protectedResponse = await page.evaluate(async () => {
    const response = await fetch('/v1/users');
    const body = (await response.json()) as { code: number; message: string; data: unknown };
    return { status: response.status, body };
  });
  expect(protectedResponse.status).toBe(403);
  expect(protectedResponse.body).toMatchObject({
    code: 100003,
    message: '无操作权限',
    data: null,
  });
});

test('superAdminUiShowsAllEffectiveNodesOnly', async ({ page }) => {
  await installAuthorizationApiMock(page, {
    loginAccount: 'superadmin',
    permissionCodes: [
      'sys:user:list',
      'sys:user:create',
      'sys:user:update',
      'sys:user:status',
      'sys:user:reset-password',
      'sys:user:delete',
    ],
    menuCatalog: [
      menuNode('1', '用户管理', 'MENU', 'sys:user:list', 1, [
        menuNode('11', '新增用户', 'BUTTON', 'sys:user:create', 1, [], { parentId: '1' }),
        menuNode('12', '删除用户', 'BUTTON', 'sys:user:delete', 2, [], { parentId: '1' }),
      ]),
      menuNode('2', '停用菜单', 'MENU', 'sys:off:list', 2, [
        menuNode('21', '停用菜单下启用按钮', 'BUTTON', 'sys:off:child', 1, [], { parentId: '2' }),
      ], { enableStatus: 'DISABLED' }),
      menuNode('3', '停用按钮', 'BUTTON', 'sys:off:button', 3, [], { enableStatus: 'DISABLED' }),
      menuNode('4', '停用目录', 'DIRECTORY', null, 4, [
        menuNode('41', '停用目录下启用菜单', 'MENU', 'sys:off:menu', 1, [], { parentId: '4' }),
      ], { enableStatus: 'DISABLED' }),
    ],
  });
  const menuResponsePromise = page.waitForResponse(
    (response) => response.url().includes('/v1/authz/menus') && response.request().method() === 'GET',
  );

  await loginThroughUi(page, 'superadmin');
  const menuBody = (await (await menuResponsePromise).json()) as {
    data: { menus: MenuNodeFixture[] };
  };
  const menuNames = collectMenuNames(menuBody.data.menus);
  expect(menuNames).toEqual(expect.arrayContaining(['用户管理', '新增用户', '删除用户']));
  expect(menuNames).not.toContain('停用菜单');
  expect(menuNames).not.toContain('停用菜单下启用按钮');
  expect(menuNames).not.toContain('停用按钮');
  expect(menuNames).not.toContain('停用目录');
  expect(menuNames).not.toContain('停用目录下启用菜单');

  await expect(page).toHaveURL(/\/users$/);
  const nav = page.getByRole('navigation', { name: '主导航' });
  await expect(nav).toContainText('用户管理');
  await expect(nav).not.toContainText('停用菜单');
  await expect(nav).not.toContainText('停用按钮');
  await expect(nav).not.toContainText('停用目录');

  await expect(page.getByRole('button', { name: '查询' })).toBeVisible();
  await expect(page.getByRole('button', { name: '新增用户' })).toBeVisible();
  await expect(page.getByRole('button', { name: '编辑' }).first()).toBeVisible();
  await expect(page.getByRole('button', { name: '重置密码' }).first()).toBeVisible();
  await expect(page.getByRole('button', { name: '停用' }).first()).toBeVisible();
  await expect(page.getByRole('button', { name: '删除' }).first()).toBeVisible();
  await expect(page.getByText('停用菜单')).toHaveCount(0);
  await expect(page.getByText('停用菜单下启用按钮')).toHaveCount(0);
  await expect(page.getByText('停用按钮')).toHaveCount(0);
  await expect(page.getByText('停用目录')).toHaveCount(0);
});
