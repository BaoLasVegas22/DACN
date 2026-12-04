import { z } from 'zod';
import { AuthApiError, request, requestWithCsrf } from './auth-api.js';

const status = z.enum(['SUBMITTED', 'REVIEWING', 'INTERVIEW', 'ACCEPTED', 'REJECTED', 'WITHDRAWN']);
const application = z.object({
  id: z.number().int().positive(), jobId: z.number().int().positive(), jobTitle: z.string(), companyName: z.string(),
  candidateName: z.string(), candidateEmail: z.string().email(), status, coverLetter: z.string().nullable(),
  resumeUrl: z.string().nullable(), createdAt: z.string(), updatedAt: z.string(),
});

function parse(data) {
  const result = z.array(application).safeParse(data);
  if (!result.success) throw new AuthApiError('Dữ liệu đơn ứng tuyển chưa thể hiển thị.', 'INVALID_RESPONSE');
  return result.data;
}

export async function getMyApplications() { return parse(await request('/api/applications')); }
export async function applyForJob(jobId, fields = {}) {
  const data = await requestWithCsrf(`/api/applications/jobs/${Number(jobId)}`, {
    coverLetter: fields.coverLetter?.trim() || null, resumeUrl: fields.resumeUrl?.trim() || null,
  });
  return application.parse(data);
}
export async function withdrawApplication(id) {
  await requestWithCsrf(`/api/applications/${Number(id)}`, undefined, 'DELETE');
}
