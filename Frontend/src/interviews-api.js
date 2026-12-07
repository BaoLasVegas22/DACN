import { z } from 'zod';
import { AuthApiError, request, requestWithCsrf } from './auth-api.js';
const interview = z.object({ id: z.number(), applicationId: z.number(), jobId: z.number(), jobTitle: z.string(), companyName: z.string(), candidateName: z.string(), candidateEmail: z.string(), scheduledAt: z.string(), mode: z.string(), location: z.string().nullable(), note: z.string().nullable(), status: z.enum(['INVITED', 'CONFIRMED', 'DECLINED', 'CANCELLED']) });
export async function getMyInterviews() { const value = z.array(interview).safeParse(await request('/api/interviews')); if (!value.success) throw new AuthApiError('Lịch phỏng vấn chưa thể hiển thị.', 'INVALID_RESPONSE'); return value.data; }
export async function updateInterviewStatus(id, status) { return interview.parse(await requestWithCsrf(`/api/interviews/${Number(id)}/status`, { status }, 'PATCH')); }
