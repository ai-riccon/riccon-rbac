import type { AxiosRequestConfig, AxiosResponse } from 'axios';
import { vi } from 'vitest';

export function response(
  data: unknown,
  status = 200,
  headers: Record<string, string> = {},
): AxiosResponse {
  return {
    data,
    status,
    statusText: '',
    headers: headers as AxiosResponse['headers'],
    config: {} as AxiosResponse['config'],
  };
}

export function jsonBlob(payload: unknown): Blob {
  return new Blob([JSON.stringify(payload)], { type: 'application/json' });
}

export function csvBlob(text: string): Blob {
  return new Blob([text], { type: 'text/csv; charset=UTF-8' });
}

export function headerOf(config: AxiosRequestConfig, name: string): string | undefined {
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

export function stubDownload(): { downloads: string[]; restore: () => void } {
  const downloads: string[] = [];
  const originalCreate = URL.createObjectURL;
  const originalRevoke = URL.revokeObjectURL;
  const originalClick = HTMLAnchorElement.prototype.click;
  URL.createObjectURL = vi.fn(() => 'blob:audit-export');
  URL.revokeObjectURL = vi.fn();
  HTMLAnchorElement.prototype.click = function click(this: HTMLAnchorElement) {
    downloads.push(this.download);
  };
  return {
    downloads,
    restore: () => {
      URL.createObjectURL = originalCreate;
      URL.revokeObjectURL = originalRevoke;
      HTMLAnchorElement.prototype.click = originalClick;
    },
  };
}

export type AuditAdapter = (config: AxiosRequestConfig) => Promise<AxiosResponse>;
