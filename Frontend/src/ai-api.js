import { z } from 'zod';
import { AuthApiError, request } from './auth-api.js';
const recommendation = z.object({ jobId: z.number(), title: z.string(), companyName: z.string(), location: z.string(), matchScore: z.number(), matchedSkills: z.array(z.string()) });
export async function getRecommendations() { const result = z.array(recommendation).safeParse(await request('/api/ai/recommendations')); if (!result.success) throw new AuthApiError('Gợi ý việc làm chưa thể hiển thị.', 'INVALID_RESPONSE'); return result.data; }
