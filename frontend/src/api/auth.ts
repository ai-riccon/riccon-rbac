import { z } from 'zod';

import { request } from '@/api/http';

export const captchaResponseSchema = z.object({
  captchaId: z.string().min(1),
  imageBase64: z.string().min(1),
  expireSeconds: z.number().int().positive(),
});

export type CaptchaResponse = z.infer<typeof captchaResponseSchema>;

export const loginUserSchema = z.object({
  userId: z.string().min(1),
  loginAccount: z.string(),
  realName: z.string(),
  deptId: z.string().min(1),
});

export type LoginUser = z.infer<typeof loginUserSchema>;

export const loginResponseSchema = z.object({
  token: z.string().min(1),
  expiresAt: z.string().min(1),
  passwordChangeRequired: z.boolean(),
  passwordExpired: z.boolean(),
  user: loginUserSchema,
});

export type LoginResponse = z.infer<typeof loginResponseSchema>;

export type LoginRequest = {
  loginAccount: string;
  password: string;
  captchaId?: string;
  captchaCode?: string;
};

export function createCaptcha(): Promise<CaptchaResponse> {
  return request<CaptchaResponse>(
    {
      method: 'post',
      url: '/v1/auth/captcha',
    },
    captchaResponseSchema,
  );
}

export function login(requestBody: LoginRequest): Promise<LoginResponse> {
  return request<LoginResponse>(
    {
      method: 'post',
      url: '/v1/auth/login',
      data: requestBody,
    },
    loginResponseSchema,
  );
}
