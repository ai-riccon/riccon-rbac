export const FORBIDDEN_LOADING_TEXT = '正在校验访问权限…';
export const FORBIDDEN_TITLE = '无权限访问';
export const FORBIDDEN_NO_MENU_DESCRIPTION = '当前账号暂无可访问的管理菜单。你仍可修改本人密码或退出登录。';
export const FORBIDDEN_NO_TARGET_REASON = '当前账号暂无可访问的管理页面';
export const FORBIDDEN_LOGOUT_TITLE = '退出登录？';
export const FORBIDDEN_LOGOUT_BODY = '退出后当前会话将立即失效，需要重新登录才能继续使用。';

/**
 * 解析 P12 返回按钮的确定性落点：优先本次会话最近可用站内路由，其次首个可见叶子菜单；
 * 两者均不可用时返回 null，由页面禁用按钮并展示原因。
 */
export function resolveReturnTarget(
  lastAvailableRoute?: string | null,
  firstVisibleLeafRoute?: string | null,
): string | null {
  const last = typeof lastAvailableRoute === 'string' ? lastAvailableRoute.trim() : '';
  if (last.length > 0) {
    return last;
  }
  const first = typeof firstVisibleLeafRoute === 'string' ? firstVisibleLeafRoute.trim() : '';
  return first.length > 0 ? first : null;
}

/**
 * 构造 P12 默认说明文案；缺少权限标识时省略示例片段。
 */
export function buildForbiddenDescription(missingPermission?: string | null): string {
  const code = typeof missingPermission === 'string' ? missingPermission.trim() : '';
  const example = code.length > 0 ? `，例如 ${code}` : '';
  return `当前账号缺少访问该页面所需的权限${example}。如需访问，请联系管理员为你的角色授予对应权限。`;
}
