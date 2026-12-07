import { z } from 'zod';
import { registrationPayloadSchema } from './registration.js';
import { loginSchema, loginAccountTypeSchema } from './login.js';

const csrfSchema = z.object({ token: z.string().min(1), headerName: z.literal('X-CSRF-TOKEN') });
const errorSchema = z.object({
  code: z.string(), message: z.string(), fieldErrors: z.record(z.string(), z.string()).optional(),
});
const registrationResponseSchema = z.object({ message: z.string(), verificationRequired: z.literal(true) });
const verificationTokenSchema = z.string().regex(/^[A-Za-z0-9_-]{43}$/);
const messageResponseSchema = z.object({ message: z.string() });
const authenticatedUserSchema = z.object({
  id: z.string().min(1), fullName: z.string().min(1), email: z.string().min(1), accountType: loginAccountTypeSchema,
});
const loginResponseSchema = z.object({ message: z.string(), user: authenticatedUserSchema });

export class AuthApiError extends Error {
  constructor(message, code, fieldErrors = {}) {
    super(message);
    this.name = 'AuthApiError';
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

export async function request(url, options) {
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

export async function requestWithCsrf(path, payload, method = 'POST') {
  const result = csrfSchema.safeParse(await request('/api/auth/csrf'));
  if (!result.success) throw new AuthApiError('Chưa thể khởi tạo phiên. Vui lòng tải lại trang.', 'INVALID_CSRF_RESPONSE');
  return request(path, {
    method,
    headers: { 'Content-Type': 'application/json', [result.data.headerName]: result.data.token },
    body: JSON.stringify(payload),
  });
}

export async function registerAccount(payload) {
  const fields = registrationPayloadSchema.parse(payload);
  const response = registrationResponseSchema.safeParse(await requestWithCsrf('/api/auth/register', fields));
  if (!response.success) throw new AuthApiError('Phản hồi đăng ký không hợp lệ. Vui lòng liên hệ hỗ trợ trước khi thử lại.', 'INVALID_RESPONSE');
  return response.data;
}

export async function verifyEmail(token) {
  const value = verificationTokenSchema.safeParse(token);
  if (!value.success) throw new AuthApiError('Liên kết xác thực không hợp lệ.', 'INVALID_VERIFICATION_TOKEN');
  const response = messageResponseSchema.safeParse(await requestWithCsrf('/api/auth/verify-email', { token: value.data }));
  if (!response.success) throw new AuthApiError('Phản hồi xác thực không hợp lệ. Vui lòng liên hệ hỗ trợ.', 'INVALID_RESPONSE');
  return response.data;
}

export async function resendVerification(email) {
  const value = z.string().email().max(254).safeParse(email.trim());
  if (!value.success) throw new AuthApiError('Địa chỉ email không đúng định dạng.', 'INVALID_EMAIL');
  const response = messageResponseSchema.safeParse(await requestWithCsrf('/api/auth/resend-verification', { email: value.data }));
  if (!response.success) throw new AuthApiError('Phản hồi gửi lại email không hợp lệ.', 'INVALID_RESPONSE');
  return response.data;
}
export async function forgotPassword(email) { const value = z.string().email().max(254).safeParse(email.trim()); if (!value.success) throw new AuthApiError('Địa chỉ email không đúng định dạng.', 'INVALID_EMAIL'); return messageResponseSchema.parse(await requestWithCsrf('/api/auth/forgot-password', { email: value.data })); }
export async function resetPassword(token, password) { const value = z.object({ token: z.string().regex(/^[A-Za-z0-9_-]{43}$/), password: z.string().min(6).max(1024) }).parse({ token, password }); return messageResponseSchema.parse(await requestWithCsrf('/api/auth/reset-password', value)); }

export async function loginAccount(payload) {
  const fields = loginSchema.parse(payload);
  const response = loginResponseSchema.safeParse(await requestWithCsrf('/api/auth/login', fields));
  if (!response.success) throw new AuthApiError('Phản hồi đăng nhập không hợp lệ. Vui lòng tải lại trang để kiểm tra phiên.', 'INVALID_RESPONSE');
  return response.data;
}

export async function getCurrentAccount() {
  let data;
  try {
    data = await request('/api/auth/me');
  } catch (error) {
    if (error instanceof AuthApiError && error.code === 'AUTHENTICATION_REQUIRED') return null;
    throw error;
  }
  const response = authenticatedUserSchema.safeParse(data);
  if (!response.success) throw new AuthApiError('Không thể đọc thông tin tài khoản. Vui lòng thử lại.', 'INVALID_RESPONSE');
  return response.data;
}

export async function logoutAccount() {
  const response = messageResponseSchema.safeParse(await requestWithCsrf('/api/auth/logout', {}));
  if (!response.success) throw new AuthApiError('Chưa thể xác nhận đăng xuất. Vui lòng tải lại trang để kiểm tra phiên.', 'INVALID_RESPONSE');
  return response.data;
}
