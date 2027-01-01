import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';

import { createCaptcha, login } from '@/api/auth';
import { apiClient, BusinessError, clearMemoryToken } from '@/api/http';

function envelope(code: number, message: string, data: unknown, traceId = 'trace-api') {
  return { code, message, data, traceId };
}

function installAdapter(
  handler: (config: AxiosRequestConfig) => Promise<AxiosResponse> | AxiosResponse,
): void {
  apiClient.defaults.adapter = async (config) => {
    const result = await handler(config);
    return {
      ...result,
      statusText: '',
      headers: result.headers ?? {},
      config,
    } as AxiosResponse;
  };
}

function response(data: unknown, status: number): AxiosResponse {
  return { data, status, statusText: '', headers: {}, config: {} as AxiosResponse['config'] };
}

describe('认证接口模块', () => {
  afterEach(() => {
    clearMemoryToken();
    apiClient.defaults.adapter = undefined;
  });

  it('createCaptcha 调用 POST /v1/auth/captcha 并校验响应字段', async () => {
    let method: string | undefined;
    let url: string | undefined;
    installAdapter((config) => {
      method = config.method;
      url = config.url;
      return response(
        envelope(0, 'success', {
          captchaId: 'captcha-1',
          imageBase64: 'iVBORw0KGgo=',
          expireSeconds: 300,
        }),
        200,
      );
    });

    const result = await createCaptcha();

    expect(method).toBe('post');
    expect(url).toBe('/v1/auth/captcha');
    expect(result).toEqual({
      captchaId: 'captcha-1',
      imageBase64: 'iVBORw0KGgo=',
      expireSeconds: 300,
    });
  });

  it('login 以 camelCase 提交请求并返回登录响应', async () => {
    let sentBody: unknown;
    installAdapter((config) => {
      sentBody = JSON.parse(String(config.data));
      return response(
        envelope(0, 'success', {
          token: 'token-1',
          expiresAt: '2027-01-01T18:00:00+08:00',
          passwordChangeRequired: false,
          passwordExpired: false,
          user: { userId: '1', loginAccount: 'z***n', realName: '张*', deptId: '1' },
        }),
        200,
      );
    });

    const result = await login({
      loginAccount: 'zhangsan',
      password: 'secret-value',
      captchaId: 'captcha-1',
      captchaCode: 'AB12',
    });

    expect(sentBody).toEqual({
      loginAccount: 'zhangsan',
      password: 'secret-value',
      captchaId: 'captcha-1',
      captchaCode: 'AB12',
    });
    expect(result.token).toBe('token-1');
    expect(result.user.loginAccount).toBe('z***n');
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });

  it('登录接口返回 110002 时抛出业务异常', async () => {
    installAdapter(() => response(envelope(110002, '账号或密码错误', null), 401));

    await expect(
      login({ loginAccount: 'zhangsan', password: 'bad', captchaId: 'captcha-1', captchaCode: 'AB12' }),
    ).rejects.toSatisfy((error: unknown) => {
      expect(error).toBeInstanceOf(BusinessError);
      expect((error as BusinessError).code).toBe(110002);
      return true;
    });
  });
});
