import {z} from 'zod';
import {request,requestWithCsrf,AuthApiError} from './auth-api.js';
import {jobSchema} from './jobs-api.js';

const str=z.string(),id=z.number().int().positive().safe(),count=z.number().int().nonnegative().safe();
const score=count.max(100).nullable();
const base='/api/recruitment';
const status=z.object({available:z.boolean(),reason:str,provider:z.literal('DeepSeek'),model:str,enabled:z.boolean(),skillWeight:count.min(10).max(90),displayThreshold:count.max(100),dailyLimit:count.positive()});
const settings=z.object({enabled:z.boolean(),skillWeight:count.min(10).max(90),displayThreshold:count.max(100)});
const adminStatus=status.extend({serverEnabled:z.boolean(),keyConfigured:z.boolean(),monthlyBudgetUsd:z.number().nonnegative(),period:str.regex(/^\d{4}-\d{2}$/),committedUsd:z.number().nonnegative(),chargedUsd:z.number().nonnegative(),requests:count,failed:count,pending:count,promptTokens:count,completionTokens:count});
const envelope=data=>z.object({runId:z.uuid(),model:str,createdAt:str,data});
const selections=z.array(id).min(1).max(5).refine(values=>new Set(values).size===values.length);
const screeningInput=z.object({consent:z.literal(true),jobId:id,applicationIds:selections,skills:z.array(str.trim().min(1).max(80)).max(20).optional(),experienceYears:count.max(50).optional(),skillWeight:count.min(10).max(90).optional()});
const screeningItem=z.object({applicationId:id,fullName:str,status:str,score,summary:str.max(1500),source:z.enum(['structured','pdf','pdf+structured']),hasPdf:z.boolean(),matchedSkills:z.array(str.max(80)).max(20),missingSkills:z.array(str.max(80)).max(20),questions:z.array(str.max(500)).max(4),evidence:z.array(str.max(180)).min(1).max(5)});
function parse(schema,value){const result=schema.safeParse(value);if(!result.success)throw new AuthApiError('Dữ liệu AI chưa thể hiển thị. Vui lòng thử lại.','INVALID_RESPONSE');return result.data;}
export async function getAiStatus(){return parse(status.extend({remainingRequests:count}),await request(base+'/ai/status'));}
export async function getAdminAiStatus(){return parse(adminStatus,await request(base+'/admin/ai'));}
export async function updateAiSettings(value){return parse(adminStatus,await requestWithCsrf(base+'/admin/ai',settings.parse(value),'PUT'));}
export async function recommendJobs(value){
 const fields=z.object({consent:z.literal(true),resumeId:id.optional(),q:str.trim().max(200).default(''),location:str.trim().max(100).default(''),category:str.max(40).default('')}).parse(value);
 return parse(envelope(z.object({answer:str.max(3000),items:z.array(z.object({job:jobSchema,score,reason:str.max(1000)})).max(10),considered:count,total:count,personalized:z.boolean()})),await requestWithCsrf(base+'/ai/recommendations',fields));
}
export async function getScreeningCandidates(jobId,page=0){return parse(z.object({job:z.object({id,title:str,description:str,requirements:str,experienceYears:count.max(50),skills:z.array(str)}),items:z.array(z.object({id,fullName:str,status:str,aiConsent:z.boolean(),hasResume:z.boolean(),hasPdf:z.boolean(),createdAt:str})),total:count,totalPages:count,page:count,size:count.positive()}),await request(base+'/ai/candidates?'+new URLSearchParams({jobId:id.parse(jobId),page:count.max(10000).parse(page)})));}
export async function screenResumes(value){return parse(envelope(z.object({answer:str.max(3000),items:z.array(screeningItem).max(5)})),await requestWithCsrf(base+'/ai/screening',screeningInput.parse(value)));}
export async function askAssistant(value){
 const fields=z.object({consent:z.literal(true),message:str.trim().min(1).max(1000),jobId:id.optional(),resumeId:id.optional(),applicationIds:selections.optional(),criteria:z.object({skills:z.array(str.trim().min(1).max(80)).max(20),experienceYears:count.max(50),skillWeight:count.min(10).max(90)}).optional(),history:z.array(z.object({role:z.enum(['user','assistant']),text:str.trim().min(1).max(2000)})).max(6).default([])}).parse(value);
 return parse(envelope(z.object({answer:str.max(4000),jobs:z.array(jobSchema).max(5)})),await requestWithCsrf(base+'/ai/chat',fields));
}

const recommendation = z.object({ jobId: z.number(), title: z.string(), companyName: z.string(), location: z.string(), matchScore: z.number(), matchedSkills: z.array(z.string()) });
export async function getRecommendations() {
 const result = z.array(recommendation).safeParse(await request('/api/ai/recommendations'));
 if (!result.success) throw new AuthApiError('Gợi ý việc làm chưa thể hiển thị.', 'INVALID_RESPONSE');
 return result.data;
}
const cvSuggestion = z.object({ suggestion: z.string().min(1) });
export async function rewriteCvForJob(cvText, jobDescription) {
 const body = z.object({ cvText: z.string().trim().min(30).max(12000), jobDescription: z.string().trim().min(20).max(12000) }).parse({ cvText, jobDescription });
 const result = cvSuggestion.safeParse(await requestWithCsrf('/api/ai/cv-assistant', body));
 if (!result.success) throw new AuthApiError('Phản hồi từ trợ lý CV chưa hợp lệ.', 'INVALID_RESPONSE');
 return result.data.suggestion;
}
