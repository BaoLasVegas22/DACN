import { z } from 'zod';
import { AuthApiError, request, requestWithCsrf } from './auth-api.js';

const companySchema = z.object({ id: z.number().int().positive(), name: z.string(), logoText: z.string(), description: z.string().nullable(), location: z.string().nullable(), website: z.string().nullable(), companySize: z.string().nullable() });
const jobSchema = z.object({ job: z.object({ id: z.number().int().positive(), title: z.string(), company: z.object({ name: z.string(), logoText: z.string() }), location: z.string(), employmentType: z.string(), salaryMin: z.number().nullable(), salaryMax: z.number().nullable(), experienceYears: z.number(), skills: z.array(z.string()), createdAt: z.string(), expiresAt: z.string().nullable() }), description: z.string(), requirements: z.string(), benefits: z.string(), published: z.boolean() });
function parse(schema, data) { const result = schema.safeParse(data); if (!result.success) throw new AuthApiError('Dữ liệu nhà tuyển dụng chưa thể hiển thị.', 'INVALID_RESPONSE'); return result.data; }
export async function getCompany() { return parse(companySchema.nullable(), await request('/api/employer/company')); }
export async function saveCompany(fields) { return parse(companySchema, await requestWithCsrf('/api/employer/company', fields, 'PUT')); }
export async function getEmployerJobs() { return parse(z.array(jobSchema), await request('/api/employer/jobs')); }
export async function createEmployerJob(fields) { return parse(jobSchema, await requestWithCsrf('/api/employer/jobs', fields)); }
export async function updateEmployerJob(id, fields) { return parse(jobSchema, await requestWithCsrf(`/api/employer/jobs/${Number(id)}`, fields, 'PUT')); }
const applicationSchema = z.object({ id: z.number(), jobId: z.number(), jobTitle: z.string(), companyName: z.string(), candidateName: z.string(), candidateEmail: z.string(), status: z.string(), coverLetter: z.string().nullable(), resumeUrl: z.string().nullable(), createdAt: z.string(), updatedAt: z.string() });
const interviewSchema = z.object({ id: z.number(), applicationId: z.number(), jobId: z.number(), jobTitle: z.string(), companyName: z.string(), candidateName: z.string(), candidateEmail: z.string(), scheduledAt: z.string(), mode: z.string(), location: z.string().nullable(), note: z.string().nullable(), status: z.string() });
export async function getEmployerApplications() { return parse(z.array(applicationSchema), await request('/api/applications/employer')); }
export async function updateEmployerApplication(id, status) { return parse(applicationSchema, await requestWithCsrf(`/api/applications/${Number(id)}/status`, { status }, 'PATCH')); }
export async function getEmployerInterviews() { return parse(z.array(interviewSchema), await request('/api/interviews/employer')); }
export async function createEmployerInterview(applicationId, fields) { return parse(interviewSchema, await requestWithCsrf(`/api/interviews/applications/${Number(applicationId)}`, fields)); }
export async function cancelEmployerInterview(id) { await requestWithCsrf(`/api/interviews/${Number(id)}`, undefined, 'DELETE'); }
const screeningSchema = z.object({ applicationId: z.number(), candidateName: z.string(), jobTitle: z.string(), matchScore: z.number(), matchedSkills: z.array(z.string()), missingSkills: z.array(z.string()), recommendation: z.string() });
export async function screenCandidate(applicationId) { return parse(screeningSchema, await request(`/api/ai/applications/${Number(applicationId)}/screening`)); }
