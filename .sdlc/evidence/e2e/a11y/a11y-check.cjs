/* G6 real-browser keyboard/focus/accessibility check for delivered RBAC admin pages.
 * Requires Playwright and @axe-core/playwright. Test password is injected via E2E_PASSWORD.
 */
const fs = require('node:fs');
const path = require('node:path');
const { chromium } = require('playwright');
const AxeBuilder = require('@axe-core/playwright').default;

const BASE_URL = process.env.E2E_BASE_URL || 'http://127.0.0.1:5173';
const OUT_DIR = path.resolve(process.cwd(), '.sdlc/evidence/e2e/a11y');
const PASSWORD = process.env.E2E_PASSWORD;
if (!PASSWORD || !PASSWORD.trim()) {
  console.error('缺少 E2E_PASSWORD');
  process.exit(2);
}
fs.mkdirSync(OUT_DIR, { recursive: true });

const report = {
  generatedAt: new Date().toISOString(),
  baseUrl: BASE_URL,
  axeVersion: null,
  pages: [],
  keyboardFlows: [],
  axe: [],
  unmatchedRequests: [],
  consoleErrors: [],
  summary: { seriousCriticalViolations: 0, totalViolations: 0, failedChecks: [] },
};

function ok(data, status = 200) {
  return { status, contentType: 'application/json', body: JSON.stringify({ code: 0, message: 'success', data, traceId: 'trace-a11y' }) };
}

const ALL_PERMISSIONS = [
  'sys:user:list', 'sys:user:create', 'sys:user:update', 'sys:user:status', 'sys:user:reset-password', 'sys:user:delete',
  'sys:role:list', 'sys:role:create', 'sys:role:update', 'sys:role:assign-permissions', 'sys:role:data-scope', 'sys:role:status', 'sys:role:delete',
  'sys:menu:list', 'sys:menu:create', 'sys:menu:update', 'sys:menu:status', 'sys:menu:delete',
  'sys:dept:list', 'sys:dept:create', 'sys:dept:update', 'sys:dept:delete',
  'sys:session:list', 'sys:session:force-logout',
  'sys:security-policy:view', 'sys:security-policy:update',
  'sys:audit:query', 'sys:audit:export', 'sys:sensitive-data:view',
  'sys:dict:list', 'sys:dict:create', 'sys:dict:update', 'sys:dict:delete',
  'sys:param:list', 'sys:param:create', 'sys:param:update', 'sys:param:status', 'sys:param:delete',
];

function menuNode(menuId, parentId, menuName, menuType, permissionCode, displayOrder, children = [], enableStatus = 'ENABLED') {
  return {
    menuId, parentId, menuName, menuType, permissionCode, displayOrder, enableStatus,
    version: 0, createTime: '2027-01-01T10:00:00+08:00', children,
  };
}

const MENU_TREE = [
  menuNode('1', '0', '用户管理', 'MENU', 'sys:user:list', 1, [
    menuNode('11', '1', '新增用户', 'BUTTON', 'sys:user:create', 1),
    menuNode('12', '1', '编辑用户', 'BUTTON', 'sys:user:update', 2),
    menuNode('13', '1', '用户启停', 'BUTTON', 'sys:user:status', 3),
    menuNode('14', '1', '重置密码', 'BUTTON', 'sys:user:reset-password', 4),
    menuNode('15', '1', '删除用户', 'BUTTON', 'sys:user:delete', 5),
  ]),
  menuNode('2', '0', '角色管理', 'MENU', 'sys:role:list', 2, [
    menuNode('21', '2', '新增角色', 'BUTTON', 'sys:role:create', 1),
    menuNode('22', '2', '配置角色', 'BUTTON', 'sys:role:update', 2),
    menuNode('23', '2', '角色授权', 'BUTTON', 'sys:role:assign-permissions', 3),
    menuNode('24', '2', '数据范围', 'BUTTON', 'sys:role:data-scope', 4),
    menuNode('25', '2', '角色启停', 'BUTTON', 'sys:role:status', 5),
    menuNode('26', '2', '删除角色', 'BUTTON', 'sys:role:delete', 6),
  ]),
  menuNode('3', '0', '菜单管理', 'MENU', 'sys:menu:list', 3, [
    menuNode('31', '3', '新增菜单', 'BUTTON', 'sys:menu:create', 1),
    menuNode('32', '3', '编辑菜单', 'BUTTON', 'sys:menu:update', 2),
    menuNode('33', '3', '菜单启停', 'BUTTON', 'sys:menu:status', 3),
    menuNode('34', '3', '删除菜单', 'BUTTON', 'sys:menu:delete', 4),
  ]),
  menuNode('4', '0', '部门管理', 'MENU', 'sys:dept:list', 4, [
    menuNode('41', '4', '新增部门', 'BUTTON', 'sys:dept:create', 1),
    menuNode('42', '4', '编辑部门', 'BUTTON', 'sys:dept:update', 2),
    menuNode('43', '4', '删除部门', 'BUTTON', 'sys:dept:delete', 3),
  ]),
  menuNode('5', '0', '在线会话', 'MENU', 'sys:session:list', 5, [
    menuNode('51', '5', '强制下线', 'BUTTON', 'sys:session:force-logout', 1),
  ]),
  menuNode('6', '0', '安全策略', 'MENU', 'sys:security-policy:view', 6, [
    menuNode('61', '6', '修改安全策略', 'BUTTON', 'sys:security-policy:update', 1),
  ]),
  menuNode('7', '0', '审计日志', 'MENU', 'sys:audit:query', 7, [
    menuNode('71', '7', '导出审计', 'BUTTON', 'sys:audit:export', 1),
    menuNode('72', '7', '查看完整信息', 'BUTTON', 'sys:sensitive-data:view', 2),
  ]),
  menuNode('8', '0', '字典管理', 'MENU', 'sys:dict:list', 8, [
    menuNode('81', '8', '新增字典', 'BUTTON', 'sys:dict:create', 1),
    menuNode('82', '8', '编辑字典', 'BUTTON', 'sys:dict:update', 2),
    menuNode('83', '8', '删除字典', 'BUTTON', 'sys:dict:delete', 3),
  ]),
  menuNode('9', '0', '参数管理', 'MENU', 'sys:param:list', 9, [
    menuNode('91', '9', '新增参数', 'BUTTON', 'sys:param:create', 1),
    menuNode('92', '9', '编辑参数', 'BUTTON', 'sys:param:update', 2),
    menuNode('93', '9', '参数启停', 'BUTTON', 'sys:param:status', 3),
    menuNode('94', '9', '删除参数', 'BUTTON', 'sys:param:delete', 4),
  ]),
];

const USER_ITEM = {
  userId: '1', loginAccount: 'admin', realName: '管理员', deptId: '1', deptName: '根部门',
  roles: [{ roleId: '1', roleName: '内置超级管理员' }], enableStatus: 'ENABLED', isInitialAdmin: true,
  version: 0, createTime: '2027-01-01T10:00:00+08:00', updateTime: '2027-01-01T10:00:00+08:00',
};
const USER_ITEM_2 = {
  userId: '2', loginAccount: 'zhangsan', realName: '张三', deptId: '2', deptName: '研发部',
  roles: [{ roleId: '2', roleName: '运营角色' }], enableStatus: 'ENABLED', isInitialAdmin: false,
  version: 0, createTime: '2027-01-01T10:00:00+08:00', updateTime: '2027-01-01T10:00:00+08:00',
};
const ROLE_ADMIN = {
  roleId: '1', roleName: '内置超级管理员', roleCode: 'SUPER_ADMIN', enableStatus: 'ENABLED',
  dataScopeType: 'ALL', customDeptIds: [], remark: '系统内置角色', isBuiltin: true, userCount: 1, version: 0,
};
const ROLE_OPS = {
  roleId: '2', roleName: '运营角色', roleCode: 'OPS', enableStatus: 'ENABLED',
  dataScopeType: 'DEPT', customDeptIds: [], remark: '运营', isBuiltin: false, userCount: 1, version: 0,
};
const DEPT_TREE = [{
  deptId: '1', parentId: '0', deptName: '根部门', displayOrder: 1, remark: '', isRoot: true, version: 0,
  createTime: '2027-01-01T10:00:00+08:00', children: [
    {
      deptId: '2', parentId: '1', deptName: '研发部', displayOrder: 1, remark: '', isRoot: false, version: 0,
      createTime: '2027-01-01T10:00:00+08:00', children: [
        { deptId: '4', parentId: '2', deptName: '前端组', displayOrder: 1, remark: '', isRoot: false, version: 0, createTime: '2027-01-01T10:00:00+08:00', children: [] },
      ],
    },
    { deptId: '3', parentId: '1', deptName: '运营部', displayOrder: 2, remark: '', isRoot: false, version: 0, createTime: '2027-01-02T10:00:00+08:00', children: [] },
  ],
}];
const PERMISSION_ITEMS = [
  { menuId: '1', parentId: '0', menuName: '用户管理', menuType: 'MENU', permissionCode: 'sys:user:list' },
  { menuId: '2', parentId: '0', menuName: '角色管理', menuType: 'MENU', permissionCode: 'sys:role:list' },
  { menuId: '3', parentId: '0', menuName: '菜单管理', menuType: 'MENU', permissionCode: 'sys:menu:list' },
];
const SECURITY_POLICY = {
  passwordMinLength: 8, passwordMaxLength: 20, passwordRequiredCategories: 3, passwordExpireDays: 90,
  sessionIdleMinutes: 30, sessionAbsoluteHours: 8, captchaExpireMinutes: 5, loginFailThreshold: 5, loginLockMinutes: 15, version: 0,
};
const OPERATION_LOG = {
  logId: '1001', operateTime: '2027-01-01T10:00:00+08:00', operatorId: '1', operatorAccount: 'a***n', sourceIp: '127.0.0.1',
  moduleType: 'USER', operationType: 'UPDATE', targetType: 'USER', targetId: '2', targetName: '张三', resultStatus: 'SUCCESS',
  changeBefore: '{"realName":"旧"}', changeAfter: '{"realName":"新"}', extraInfo: '{}', failureReason: '',
};
const LOGIN_LOG = {
  logId: '2001', operateTime: '2027-01-01T10:00:00+08:00', loginAccount: 'z***n', eventType: 'LOGIN_SUCCESS',
  sourceIp: '127.0.0.1', resultStatus: 'SUCCESS', failureReason: '', operatorId: '1', operatorAccount: 'a***n',
};
const DICT_TYPE = { dictTypeId: '1', dictCode: 'gender', dictName: '性别', enableStatus: 'ENABLED', remark: '', version: 0 };
const DICT_ITEM = { dictItemId: '1', dictTypeId: '1', itemValue: '1', itemLabel: '男', displayOrder: 1, enableStatus: 'ENABLED', version: 0 };
const PARAM_ITEM = { paramId: '1', paramCode: 'sys.test', paramName: '测试参数', paramValue: 'abc', enableStatus: 'ENABLED', remark: '', version: 0 };

async function installMocks(page) {
  await page.route('**/v1/**', async (route) => {
    const request = route.request();
    const url = new URL(request.url());
    const p = url.pathname;
    const method = request.method();
    const json = (data, status = 200) => route.fulfill(ok(data, status));
    if (p === '/v1/auth/captcha') return json({ captchaId: 'captcha-a11y', imageBase64: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==', expireSeconds: 300 });
    if (p === '/v1/auth/login') {
      const payload = request.postDataJSON() || {};
      if (payload.password !== PASSWORD) return route.fulfill({ status: 400, contentType: 'application/json', body: JSON.stringify({ code: 110002, message: '账号或密码错误', data: null, traceId: 'trace-a11y' }) });
      return json({ token: 'a11y-memory-token', expiresAt: '2027-01-02T18:00:00+08:00', passwordChangeRequired: false, passwordExpired: false, user: { userId: '1', loginAccount: 'admin', realName: '管理员', deptId: '1' } });
    }
    if (p === '/v1/authz/permissions') return json({ permissionCodes: ALL_PERMISSIONS });
    if (p === '/v1/authz/menus') return json({ menus: MENU_TREE });
    if (p === '/v1/authz/data-scope') return json({ all: true, includeSelf: true, deptIds: ['1'] });
    if (p === '/v1/authz/permission-check') return json({ permissionCode: url.searchParams.get('permissionCode') || '', allowed: true });
    if (p === '/v1/authz/data-scope/check') return json({ allowed: true });
    if (p === '/v1/auth/online-sessions') return json({ total: 1, list: [{ userId: '2', loginAccount: 'z***n', loginTime: '2027-01-01T10:00:00+08:00', lastActiveTime: '2027-01-01T10:05:00+08:00', sourceIp: '127.0.0.1' }] });
    if (p === '/v1/auth/security-policy' && method === 'GET') return json(SECURITY_POLICY);
    if (p === '/v1/users' && method === 'GET') return json({ total: 2, list: [USER_ITEM, USER_ITEM_2] });
    if (/^\/v1\/users\/[^/]+\/full-info$/.test(p)) return json({ userId: '2', loginAccount: 'zhangsan', realName: '张三' });
    if (/^\/v1\/users\/[^/]+$/.test(p) && method === 'GET') return json(p.endsWith('/1') ? USER_ITEM : USER_ITEM_2);
    if (p === '/v1/roles' && method === 'GET') return json({ total: 2, list: [ROLE_ADMIN, ROLE_OPS] });
    if (/^\/v1\/roles\/[^/]+$/.test(p) && method === 'GET') return json({ ...(p.endsWith('/1') ? ROLE_ADMIN : ROLE_OPS), permissionItems: PERMISSION_ITEMS });
    if (p === '/v1/menus' && method === 'GET') return json({ menus: MENU_TREE });
    if (p === '/v1/depts' && method === 'GET') return json({ depts: DEPT_TREE });
    if (p === '/v1/audit/operation-logs') return json({ total: 1, totalCapped: false, list: [OPERATION_LOG], nextCursor: null });
    if (p === '/v1/audit/login-logs') return json({ total: 1, totalCapped: false, list: [LOGIN_LOG], nextCursor: null });
    if (p === '/v1/audit/full-accounts') return json({ logType: 'OPERATION_LOG', logId: '1001', operateTime: OPERATION_LOG.operateTime, operatorAccount: 'admin', loginAccount: null });
    if (p === '/v1/dict-types' && method === 'GET') return json({ total: 1, list: [DICT_TYPE] });
    if (/^\/v1\/dict-types\/[^/]+$/.test(p) && method === 'GET') return json(DICT_TYPE);
    if (/^\/v1\/dict-types\/[^/]+\/items$/.test(p) && method === 'GET') return json({ total: 1, list: [DICT_ITEM] });
    if (p === '/v1/params' && method === 'GET') return json({ total: 1, list: [PARAM_ITEM] });
    if (/^\/v1\/params\/[^/]+$/.test(p) && method === 'GET') return json(PARAM_ITEM);
    if (p === '/v1/auth/password/change') return json(null);
    if (p === '/v1/auth/logout') return json(null);
    report.unmatchedRequests.push(`${method} ${p}${url.search}`);
    return json(null);
  });
}

function addFailure(message) {
  report.summary.failedChecks.push(message);
  console.error('CHECK_FAIL', message);
}

async function navigateWithinApp(page, targetPath) {
  await page.evaluate((target) => {
    window.history.pushState({}, '', target);
    window.dispatchEvent(new PopStateEvent('popstate'));
  }, targetPath);
}

async function waitForHeading(page, name) {
  await page.waitForFunction(
    (expected) => Array.from(document.querySelectorAll('h1')).some((el) => (el.textContent || '').trim() === expected),
    name,
    { timeout: 15000 },
  );
}

async function domAudit(page) {
  return page.evaluate(() => {
    const visible = (el) => !!(el.offsetWidth || el.offsetHeight || el.getClientRects().length);
    const h1 = [...document.querySelectorAll('h1')].filter(visible);
    const headings = [...document.querySelectorAll('h1,h2,h3,h4,h5,h6')].filter(visible).map((el) => ({
      level: Number(el.tagName[1]), text: (el.textContent || '').trim().slice(0, 80),
    }));
    const headingSkips = [];
    for (let i = 1; i < headings.length; i += 1) {
      if (headings[i].level > headings[i - 1].level + 1) {
        headingSkips.push(`${headings[i - 1].tag || headings[i - 1].level}->${headings[i].level}:${headings[i].text}`);
      }
    }
    const controls = [...document.querySelectorAll('input,select,textarea')].filter(visible).filter((el) => el.type !== 'hidden' && !el.disabled && el.getAttribute('aria-hidden') !== 'true');
    const unlabeledControls = controls.filter((el) => {
      if ((el.getAttribute('aria-label') || '').trim()) return false;
      const lb = el.getAttribute('aria-labelledby');
      if (lb && lb.split(/\s+/).some((id) => (document.getElementById(id)?.textContent || '').trim())) return false;
      if (el.id && document.querySelector(`label[for="${CSS.escape(el.id)}"]`)) return false;
      if (el.closest('label')) return false;
      if ((el.getAttribute('title') || '').trim()) return false;
      return true;
    }).map((el) => ({ tag: el.tagName, id: el.id, type: el.type || '', name: el.getAttribute('name') || '', placeholder: el.getAttribute('placeholder') || '' }));
    const unnamed = [...document.querySelectorAll('button,[role="button"],a[href]')].filter(visible).filter((el) => {
      const labelledby = el.getAttribute('aria-labelledby');
      const byId = labelledby ? labelledby.split(/\s+/).map((id) => (document.getElementById(id)?.textContent || '').trim()).join(' ') : '';
      const name = ((el.getAttribute('aria-label') || '') || byId || (el.textContent || '') || (el.getAttribute('title') || '')).trim();
      return !name;
    }).map((el) => el.outerHTML.slice(0, 160));
    const imgsWithoutAlt = [...document.images].filter((img) => !img.hasAttribute('alt')).map((img) => img.outerHTML.slice(0, 160));
    const positiveTabindex = [...document.querySelectorAll('[tabindex]')].filter(visible).filter((el) => Number(el.getAttribute('tabindex')) > 0).map((el) => el.outerHTML.slice(0, 140));
    const clickableDivSpan = [...document.querySelectorAll('div,span')].filter(visible).filter((el) => el.matches('[role="button"], [onclick]')).map((el) => el.outerHTML.slice(0, 140));
    return {
      htmlLang: document.documentElement.getAttribute('lang') || '',
      h1Count: h1.length,
      h1Texts: h1.map((el) => (el.textContent || '').trim()),
      headingSkips,
      navCount: [...document.querySelectorAll('nav')].filter(visible).length,
      mainCount: [...document.querySelectorAll('main')].filter(visible).length,
      liveRegionCount: document.querySelectorAll('[aria-live], [role="alert"], [role="status"]').length,
      unlabeledControls,
      unnamedInteractive: unnamed,
      imgsWithoutAlt,
      positiveTabindex,
      clickableDivSpan,
    };
  });
}

async function runAxe(page, label) {
  const results = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa']).analyze();
  const violations = results.violations.map((v) => ({
    id: v.id, impact: v.impact, help: v.help, description: v.description,
    nodes: v.nodes.slice(0, 20).map((n) => ({ target: n.target, failureSummary: n.failureSummary })),
  }));
  report.axe.push({ label, violations });
  for (const v of violations) {
    report.summary.totalViolations += 1;
    if (v.impact === 'serious' || v.impact === 'critical') report.summary.seriousCriticalViolations += 1;
  }
}

async function screenshot(page, name) {
  await page.screenshot({ path: path.join(OUT_DIR, `${name}.png`), fullPage: true });
}

async function auditPage(page, key, heading) {
  const entry = { key, heading, skipped: false };
  try {
    await waitForHeading(page, heading);
    await page.waitForTimeout(300);
    entry.dom = await domAudit(page);
    if (entry.dom.htmlLang.trim() === '') addFailure(`${key}: html lang 缺失`);
    if (entry.dom.h1Count !== 1) addFailure(`${key}: h1 数量=${entry.dom.h1Count}`);
    if (entry.dom.headingSkips.length) addFailure(`${key}: 标题层级跳级 ${entry.dom.headingSkips.join(',')}`);
    if (entry.dom.unlabeledControls.length) addFailure(`${key}: 表单控件缺少可访问名称 ${JSON.stringify(entry.dom.unlabeledControls)}`);
    if (entry.dom.unnamedInteractive.length) addFailure(`${key}: 交互元素缺少可访问名称 ${JSON.stringify(entry.dom.unnamedInteractive)}`);
    if (entry.dom.imgsWithoutAlt.length) addFailure(`${key}: 图片缺少 alt ${JSON.stringify(entry.dom.imgsWithoutAlt)}`);
    if (entry.dom.positiveTabindex.length) addFailure(`${key}: 存在正 tabindex ${JSON.stringify(entry.dom.positiveTabindex)}`);
    if (entry.dom.mainCount < 1) addFailure(`${key}: 缺少可见 main 区域`);
    if (entry.dom.clickableDivSpan.length) addFailure(`${key}: 存在 div/span 模拟按钮 ${JSON.stringify(entry.dom.clickableDivSpan)}`);
    await runAxe(page, key);
    await screenshot(page, key);
  } catch (error) {
    addFailure(`${key}: 审计异常 ${error.message}`);
    entry.error = String(error.message || error);
  }
  report.pages.push(entry);
  return entry;
}

async function keyboardDialogCheck(page, label, open) {
  const result = { label, ok: false };
  try {
    const trigger = await open();
    await page.waitForTimeout(200);
    const activeInDialog = await page.evaluate(() => {
      const dialog = document.querySelector('[role="dialog"]');
      return dialog ? dialog.contains(document.activeElement) : false;
    });
    result.activeInDialogAfterOpen = activeInDialog;
    if (!activeInDialog) addFailure(`${label}: 打开后焦点未进入弹窗`);
    await runAxe(page, `${label}-open`);
    await screenshot(page, `${label}-open`);
    const dialog = page.locator('[role="dialog"]').last();
    const before = await page.evaluate(() => document.activeElement && document.activeElement.outerHTML.slice(0, 120));
    await page.keyboard.press('Tab');
    const afterTab = await page.evaluate(() => document.activeElement && document.activeElement.outerHTML.slice(0, 120));
    const stillInDialog = await page.evaluate(() => {
      const d = document.querySelector('[role="dialog"]');
      return d ? d.contains(document.activeElement) : false;
    });
    result.tabStayedInside = stillInDialog;
    if (!stillInDialog) addFailure(`${label}: Tab 焦点逃出弹窗`);
    await page.keyboard.press('Escape');
    await page.waitForTimeout(200);
    const dialogCountAfter = await page.locator('[role="dialog"]').count();
    result.closedByEsc = dialogCountAfter === 0;
    if (dialogCountAfter !== 0) addFailure(`${label}: Esc 未关闭弹窗`);
    let returned = false;
    if (trigger) {
      returned = await trigger.evaluate((el) => el === document.activeElement).catch(() => false);
    }
    result.focusReturned = returned;
    if (!returned) addFailure(`${label}: 关闭后焦点未返回触发元素`);
    result.ok = activeInDialog && stillInDialog && dialogCountAfter === 0 && returned;
  } catch (error) {
    result.error = String(error.message || error);
    addFailure(`${label}: 键盘弹窗检查异常 ${error.message}`);
  }
  report.keyboardFlows.push(result);
  return result;
}

async function focusStyle(page) {
  return page.evaluate(() => {
    const el = document.activeElement;
    if (!el) return null;
    const s = getComputedStyle(el);
    return { tag: el.tagName, id: el.id, text: (el.textContent || el.getAttribute('aria-label') || '').trim().slice(0, 60), outlineStyle: s.outlineStyle, outlineWidth: s.outlineWidth, boxShadow: s.boxShadow };
  });
}

(async () => {
  const browser = await chromium.launch({ headless: true });
  const context = await browser.newContext({ viewport: { width: 1366, height: 900 }, locale: 'zh-CN' });
  const page = await context.newPage();
  page.setDefaultTimeout(15000);
  page.on('console', (msg) => {
    if (msg.type() === 'error') report.consoleErrors.push(msg.text());
  });
  page.on('pageerror', (err) => report.consoleErrors.push(`pageerror: ${err.message}`));
  await installMocks(page);

  // 1) Login page + keyboard login + privacy dialog
  await page.goto(`${BASE_URL}/login`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#loginAccount');
  await page.waitForTimeout(400);
  await auditPage(page, 'P01-login', '登录');

  // Privacy dialog keyboard check
  await keyboardDialogCheck(page, 'P01-privacy-dialog', async () => {
    const privacyLink = page.locator('.privacy-link');
    await privacyLink.focus();
    await page.keyboard.press('Enter');
    await page.waitForSelector('[role="dialog"]');
    return privacyLink;
  });

  // Keyboard login flow: tab to account, fill via keyboard, verify password field, captcha, privacy checkbox, submit
  const loginFlow = { label: 'P01-keyboard-login', steps: [] };
  try {
    await page.locator('#loginAccount').focus();
    await page.keyboard.type('admin');
    const f1 = await focusStyle(page);
    await page.keyboard.press('Tab');
    const f2 = await focusStyle(page);
    await page.keyboard.type(PASSWORD);
    await page.locator('#captchaCode').focus();
    await page.keyboard.type('ABCD');
    await page.locator('#agreePrivacy').focus();
    await page.keyboard.press('Space');
    const agreed = await page.locator('#agreePrivacy').isChecked();
    if (!agreed) addFailure('P01-keyboard-login: 空格未勾选隐私同意');
    const submit = page.getByRole('button', { name: '登录', exact: true });
    await submit.focus();
    const f3 = await focusStyle(page);
    await page.keyboard.press('Enter');
    await page.waitForFunction(() => !window.location.pathname.endsWith('/login'), null, { timeout: 15000 });
    await waitForHeading(page, '用户管理');
    loginFlow.ok = true;
    loginFlow.focusedStyles = [f1, f2, f3];
  } catch (error) {
    loginFlow.ok = false;
    loginFlow.error = String(error.message || error);
    addFailure(`P01-keyboard-login: ${error.message}`);
  }
  report.keyboardFlows.push(loginFlow);

  // Sidebar keyboard navigation check
  const sidebarFlow = { label: 'sidebar-keyboard-navigation', ok: false };
  try {
    const link = page.getByRole('navigation', { name: '主导航' }).getByRole('link', { name: '角色管理' });
    await link.focus();
    await page.keyboard.press('Enter');
    await waitForHeading(page, '角色管理');
    sidebarFlow.currentAfterEnter = await page.getByRole('navigation', { name: '主导航' }).locator('[aria-current="page"]').first().textContent();
    sidebarFlow.ok = (sidebarFlow.currentAfterEnter || '').includes('角色管理');
    if (!sidebarFlow.ok) addFailure('sidebar-keyboard-navigation: 回车后 aria-current 未指向角色管理');
  } catch (error) {
    sidebarFlow.error = String(error.message || error);
    addFailure(`sidebar-keyboard-navigation: ${error.message}`);
  }
  report.keyboardFlows.push(sidebarFlow);

  // 2) Pages
  const pages = [
    ['/users', 'P03-user', '用户管理'],
    ['/roles', 'P04-role', '角色管理'],
    ['/menus', 'P05-menu', '菜单管理'],
    ['/depts', 'P06-dept', '部门管理'],
    ['/sessions', 'P07-session', '在线会话'],
    ['/security-policy', 'P08-security-policy', '安全策略'],
    ['/audit', 'P11-audit', '审计日志'],
    ['/dicts', 'P09-dict', '字典管理'],
    ['/params', 'P10-param', '参数管理'],
    ['/password', 'P02-password', '修改密码'],
    ['/forbidden', 'P12-forbidden', '无权限访问'],
  ];
  for (const [route, key, heading] of pages) {
    try {
      await navigateWithinApp(page, route);
      await page.waitForTimeout(200);
      await auditPage(page, key, heading);
    } catch (error) {
      addFailure(`${key}: 导航失败 ${error.message}`);
    }
  }

  // 3) Key overlay keyboard/focus flows per page
  await navigateWithinApp(page, '/users');
  await waitForHeading(page, '用户管理');
  await keyboardDialogCheck(page, 'P03-user-create-drawer', async () => {
    const btn = page.getByRole('button', { name: '新增用户' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });

  await navigateWithinApp(page, '/roles');
  await waitForHeading(page, '角色管理');
  await keyboardDialogCheck(page, 'P04-role-create-drawer', async () => {
    const btn = page.getByRole('button', { name: '新增角色' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });

  await navigateWithinApp(page, '/menus');
  await waitForHeading(page, '菜单管理');
  await keyboardDialogCheck(page, 'P05-menu-create-drawer', async () => {
    const btn = page.getByRole('button', { name: '新增菜单节点' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });

  await navigateWithinApp(page, '/depts');
  await waitForHeading(page, '部门管理');
  await keyboardDialogCheck(page, 'P06-dept-create-drawer', async () => {
    const btn = page.getByRole('button', { name: '新增部门' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });

  await navigateWithinApp(page, '/dicts');
  await waitForHeading(page, '字典管理');
  await keyboardDialogCheck(page, 'P09-dict-create-drawer', async () => {
    const btn = page.getByRole('button', { name: '新增字典类型' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });

  await navigateWithinApp(page, '/params');
  await waitForHeading(page, '参数管理');
  await keyboardDialogCheck(page, 'P10-param-create-drawer', async () => {
    const btn = page.getByRole('button', { name: '新增参数' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });

  await navigateWithinApp(page, '/audit');
  await waitForHeading(page, '审计日志');
  try {
    await page.locator('#auditOperatorAccountFilter').fill('admin');
    await page.getByRole('button', { name: '查询', exact: true }).click();
    await page.waitForSelector('.audit-chip');
    await runAxe(page, 'P11-audit-filter-chips-active');
    await screenshot(page, 'P11-audit-filter-chips-active');
  } catch (error) {
    addFailure(`P11-audit-filter-chips-active: ${error.message}`);
  }
  await keyboardDialogCheck(page, 'P11-audit-detail-drawer', async () => {
    const btn = page.getByRole('button', { name: '详情' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });
  // Copy toast + full account dialog within operation audit detail
  try {
    await page.getByRole('button', { name: '详情' }).first().click();
    await page.waitForSelector('[role="dialog"]');
    const copyBtn = page.locator('button[aria-label="复制变更前值 JSON"]');
    await copyBtn.click();
    await page.waitForSelector('.audit-copy-toast');
    await runAxe(page, 'P11-audit-copy-toast');
    await screenshot(page, 'P11-audit-copy-toast');
    await page.locator('button[aria-label="关闭复制提示"]').click();
    await page.getByRole('button', { name: '查看完整操作人账号' }).click();
    await page.waitForSelector('#audit-full-account-title');
    await page.waitForTimeout(300);
    await runAxe(page, 'P11-full-account-dialog');
    await screenshot(page, 'P11-full-account-dialog');
    await page.keyboard.press('Escape');
    await page.waitForTimeout(200);
    if (await page.locator('#audit-full-account-title').count()) {
      addFailure('P11-full-account-dialog: Esc 未关闭完整账号弹窗');
    }
    await page.keyboard.press('Escape');
    await page.waitForTimeout(200);
    if (await page.locator('[role="dialog"]').count()) {
      addFailure('P11-audit-detail-drawer: 关闭完整账号弹窗后 Esc 未关闭详情抽屉');
    }
  } catch (error) {
    addFailure(`P11-audit-copy-full-account: ${error.message}`);
  }
  await keyboardDialogCheck(page, 'P11-audit-export-dialog', async () => {
    const btn = page.getByRole('button', { name: '导出 CSV' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });

  await navigateWithinApp(page, '/forbidden');
  await waitForHeading(page, '无权限访问');
  await keyboardDialogCheck(page, 'P12-forbidden-logout-dialog', async () => {
    const btn = page.locator('main').getByRole('button', { name: '退出登录' }).first();
    await btn.click();
    await page.waitForSelector('[role="dialog"]');
    return btn;
  });

  // Audit login tab + detail drawer (second audit tab)
  await navigateWithinApp(page, '/audit');
  await waitForHeading(page, '审计日志');
  try {
    await page.getByRole('tab', { name: /登录日志/ }).click();
    await page.waitForTimeout(300);
    await auditPage(page, 'P11-audit-login-tab', '审计日志');
    try {
      await page.locator('#auditLoginAccountFilter').fill('zhangsan');
      await page.getByRole('button', { name: '查询', exact: true }).click();
      await page.waitForSelector('.audit-chip');
      await runAxe(page, 'P11-audit-login-filter-chips-active');
      await screenshot(page, 'P11-audit-login-filter-chips-active');
      await page.getByRole('button', { name: '清除全部筛选' }).click();
      await page.waitForTimeout(200);
    } catch (error) {
      addFailure(`P11-audit-login-filter-chips-active: ${error.message}`);
    }
    await keyboardDialogCheck(page, 'P11-audit-login-detail-drawer', async () => {
      const btn = page.getByRole('button', { name: '详情' }).first();
      await btn.click();
      await page.waitForSelector('[role="dialog"]');
      return btn;
    });
    await page.getByRole('button', { name: '详情' }).first().click();
    await page.waitForSelector('[role="dialog"]');
    await page.getByRole('button', { name: '复制详情文本' }).click();
    await page.waitForSelector('.audit-copy-toast');
    await runAxe(page, 'P11-audit-login-copy-toast');
    await screenshot(page, 'P11-audit-login-copy-toast');
    await page.locator('button[aria-label="关闭复制提示"]').click();
    await page.getByRole('button', { name: '查看完整账号' }).click();
    await page.waitForSelector('#audit-full-account-title');
    await page.waitForTimeout(300);
    await runAxe(page, 'P11-audit-login-full-account-dialog');
    await screenshot(page, 'P11-audit-login-full-account-dialog');
    await page.keyboard.press('Escape');
    await page.waitForTimeout(200);
    await page.keyboard.press('Escape');
    await page.waitForTimeout(200);
    if (await page.locator('[role="dialog"]').count()) {
      addFailure('P11-audit-login-detail-drawer: 关闭登录完整账号弹窗后 Esc 未关闭详情抽屉');
    }
  } catch (error) {
    addFailure(`P11-audit-login-tab: ${error.message}`);
  }

  // Focus indicator sample on every page for keyboard tabbing (first 8 tabs)
  const tabStops = [];
  try {
    await navigateWithinApp(page, '/users');
    await waitForHeading(page, '用户管理');
    await page.locator('body').click({ position: { x: 2, y: 2 } });
    await page.evaluate(() => document.activeElement && document.activeElement.blur());
    for (let i = 0; i < 8; i += 1) {
      await page.keyboard.press('Tab');
      const info = await page.evaluate(() => {
        const el = document.activeElement;
        if (!el) return null;
        const chain = [];
        let cur = el;
        for (let depth = 0; depth < 4 && cur; depth += 1) {
          const s = getComputedStyle(cur);
          chain.push({
            tag: cur.tagName, cls: typeof cur.className === 'string' ? cur.className.slice(0, 40) : '',
            outlineStyle: s.outlineStyle, outlineWidth: s.outlineWidth, boxShadow: s.boxShadow,
          });
          cur = cur.parentElement;
        }
        return {
          tag: el.tagName, id: el.id || '', text: (el.textContent || el.getAttribute('aria-label') || '').trim().slice(0, 40),
          focusVisible: el.matches(':focus-visible'), chain,
        };
      });
      tabStops.push(info);
    }
  } catch (error) {
    addFailure(`focus-indicator-sample: ${error.message}`);
  }
  report.keyboardFlows.push({ label: 'focus-indicator-sample', tabStops });
  for (const stop of tabStops) {
    if (!stop) continue;
    const hasIndicator = (stop.chain || []).some((s) => {
      const outline = s.outlineStyle !== 'none' && s.outlineWidth !== '0px' && s.outlineStyle !== '';
      const shadow = s.boxShadow && s.boxShadow !== 'none';
      return outline || shadow;
    });
    if (!hasIndicator) addFailure(`focus-indicator-sample: 元素缺少可见焦点指示 ${JSON.stringify(stop)}`);
  }

  await browser.close();
  fs.writeFileSync(path.join(OUT_DIR, 'a11y-report.json'), JSON.stringify(report, null, 2));
  console.log(JSON.stringify({ summary: report.summary, pages: report.pages.map((p) => p.key), axe: report.axe.map((a) => ({ label: a.label, count: a.violations.length, seriousCritical: a.violations.filter((v) => v.impact === 'serious' || v.impact === 'critical').map((v) => v.id) })), unmatched: report.unmatchedRequests, consoleErrors: report.consoleErrors.slice(0, 10) }, null, 2));
  process.exit(report.summary.failedChecks.length > 0 || report.summary.seriousCriticalViolations > 0 ? 1 : 0);
})().catch((error) => {
  console.error(error);
  process.exit(2);
});
