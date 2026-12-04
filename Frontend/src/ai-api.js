import { z } from 'zod';
import { AuthApiError, request, requestWithCsrf } from './auth-api.js';
const recommendation = z.object({ jobId: z.number(), title: z.string(), companyName: z.string(), location: z.string(), matchScore: z.number(), matchedSkills: z.array(z.string()) });
export async function getRecommendations() { const result = z.array(recommendation).safeParse(await request('/api/ai/recommendations')); if (!result.success) throw new AuthApiError('Gợi ý việc làm chưa thể hiển thị.', 'INVALID_RESPONSE'); return result.data; }

const cvSuggestion = z.object({ suggestion: z.string().min(1) });
export async function rewriteCvForJob(cvText, jobDescription) {
  const body = z.object({ cvText: z.string().trim().min(30).max(12000), jobDescription: z.string().trim().min(20).max(12000) })
    .parse({ cvText, jobDescription });
  const result = cvSuggestion.safeParse(await requestWithCsrf('/api/ai/cv-assistant', body));
  if (!result.success) throw new AuthApiError('Phản hồi từ trợ lý CV chưa hợp lệ.', 'INVALID_RESPONSE');
  return result.data.suggestion;
}
