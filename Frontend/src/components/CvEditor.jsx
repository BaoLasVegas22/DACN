'use client';
import Link from 'next/link';
import { useEffect, useRef, useState } from 'react';
import { useRouter } from 'next/navigation';
import { useQuery } from '@tanstack/react-query';
import { Portal, useSession, useAction, Feedback, Field } from './Portal';
import { CV_FIELDS, CV_TEMPLATES, emptyCv, cvSchema, getResume, saveResume } from '../recruitment-api';
import { ResumePreview } from './ResumePreview';
export function CvEditor({resumeId}){
 const router=useRouter();const session=useSession();const [cv,setCv]=useState(emptyCv);const [ready,setReady]=useState(false);const [created,setCreated]=useState(false);const [savedId,setSavedId]=useState(resumeId);const preview=useRef(null);
 const existing=useQuery({queryKey:['resume',resumeId],queryFn:()=>getResume(resumeId),enabled:!!resumeId&&!!session.data,retry:false});
 const action=useAction([['resumes']]);
 const key=`jobconnect-cv-draft-${session.data?.id||'guest'}`;
 useEffect(()=>{
  if(session.isPending)return;
  if(resumeId){if(existing.data){setCv(existing.data);setReady(true);}return;}
  try{const draft=JSON.parse(sessionStorage.getItem(key)||'null');const fields=cvSchema.partial().safeParse(draft);setCv(fields.success?{...emptyCv,name:session.data?.fullName||'',email:session.data?.email||'',...fields.data}:{...emptyCv,name:session.data?.fullName||'',email:session.data?.email||''});}catch{setCv({...emptyCv,name:session.data?.fullName||'',email:session.data?.email||''});}
  setReady(true);
 },[session.isPending,session.data?.id,resumeId,existing.data,key]);
 useEffect(()=>{if(ready&&!resumeId){try{sessionStorage.setItem(key,JSON.stringify(cv));}catch{ /* Browser storage can be disabled; editing and printing remain available. */ }}},[cv,key,ready,resumeId]);
 function update(name,value){setCv(old=>({...old,[name]:value}));setCreated(false);action.reset();}
 function create(event){event.preventDefault();const valid=cvSchema.safeParse(cv);if(!valid.success){action.mutate(()=>Promise.reject(new Error(valid.error.issues[0].message)));return;}setCreated(true);requestAnimationFrame(()=>preview.current?.scrollIntoView({block:'start',behavior:'smooth'}));}
 async function save(){const result=await saveResume(cv,savedId);setSavedId(result.id);setCv(result);if(!resumeId)router.replace(`/tao-cv?id=${result.id}`,{scroll:false});}
 const control=([name,label,type])=><Field key={name} label={label} type={type} name={name} value={cv[name]} maxLength={type==='textarea'?2000:name==='email'?254:name==='name'?100:name==='title'?120:name==='phone'?30:160} required={['name','title','email'].includes(name)} onChange={value=>update(name,value)}/>;
 return <Portal session={session} title="Một chiếc CV. Nhiều cơ hội mới." description="Chọn mẫu, kể câu chuyện của bạn và tạo CV sẵn sàng ứng tuyển." className="cv-page cv-builder-page">
  <p><Link className="home-text-button" href="/tai-khoan?tab=resumes">Hồ sơ & CV của tôi</Link></p>
  {existing.isError?<p role="alert">{existing.error.message}</p>:<form id="cv-builder" onSubmit={create} className="cv-form">
   <fieldset className="cv-template-picker"><legend><span className="cv-step">1</span> Chọn mẫu CV</legend>{CV_TEMPLATES.map(([id,title,description])=><label className="cv-template-option" key={id}><span className={`cv-mini ${id}`} aria-hidden="true"><i/><i/><i/><i/></span><span className="cv-template-copy"><b>{title}</b><small>{description}</small></span><input type="radio" name="template" value={id} checked={cv.template===id} onChange={()=>update('template',id)}/></label>)}</fieldset>
   <div className="cv-workspace"><section className="portal-card cv-editor"><h2><span className="cv-step">2</span> Thông tin của bạn</h2><p className="portal-muted">Các mục có dấu * là bắt buộc.</p><Field label="Tên CV *" name="label" value={cv.label} maxLength={150} required onChange={value=>update('label',value)}/>{cv.hasPdf&&<p className="portal-footnote">PDF đã tải lên được giữ nguyên. Các ô bên dưới chỉ cập nhật bản CV tạo trên website; để thay tệp PDF, hãy tải một CV mới trong tài khoản.</p>}<h3>Thông tin cá nhân</h3>{CV_FIELDS.slice(0,5).map(control)}<h3>Hành trình nghề nghiệp</h3><p className="portal-footnote">Mỗi kinh nghiệm, bằng cấp hoặc kỹ năng viết trên một dòng.</p>{CV_FIELDS.slice(5).map(control)}<label className="portal-check"><input type="checkbox" checked={cv.isDefault} onChange={e=>update('isDefault',e.target.checked)}/>Đặt làm CV mặc định</label><button className="button primary" type="submit">Tạo / Cập nhật bản xem trước</button><div className="portal-actions">{session.data?.accountType==='candidate'?<button className="button home-outline" type="button" disabled={action.isPending||!ready} onClick={()=>action.mutate(save)}>{action.isPending?'Đang lưu…':'Lưu vào tài khoản'}</button>:<Link href="/dang-nhap">Đăng nhập để lưu CV vào tài khoản</Link>}</div><Feedback action={action}/>{savedId&&<p className="portal-muted">CV đã lưu trong tài khoản. Chọn CV này khi ứng tuyển.</p>}<p className="portal-footnote">Bản nháp chưa lưu được giữ trong phiên trình duyệt này. Bạn có thể in hoặc lưu PDF trước khi đăng nhập.</p></section>
   <section className="cv-preview-panel" ref={preview}><div className="cv-preview-toolbar"><div><h2><span className="cv-step">3</span> Xem trước CV</h2><p className="portal-muted">Cập nhật theo nội dung bạn nhập.</p></div><button className="button home-outline" type="button" disabled={!created} onClick={()=>window.print()}>In / Lưu PDF</button></div><p className="cv-status" role="status">{created?'CV đã sẵn sàng. Chọn In / Lưu PDF để xuất CV.':'Nhập thông tin và bấm Tạo CV để kiểm tra trước khi in.'}</p><div id="cv-preview"><ResumePreview cv={cv} example={!created}/></div></section></div>
  </form>}
 </Portal>;
}
