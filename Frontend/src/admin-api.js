import { z } from 'zod';
import { AuthApiError, request, requestWithCsrf } from './auth-api.js';
const user = z.object({ id: z.string(), fullName: z.string(), email: z.string(), accountType: z.string(), status: z.string(), createdAt: z.string() });
const job = z.object({ id: z.number(), title: z.string(), companyName: z.string(), location: z.string(), published: z.boolean(), createdAt: z.string() });
const report = z.object({ users: z.number(), candidates: z.number(), employers: z.number(), companies: z.number(), jobs: z.number(), publishedJobs: z.number(), applications: z.number() });
function parse(value, schema) { const result = schema.safeParse(value); if (!result.success) throw new AuthApiError('Dữ liệu quản trị chưa thể hiển thị.', 'INVALID_RESPONSE'); return result.data; }
export async function getAdminUsers() { return parse(await request('/api/admin/users'), z.array(user)); }
export async function activateAdminUser(id) { return parse(await requestWithCsrf(`/api/admin/users/${id}/activate`, {}, 'PATCH'), user); }
export async function getAdminJobs() { return parse(await request('/api/admin/moderation/jobs'), z.array(job)); }
export async function updateJobModeration(id, published) { return parse(await requestWithCsrf(`/api/admin/moderation/jobs/${id}?published=${published}`, {}, 'PATCH'), job); }
export async function getAdminReport() { return parse(await request('/api/admin/reports'), report); }
const setting = z.object({ key: z.string(), value: z.string(), updatedAt: z.string() });
const log = z.object({ id: z.number(), actorEmail: z.string(), action: z.string(), targetType: z.string(), targetId: z.string().nullable(), details: z.string().nullable(), createdAt: z.string() });
export async function getAdminSettings() { return parse(await request('/api/admin/config'), z.array(setting)); }
export async function saveAdminSetting(key, value) { return parse(await requestWithCsrf(`/api/admin/config/${encodeURIComponent(key)}`, { value }, 'PUT'), setting); }
export async function getAdminLogs() { return parse(await request('/api/admin/logs'), z.array(log)); }
