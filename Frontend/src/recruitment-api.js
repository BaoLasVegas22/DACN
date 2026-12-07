import { z } from 'zod';
import { request, requestWithCsrf, AuthApiError } from './auth-api.js';
const id=z.number().int().positive().safe();
const bool=z.boolean();
const str=z.string();
export const cvSchema=z.object({
 label:str.trim().min(1,'Nhập tên CV.').max(150),template:z.enum(['modern','professional','minimal']),
 name:str.trim().min(1,'Nhập họ tên.').max(100),title:str.trim().min(1,'Nhập vị trí ứng tuyển.').max(120),email:z.email('Email chưa hợp lệ.').max(254),
 phone:str.max(30).default(''),location:str.max(160).default(''),summary:str.max(2000).default(''),experience:str.max(2000).default(''),education:str.max(2000).default(''),skills:str.max(2000).default(''),isDefault:bool.default(false),
});
export const CV_TEMPLATES=[['modern','Hiện đại','Hai cột, điểm nhấn xanh'],['professional','Chuyên nghiệp','Rõ ràng, chỉn chu'],['minimal','Tối giản','Gọn gàng, dễ đọc']];
export const CV_FIELDS=[['name','Họ và tên','text'],['title','Vị trí ứng tuyển','text'],['email','Email','email'],['phone','Số điện thoại','tel'],['location','Địa điểm','text'],['summary','Mục tiêu nghề nghiệp','textarea'],['experience','Kinh nghiệm làm việc','textarea'],['education','Học vấn','textarea'],['skills','Kỹ năng','textarea']];
export const emptyCv={label:'CV của tôi',template:'modern',name:'',title:'',email:'',phone:'',location:'',summary:'',experience:'',education:'',skills:'',isDefault:false};
export const LEVELS={entry:'Mới bắt đầu',staff:'Nhân viên',senior:'Chuyên viên cao cấp',manager:'Quản lý',director:'Giám đốc'};
export const WORK_MODES={onsite:'Tại nơi làm việc',hybrid:'Kết hợp',remote:'Từ xa'};
export const STATUSES={draft:'Bản nháp',submitted:'Đã gửi',published:'Đang tuyển',closed:'Đã đóng',reviewing:'Đang xem xét',shortlisted:'Đã chọn',rejected:'Chưa phù hợp',hired:'Đã tuyển',withdrawn:'Đã rút',pending:'Chờ phản hồi',accepted:'Đã xác nhận',declined:'Đã từ chối',cancelled:'Đã hủy',resolved:'Đã xử lý',open:'Chờ xử lý',ACTIVE:'Hoạt động',SUSPENDED:'Đã khóa',PENDING_VERIFICATION:'Chờ xác thực email',PENDING_COMPANY_REVIEW:'Chờ duyệt công ty',COMPANY_REJECTED:'Đăng ký bị từ chối'};
const meSchema=z.object({avatarUrl:str.regex(/^$|^\/api\/recruitment\/profile\/avatar\?v=\d+$/).default(''),id:str,fullName:str,email:str,accountType:z.enum(['candidate','employer']),moderator:bool,title:str,phone:str,location:str,summary:str,skills:str,searchable:bool,jobAlerts:bool,alertCategory:str,alertLocation:str,alertKeyword:str});
const resumeSummary=z.object({id,label:str,isDefault:bool,hasPdf:bool,updatedAt:str});
const resumeSchema=cvSchema.extend({id,hasPdf:bool});
const companySchema=z.object({id,name:str,logoText:str,industry:str,size:str,address:str,website:str,introduction:str,verified:bool,reviewStatus:str.optional(),reviewNote:str.optional()});
const applicationSchema=z.object({id,jobId:id,jobTitle:str,company:str,fullName:str,phone:str,message:str,status:str,createdAt:str,hasResume:bool,hasPdf:bool,aiConsent:bool.default(false)});
const interviewSchema=z.object({id,applicationId:id,jobTitle:str,company:str,fullName:str,startsAt:str,location:str,note:str,status:str});
const notificationSchema=z.object({id,message:str,targetType:str,targetId:id.nullable(),isRead:bool,createdAt:str});
const postingSchema=z.object({id,title:str,location:str,category:str,employmentType:str,level:str,workMode:str,salaryMin:z.number().nullable(),salaryMax:z.number().nullable(),experienceYears:z.number(),description:str,requirements:str,benefits:str,cvRequired:bool,published:bool,reviewStatus:str,reviewNote:str,expiresAt:str,applicationCount:z.number(),skills:z.array(str)});
const row=z.record(str,z.union([str,z.number(),bool,z.null()]));
const adminSchema=z.object({companies:z.array(row),jobs:z.array(row),reports:z.array(row),users:z.array(row),audit:z.array(row)});
function parse(schema,value){const r=schema.safeParse(value);if(!r.success)throw new AuthApiError('Dữ liệu chưa thể hiển thị. Vui lòng thử lại.','INVALID_RESPONSE');return r.data;}
const path='/api/recruitment';
export async function getProfile(){return parse(meSchema,await request(path+'/me'));}
export async function updateProfile(value){return parse(meSchema,await requestWithCsrf(path+'/profile',value,'PUT'));}
export async function uploadAvatar(file){
 if(!(file instanceof Blob)||!['image/jpeg','image/png'].includes(file.type)||file.size===0||file.size>2*1024*1024)throw new AuthApiError('Chọn ảnh JPG hoặc PNG không quá 2 MB.','INVALID_AVATAR');
 const csrf=parse(z.object({token:str.min(1),headerName:z.literal('X-CSRF-TOKEN')}),await request('/api/auth/csrf'));
 const data=new FormData();data.append('file',file);
 return parse(meSchema,await request(path+'/profile/avatar',{method:'POST',headers:{[csrf.headerName]:csrf.token},body:data}));
}
export async function deleteAvatar(){return parse(meSchema,await requestWithCsrf(path+'/profile/avatar',undefined,'DELETE'));}
export async function getResumes(){return parse(z.array(resumeSummary),await request(path+'/resumes'));}
export async function getResume(value){return parse(resumeSchema,await request(`${path}/resumes/${id.parse(value)}`));}
export async function saveResume(value,valueId){const fields=cvSchema.parse(value);return parse(resumeSchema,await requestWithCsrf(`${path}/resumes${valueId?'/'+id.parse(valueId):''}`,fields,valueId?'PUT':'POST'));}
export async function deleteResume(value){return requestWithCsrf(`${path}/resumes/${id.parse(value)}`,undefined,'DELETE');}
export async function uploadResume(file){
 if(!(file instanceof Blob)||file.size>2*1024*1024||file.size<5)throw new AuthApiError('Chọn tệp PDF không quá 2 MB.','INVALID_FILE');
 const csrf=parse(z.object({token:str.min(1),headerName:z.literal('X-CSRF-TOKEN')}),await request('/api/auth/csrf'));
 const data=new FormData();data.append('file',file);
 return parse(resumeSchema,await request(path+'/resumes/upload',{method:'POST',headers:{[csrf.headerName]:csrf.token},body:data}));
}
export async function getOwnedCompany(){return parse(companySchema.nullable(),await request(path+'/company'));}
export async function saveCompany(value){return parse(companySchema,await requestWithCsrf(path+'/company',value,'PUT'));}
export async function getOwnedJobs(page=0){return parse(z.array(postingSchema),await request(path+'/jobs?page='+z.number().int().min(0).max(10000).parse(page)));}
export async function savePosting(value,valueId){return parse(z.object({id}),await requestWithCsrf(`${path}/jobs${valueId?'/'+id.parse(valueId):''}`,value,valueId?'PUT':'POST'));}
export async function postingAction(value,action){return requestWithCsrf(`${path}/jobs/${id.parse(value)}/${z.enum(['submit','close']).parse(action)}`,{});}
export async function getApplications(page=0){return parse(z.array(applicationSchema),await request(path+'/applications?page='+z.number().int().min(0).max(10000).parse(page)));}
export async function applyForJob(value){const fields=z.object({jobId:id,resumeId:id.nullable().optional(),fullName:str.trim().min(1).max(150),phone:str.trim().min(1).max(30),message:str.max(2000).default(''),aiConsent:bool.default(false)}).parse(value);return parse(z.object({id,message:str}),await requestWithCsrf(path+'/applications',fields));}
export async function setApplicationAiConsent(value,enabled){return requestWithCsrf(`${path}/applications/${id.parse(value)}/ai-consent`,{enabled:bool.parse(enabled)},'PATCH');}
export async function setApplicationStatus(value,status){return requestWithCsrf(`${path}/applications/${id.parse(value)}`,{status},'PATCH');}
export async function getApplicationResume(value){return parse(cvSchema.nullable(),await request(`${path}/applications/${id.parse(value)}/resume`));}
export async function getInterviews(page=0){return parse(z.array(interviewSchema),await request(path+'/interviews?page='+z.number().int().min(0).max(10000).parse(page)));}
export async function createInterview(value,fields){return requestWithCsrf(`${path}/applications/${id.parse(value)}/interviews`,fields);}
export async function setInterviewStatus(value,status){return requestWithCsrf(`${path}/interviews/${id.parse(value)}`,{status},'PATCH');}
export async function getNotifications(page=0,read){const params='page='+z.number().int().min(0).max(10000).parse(page)+(read===undefined?'':'&read='+z.boolean().parse(read));return parse(z.array(notificationSchema),await request(path+'/notifications?'+params));}
export async function getNotificationUnreadCount(){return parse(z.object({count:z.number().int().nonnegative().safe()}),await request(path+'/notifications/unread-count')).count;}
export async function markRead(value){return requestWithCsrf(`${path}/notifications/${id.parse(value)}`,{},'PATCH');}
export async function reportJob(jobId,reason){return requestWithCsrf(path+'/reports',{jobId:id.parse(jobId),reason:z.string().trim().min(1).max(2000).parse(reason)});}
export async function getCandidates(q='',page=0){return parse(z.array(z.object({fullName:str,title:str,location:str,skills:str,summary:str,resumeId:id})),await request(path+'/candidates?q='+encodeURIComponent(q)+'&page='+z.number().int().min(0).max(10000).parse(page)));}
export async function getModeration(page=0){return parse(adminSchema,await request(path+'/admin?page='+z.number().int().min(0).max(10000).parse(page)));}
export async function reviewRecord(type,value,approved,note=''){return requestWithCsrf(`${path}/admin/${z.enum(['jobs','companies']).parse(type)}/${id.parse(value)}`,{approved,note});}
export async function resolveReport(value){return requestWithCsrf(`${path}/admin/reports/${id.parse(value)}/resolve`,{});}
export async function setUserEnabled(userId,enabled){return requestWithCsrf(`${path}/admin/users/${encodeURIComponent(userId)}`,{enabled},'PATCH');}
export async function requestRecovery(email,resend=false){return parse(z.object({message:str}),await requestWithCsrf(`/api/auth/${resend?'resend-verification':'forgot-password'}`,{email:z.email().max(254).parse(email.trim())}));}
export async function resetPassword(token,password){return parse(z.object({message:str}),await requestWithCsrf('/api/auth/reset-password',{token:str.regex(/^[A-Za-z0-9_-]{43}$/).parse(token),password:str.min(6).max(128).parse(password)}));}
export async function deleteCandidateAccount(currentPassword){
 const fields=z.object({currentPassword:str.min(1).max(1024).refine(value=>/\S/.test(value))}).parse({currentPassword});
 return parse(z.object({message:str}),await requestWithCsrf('/api/auth/candidate-account',fields,'DELETE'));
}
export async function changePassword(currentPassword,password){const fields=z.object({currentPassword:str.min(1).max(1024).refine(value=>/\S/.test(value)),password:str.min(6).max(1024).refine(value=>/\S/.test(value))}).parse({currentPassword,password});return parse(z.object({message:str}),await requestWithCsrf('/api/auth/change-password',fields));}

const count=z.number().int().nonnegative().safe();
const monthlySchema=z.array(z.object({month:str.regex(/^\d{4}-\d{2}$/),applications:count}));
const dashboardSchema=z.object({totals:z.object({liveJobs:count,applications:count,shortlisted:count,upcoming:count}),monthly:monthlySchema,byJob:z.array(z.object({id,title:str,applications:count})),recent:z.array(z.object({id,fullName:str,jobTitle:str,status:str,createdAt:str})),upcoming:z.array(z.object({id,fullName:str,jobTitle:str,startsAt:str,location:str,status:str}))});
const statisticsSchema=z.object({totals:z.object({users:count,liveJobs:count,applications:count,companies:count}),monthly:monthlySchema,statuses:z.array(z.object({status:str,count})),generatedAt:str});
const pageOf=schema=>z.object({items:z.array(schema),total:count,totalPages:count,page:count,size:count.positive()});
const userSchema=z.object({id:str,fullName:str,email:str,accountType:z.enum(['CANDIDATE','EMPLOYER']),status:z.enum(['ACTIVE','SUSPENDED','PENDING_VERIFICATION','PENDING_COMPANY_REVIEW','COMPANY_REJECTED']),moderator:bool,createdAt:str});
const catalogItem=z.object({code:str,name:str,active:bool});
export async function getEmployerDashboard(){return parse(dashboardSchema,await request(path+'/dashboard'));}
export async function getStatistics(){return parse(statisticsSchema,await request(path+'/admin/statistics'));}
export async function getAdminUsers(filters={}){
 const fields=z.object({q:str.trim().max(100).default(''),status:z.enum(['','ACTIVE','SUSPENDED','PENDING_VERIFICATION','PENDING_COMPANY_REVIEW','COMPANY_REJECTED']).default(''),accountType:z.enum(['','candidate','employer']).default(''),page:count.max(10000).default(0)}).parse(filters);
 return parse(pageOf(userSchema),await request(path+'/admin/users?'+new URLSearchParams(fields)));
}
export async function getActivity(q='',page=0){return parse(pageOf(z.object({id,fullName:str,action:str,targetId:str,createdAt:str})),await request(path+'/admin/activity?'+new URLSearchParams({q:str.trim().max(100).parse(q),page:count.max(10000).parse(page)})));}
export async function getCatalog(){return parse(z.object({categories:z.array(catalogItem),skills:z.array(catalogItem)}),await request(path+'/admin/catalog'));}
export async function addCatalog(type,name){const fields=z.object({type:z.enum(['category','skill']),name:str.trim().min(1).max(type==='skill'?80:100)}).parse({type,name});return parse(z.object({code:str}),await requestWithCsrf(path+'/admin/catalog',fields));}
export async function setCatalogEnabled(type,code,enabled){return requestWithCsrf(`${path}/admin/catalog/${z.enum(['category','skill']).parse(type)}/${encodeURIComponent(str.min(1).max(40).parse(code))}`,{enabled:bool.parse(enabled)},'PATCH');}
export async function setUserRole(userId,accountType){return requestWithCsrf(`${path}/admin/users/${encodeURIComponent(str.min(1).parse(userId))}/role`,{accountType:z.enum(['candidate','employer']).parse(accountType)},'PATCH');}
export function statisticsCsv(data){
 return '\uFEFF'+[['Chỉ số','Giá trị'],...Object.entries({users:'Người dùng',liveJobs:'Tin đang tuyển',applications:'Đơn ứng tuyển',companies:'Doanh nghiệp đã xác minh'}).map(([key,label])=>[label,data.totals[key]]),[],['Tháng (UTC)','Đơn ứng tuyển'],...data.monthly.map(row=>[row.month,row.applications])].map(row=>row.join(',')).join('\r\n');
}
