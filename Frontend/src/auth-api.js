import { z } from 'zod';
import { registrationPayloadSchema } from './registration.js';

const csrfSchema = z.object({ token: z.string().min(1), headerName: z.literal('X-CSRF-TOKEN') });
const errorSchema = z.object({
  code: z.string(), message: z.string(), fieldErrors: z.record(z.string(), z.string()).optional(),
});
const registrationResponseSchema = z.object({ message: z.string(), verificationRequired: z.literal(true) });
const verificationTokenSchema = z.string().regex(/^[A-Za-z0-9_-]{43}$/);
const messageResponseSchema = z.object({ message: z.string() });

export class AuthApiError extends Error {
  constructor(message, code, fieldErrors = {}) {
    super(message);
    this.name = 'AuthApiError';
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

async function request(url, options) {
  let response;
  try {
    response = await fetch(url, { credentials: 'same-origin', cache: 'no-store', ...options });
  } catch {
    throw new AuthApiError('Không thể kết nối máy chủ. Vui lòng thử lại sau.', 'NETWORK_ERROR');
  }
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    const error = errorSchema.safeParse(data);
    if (error.success) {
      throw new AuthApiError(error.data.message, error.data.code, error.data.fieldErrors);
    }
    throw new AuthApiError('Máy chủ đang gặp sự cố. Vui lòng thử lại sau.', 'SERVER_ERROR');
  }
  return data;
}

async function postWithCsrf(path, payload) {
  const result = csrfSchema.safeParse(await request('/api/auth/csrf'));
  if (!result.success) throw new AuthApiError('Chưa thể khởi tạo phiên. Vui lòng tải lại trang.', 'INVALID_CSRF_RESPONSE');
  return request(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', [result.data.headerName]: result.data.token },
    body: JSON.stringify(payload),
  });
}

export async function registerAccount(payload) {
  const fields = registrationPayloadSchema.parse(payload);
  const response = registrationResponseSchema.safeParse(await postWithCsrf('/api/auth/register', fields));
  if (!response.success) throw new AuthApiError('Phản hồi đăng ký không hợp lệ. Vui lòng liên hệ hỗ trợ trước khi thử lại.', 'INVALID_RESPONSE');
  return response.data;
}

export async function verifyEmail(token) {
  const value = verificationTokenSchema.safeParse(token);
  if (!value.success) throw new AuthApiError('Liên kết xác thực không hợp lệ.', 'INVALID_VERIFICATION_TOKEN');
  const response = messageResponseSchema.safeParse(await postWithCsrf('/api/auth/verify-email', { token: value.data }));
  if (!response.success) throw new AuthApiError('Phản hồi xác thực không hợp lệ. Vui lòng liên hệ hỗ trợ.', 'INVALID_RESPONSE');
  return response.data;
}
