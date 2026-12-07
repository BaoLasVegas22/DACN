import { z } from 'zod';
import { AuthApiError, request, requestWithCsrf } from './auth-api.js';

const idSchema = z.number().int().positive().safe();
const companySchema = z.object({ id: idSchema, name: z.string().min(1), logoText: z.string().min(1) });
export const jobSchema = z.object({
  id: idSchema, title: z.string().min(1), company: companySchema, location: z.string(), employmentType: z.string(),
  salaryMin: z.number().int().nonnegative().nullable(), salaryMax: z.number().int().nonnegative().nullable(),
  experienceYears: z.number().int().nonnegative(), skills: z.array(z.string()),
  createdAt: z.string(), expiresAt: z.string().nullable(),
  category:z.string().optional(),level:z.string().optional(),workMode:z.string().optional(),cvRequired:z.boolean().optional(),
});
const homeSchema = z.object({
  stats: z.object({ jobCount: z.number().int().nonnegative(), companyCount: z.number().int().nonnegative() }),
  companies: z.array(companySchema), featuredJobs: z.array(jobSchema), locations: z.array(z.string()),
  categories: z.array(z.object({ name: z.string(), keyword: z.string(), icon: z.string(), jobCount: z.number().int().nonnegative(),code:z.string().optional() })),
});
const resultsSchema = z.object({
  items: z.array(jobSchema), totalElements: z.number().int().nonnegative(), totalPages: z.number().int().nonnegative(),
  page: z.number().int().nonnegative(), size: z.number().int().min(1).max(20),
});
const detailSchema = z.object({ job: jobSchema, description: z.string(), requirements: z.string(), benefits: z.string() });
const searchSchema = z.object({
  q: z.string().trim().max(200).default(''), location: z.string().trim().max(100).default(''),
  company: idSchema.optional(), page: z.number().int().min(0).max(10000).default(0),
  size: z.number().int().min(1).max(20).default(6),
  experience: z.enum(['', 'none', 'junior', 'mid', 'senior']).default(''),
  sort: z.enum(['newest', 'salary']).default('newest'),
  category:z.string().max(40).optional(),level:z.enum(['','entry','staff','senior','manager','director']).optional(),
  workMode:z.enum(['','onsite','hybrid','remote']).optional(),employmentType:z.string().max(60).optional(),
  salaryMin:z.number().int().min(0).max(10000000000).optional(),salaryMax:z.number().int().min(0).max(10000000000).optional(),
});

function parse(schema, data) {
  const response = schema.safeParse(data);
  if (!response.success) throw new AuthApiError('Dữ liệu việc làm chưa thể hiển thị. Vui lòng thử lại.', 'INVALID_RESPONSE');
  return response.data;
}

export function jobSearchParams(fields = {}) {
  const result = searchSchema.safeParse(fields);
  if (!result.success) throw new AuthApiError('Vui lòng kiểm tra từ khóa, địa điểm và trang tìm kiếm.', 'INVALID_PARAMETERS');
  const values = result.data;
  if(values.salaryMin!=null&&values.salaryMax!=null&&values.salaryMin>values.salaryMax)throw new AuthApiError('Khoảng lương không hợp lệ.','INVALID_PARAMETERS');
  const params = new URLSearchParams({ q: values.q, page: String(values.page), size: String(values.size) });
  if (values.location) params.set('location', values.location);
  if (values.company) params.set('company', String(values.company));
  if (values.experience) params.set('experience', values.experience);
  if (values.sort !== 'newest') params.set('sort', values.sort);
  for(const key of ['category','level','workMode','employmentType','salaryMin','salaryMax'])if(values[key]!==undefined&&values[key]!=='')params.set(key,String(values[key]));
  return params;
}

export function jobSearchHref(fields = {}) { return `/tim-viec-lam?${jobSearchParams(fields)}`; }

export function readJobSearch(search = {}) {
  const value = key => typeof search[key] === 'string' ? search[key] : '';
  return {
    q: value('q'), location: value('location'), company: value('company') ? Number(value('company')) : undefined,
    page: Number(value('page') || 0), size: 6, experience: value('experience'), sort: value('sort') || 'newest',
    ...Object.fromEntries(['category','level','workMode','employmentType'].filter(key=>value(key)).map(key=>[key,value(key)])),
    ...Object.fromEntries(['salaryMin','salaryMax'].filter(key=>value(key)).map(key=>[key,Number(value(key))])),
  };
}

export async function getHome() { return parse(homeSchema, await request('/api/home')); }
export async function getJobs(fields) { return parse(resultsSchema, await request(`/api/jobs?${jobSearchParams(fields)}`)); }
export async function getJobFilters() {
  return parse(z.object({ locations: z.array(z.string()), skills: z.array(z.string()),categories:z.array(z.object({code:z.string(),name:z.string(),active:z.boolean().optional()})).optional(),levels:z.array(z.string()).optional(),workModes:z.array(z.string()).optional(),employmentTypes:z.array(z.string()).optional() }), await request('/api/jobs/filters'));
}
export async function getJob(id) { return parse(detailSchema, await request(`/api/jobs/${idSchema.parse(id)}`)); }
export async function getSavedJobIds() { return parse(z.array(idSchema), await request('/api/jobs/saved')); }
export async function setJobSaved(id, saved) {
  const data = await requestWithCsrf(`/api/jobs/${idSchema.parse(id)}/saved`, undefined, saved ? 'PUT' : 'DELETE');
  return parse(z.object({ message: z.string() }), data);
}

const money = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 1 });
export function formatSalary(min, max) {
  if (min == null && max == null) return 'Thỏa thuận';
  if (min != null && max != null) return min === max ? `${money.format(min / 1000000)} triệu` : `${money.format(min / 1000000)}–${money.format(max / 1000000)} triệu`;
  return min != null ? `Từ ${money.format(min / 1000000)} triệu` : `Đến ${money.format(max / 1000000)} triệu`;
}

export function parseJobDetail(value){return parse(detailSchema,value);}
export async function getCompany(id){return parse(z.object({company:z.object({id:idSchema,name:z.string(),logoText:z.string(),industry:z.string(),size:z.string(),address:z.string(),website:z.string(),introduction:z.string(),verified:z.boolean()}),jobs:resultsSchema}),await request('/api/companies/'+idSchema.parse(id)));}
