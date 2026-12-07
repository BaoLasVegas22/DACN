import { z } from 'zod';
import { AuthApiError, request, requestWithCsrf } from './auth-api.js';

const profile = z.object({ id: z.string(), fullName: z.string(), email: z.string(), desiredTitle: z.string().nullable(), phone: z.string().nullable(), location: z.string().nullable(), skills: z.string().nullable(), bio: z.string().nullable(), updatedAt: z.string().nullable() });
const cv = z.object({ id: z.number().int().positive(), fileName: z.string(), fileUrl: z.string().nullable(), defaultCv: z.boolean(), createdAt: z.string() });
function parse(value, schema, message) { const result = schema.safeParse(value); if (!result.success) throw new AuthApiError(message, 'INVALID_RESPONSE'); return result.data; }
export async function getCandidateProfile() { return parse(await request('/api/candidate/profile'), profile, 'Hồ sơ ứng viên chưa thể hiển thị.'); }
export async function saveCandidateProfile(payload) { return parse(await requestWithCsrf('/api/candidate/profile', payload, 'PUT'), profile, 'Hồ sơ chưa được lưu.'); }
export async function getCandidateCvs() { return parse(await request('/api/candidate/cvs'), z.array(cv), 'Danh sách CV chưa thể hiển thị.'); }
export async function addCandidateCv(payload) { return parse(await requestWithCsrf('/api/candidate/cvs', payload), cv, 'CV chưa được thêm.'); }
export async function uploadCandidateCv(file) {
  const csrf = await request('/api/auth/csrf'); const body = new FormData(); body.append('file', file);
  return parse(await request('/api/candidate/cvs/upload', { method: 'POST', headers: { [csrf.headerName]: csrf.token }, body }), cv, 'CV chưa được tải lên.');
}
export async function deleteCandidateCv(id) { await requestWithCsrf(`/api/candidate/cvs/${Number(id)}`, undefined, 'DELETE'); }
export async function setDefaultCandidateCv(id) { return parse(await requestWithCsrf(`/api/candidate/cvs/${Number(id)}/default`, {}, 'PUT'), cv, 'Chưa thể chọn CV mặc định.'); }
