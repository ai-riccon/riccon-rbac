import { expect, test, type Page, type Route } from '@playwright/test';

type EnableStatus = 'ENABLED' | 'DISABLED';

interface MenuNodeFixture {
  menuId: string;
  parentId: string;
  menuName: string;
  menuType: 'DIRECTORY' | 'MENU' | 'BUTTON';
  permissionCode: string | null;
  displayOrder: number;
  enableStatus: EnableStatus;
  version: number;
  createTime: string;
  children: MenuNodeFixture[];
}

interface MenuStatusState {
  menuEnabled: boolean;
  version: number;
}

const BASE_URL = process.env.E2E_BASE_URL ?? 'http://127.0.0.1:5173';

test.use({ trace: 'on', screenshot: 'on' });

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
  options: { parentId?: string; enableStatus?: EnableStatus; version?: number } = {},
): MenuNodeFixture {
  return {
    menuId,
    parentId: options.parentId ?? '0',
    menuName,
    menuType,
    permissionCode,
    displayOrder,
    enableStatus: options.enableStatus ?? 'ENABLED',
    version: options.version ?? 0,
    createTime: '2027-01-01T10:00:00+08:00',
    children,
  };
}

function menuCatalog(state: MenuStatusState): MenuNodeFixture[] {
  const menuStatus: EnableStatus = state.menuEnabled ? 'ENABLED' : 'DISABLED';
  return [
    menuNode('1', '用户管理', 'MENU', 'sys:user:list', 1, [
      menuNode('11', '新增用户', 'BUTTON', 'sys:user:create', 1, [], {
        parentId: '1',
        enableStatus: 'ENABLED',
      }),
      menuNode('12', '删除用户', 'BUTTON', 'sys:user:delete', 2, [], {
        parentId: '1',
        enableStatus: 'DISABLED',
      }),
    ], { enableStatus: menuStatus, version: state.version }),
  ];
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

function collectPermissionCodes(nodes: MenuNodeFixture[]): string[] {
  return nodes.flatMap((node) => {
    const own = node.menuType !== 'DIRECTORY' && node.permissionCode ? [node.permissionCode] : [];
    return [...own, ...collectPermissionCodes(node.children)];
  });
}

function effectivePermissionCodes(state: MenuStatusState): string[] {
  return collectPermissionCodes(effectiveMenuTree(menuCatalog(state)));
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
    body: JSON.stringify({ code, message, data, traceId: 'trace-e2e-menu-status' }),
  });
}

function userItem() {
  return {
    userId: '2',
    loginAccount: 'z***n',
    realName: '张*',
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

async function installMenuStatusApiMock(page: Page, state: MenuStatusState): Promise<void> {
  const password = getE2ePassword();
  await page.route('**/v1/**', async (route) => {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname;
    const method = request.method();
    if (path === '/v1/auth/captcha') {
      await fulfillEnvelope(route, {
        captchaId: 'captcha-e2e-menu',
        imageBase64: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==',
        expireSeconds: 300,
      });
      return;
    }
    if (path === '/v1/auth/login') {
      const payload = (request.postDataJSON() ?? {}) as { loginAccount?: string; password?: string };
      if (payload.loginAccount !== 'zhangsan' || payload.password !== password) {
        await fulfillEnvelope(route, null, 400, 110002, '账号或密码错误');
        return;
      }
      await fulfillEnvelope(route, {
        token: 'e2e-memory-token-menu',
        expiresAt: '2027-01-01T18:00:00+08:00',
        passwordChangeRequired: false,
        passwordExpired: false,
        user: { userId: '2', loginAccount: 'z***n', realName: '张*', deptId: '1' },
      });
      return;
    }
    if (path === '/v1/authz/permissions') {
      await fulfillEnvelope(route, { permissionCodes: effectivePermissionCodes(state) });
      return;
    }
    if (path === '/v1/authz/menus') {
      await fulfillEnvelope(route, { menus: effectiveMenuTree(menuCatalog(state)) });
      return;
    }
    if (/^\/v1\/menus\/1\/status$/.test(path) && method === 'PUT') {
      const payload = (request.postDataJSON() ?? {}) as { enableStatus?: EnableStatus };
      const target = payload.enableStatus ?? 'ENABLED';
      state.menuEnabled = target === 'ENABLED';
      state.version += 1;
      await fulfillEnvelope(route, { menuId: '1', enableStatus: target, version: state.version });
      return;
    }
    if (path === '/v1/users' && method === 'GET') {
      if (!state.menuEnabled) {
        await fulfillEnvelope(route, null, 403, 100003, '无操作权限');
        return;
      }
      await fulfillEnvelope(route, { total: 1, list: [userItem()] });
      return;
    }
    if (/^\/v1\/users\/[^/]+$/.test(path) && method === 'DELETE') {
      const allowed = effectivePermissionCodes(state).includes('sys:user:delete');
      if (!allowed) {
        await fulfillEnvelope(route, null, 403, 100003, '无操作权限');
        return;
      }
      await fulfillEnvelope(route, null);
      return;
    }
    await fulfillEnvelope(route, null);
  });
}

async function loginThroughUi(page: Page): Promise<void> {
  await page.goto(`${BASE_URL}/login`);
  await page.locator('#loginAccount').fill('zhangsan');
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

async function updateMenuStatusThroughApi(
  page: Page,
  enableStatus: EnableStatus,
  version: number,
): Promise<{ code: number; data: { menuId: string; enableStatus: EnableStatus; version: number } }> {
  return page.evaluate(async ({ targetStatus, expectedVersion }) => {
    const response = await fetch('/v1/menus/1/status', {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'Idempotency-Key': `E2E-MENU-STATUS-${targetStatus}-${Date.now()}`,
      },
      body: JSON.stringify({ enableStatus: targetStatus, version: expectedVersion }),
    });
    return response.json() as Promise<{
      code: number;
      data: { menuId: string; enableStatus: EnableStatus; version: number };
    }>;
  }, { targetStatus: enableStatus, expectedVersion: version });
}

async function attachScreenshot(page: Page, name: string): Promise<void> {
  await test.info().attach(name, {
    body: await page.screenshot({ fullPage: true }),
    contentType: 'image/png',
  });
}

test('disableMenuHidesNavAndRevokesProtectedOperations', async ({ page }) => {
  const state: MenuStatusState = { menuEnabled: true, version: 0 };
  await installMenuStatusApiMock(page, state);

  await loginThroughUi(page);
  await expect(page).toHaveURL(/\/users$/);
  const nav = page.getByRole('navigation', { name: '主导航' });
  await expect(nav).toContainText('用户管理');
  await expect(page.getByRole('button', { name: '新增用户' })).toBeVisible();
  await expect(page.getByRole('button', { name: '删除' })).toHaveCount(0);
  await attachScreenshot(page, 'menu-status-nav-enabled');

  const disabled = await updateMenuStatusThroughApi(page, 'DISABLED', state.version);
  expect(disabled.code).toBe(0);
  expect(disabled.data.enableStatus).toBe('DISABLED');
  expect(disabled.data.version).toBe(1);

  await page.getByRole('button', { name: '查询' }).click();
  await expect(nav).not.toContainText('用户管理');
  await expect(page.getByRole('button', { name: '新增用户' })).toHaveCount(0);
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
  await attachScreenshot(page, 'menu-status-nav-disabled');
});

test('reenableMenuRestoresEnabledChildButNotDisabledChild', async ({ page }) => {
  const state: MenuStatusState = { menuEnabled: false, version: 0 };
  await installMenuStatusApiMock(page, state);

  await loginThroughUi(page);
  await expect(page).toHaveURL(/\/forbidden$/);
  await expect(page.getByRole('heading', { level: 1, name: '无权限访问' })).toBeVisible();
  await attachScreenshot(page, 'menu-status-nav-forbidden');

  const enabled = await updateMenuStatusThroughApi(page, 'ENABLED', state.version);
  expect(enabled.code).toBe(0);
  expect(enabled.data.enableStatus).toBe('ENABLED');
  expect(enabled.data.version).toBe(1);

  await navigateWithinApp(page, '/users');
  await expect(page).toHaveURL(/\/users$/);
  const nav = page.getByRole('navigation', { name: '主导航' });
  await expect(nav).toContainText('用户管理');
  await expect(page.getByRole('button', { name: '新增用户' })).toBeVisible();
  await expect(page.getByRole('button', { name: '删除' })).toHaveCount(0);

  const allowedList = await page.evaluate(async () => {
    const response = await fetch('/v1/users');
    const body = (await response.json()) as { code: number; data: { list: unknown[] } };
    return { status: response.status, body };
  });
  expect(allowedList.status).toBe(200);
  expect(allowedList.body.code).toBe(0);
  expect(Array.isArray(allowedList.body.data.list)).toBe(true);

  const deniedDelete = await page.evaluate(async () => {
    const response = await fetch('/v1/users/2?version=0', {
      method: 'DELETE',
      headers: { 'Idempotency-Key': `E2E-MENU-DELETE-${Date.now()}` },
    });
    const body = (await response.json()) as { code: number; message: string; data: unknown };
    return { status: response.status, body };
  });
  expect(deniedDelete.status).toBe(403);
  expect(deniedDelete.body).toMatchObject({
    code: 100003,
    message: '无操作权限',
    data: null,
  });
  await attachScreenshot(page, 'menu-status-nav-reenabled');
});
