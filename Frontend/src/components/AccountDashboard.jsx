'use client';
import Link from 'next/link';
import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { getProfile,updateProfile,getResumes,uploadResume,deleteResume,getNotifications,markRead,STATUSES } from '../recruitment-api';
import { getSavedJobIds,getJob,getJobFilters,setJobSaved } from '../jobs-api';
import { Portal,useSession,SignIn,QueryState,useAction,Feedback,ActionButton,Field,SelectField ,useListPage } from './Portal';
import { Applications,Interviews } from './ApplicationViews';
import { Icon } from './Icon';
import { AvatarEditor } from './AvatarEditor';
import {DeleteCandidateAccount} from './DeleteCandidateAccount';
import {PasswordChange} from './PasswordChange';
const tabs=[['profile','Hồ sơ','user'],['resumes','Hồ sơ & CV','file'],['applications','Đơn ứng tuyển','briefcase'],['interviews','Lịch phỏng vấn','calendar'],['saved','Việc đã lưu','bookmark'],['settings','Quyền riêng tư và bảo mật','sliders']];
function ProfileForm({initial,settings=false}){const [form,setForm]=useState(initial);const action=useAction([['profile'],['auth','me']]);const metadata=useQuery({queryKey:['jobs','filters'],queryFn:getJobFilters,retry:false});function set(name,value){setForm(old=>({...old,[name]:value}));action.reset();}return <form className="portal-card portal-form" onSubmit={e=>{e.preventDefault();action.mutate(()=>updateProfile(form));}}><h2>{settings?'Quyền riêng tư và bảo mật':'Thông tin cá nhân'}</h2>{!settings&&<><AvatarEditor avatarUrl={initial.avatarUrl}/><div className="profile-form-fields">{[['fullName','Họ và tên','text',150],['title','Vị trí mong muốn','text',120],['phone','Số điện thoại','tel',30],['location','Địa điểm','text',160],['summary','Giới thiệu','textarea',2000],['skills','Kỹ năng','textarea',2000]].map(([name,label,type,max])=><Field key={name} name={name} label={label} type={type} value={form[name]} maxLength={max} required={name==='fullName'} onChange={value=>set(name,value)}/>)}</div></>}{settings&&<><label className="portal-check"><input type="checkbox" checked={form.searchable} onChange={e=>set('searchable',e.target.checked)}/><span>Cho phép nhà tuyển dụng đã xác minh tìm thấy hồ sơ và xem CV mặc định của tôi.</span></label><p className="portal-footnote">Mặc định hồ sơ là riêng tư. CV đã chủ động gửi trong đơn ứng tuyển vẫn được công ty nhận đơn xem.</p><label className="portal-check"><input type="checkbox" checked={form.jobAlerts} onChange={e=>set('jobAlerts',e.target.checked)}/>Nhận thông báo trên website khi có việc làm mới phù hợp</label>{form.jobAlerts&&<><SelectField label="Ngành nghề quan tâm" value={form.alertCategory} onChange={value=>set('alertCategory',value)} options={(metadata.data?.categories||[]).map(c=>[c.code,c.name])}/><Field label="Địa điểm quan tâm (để trống để nhận mọi địa điểm)" value={form.alertLocation} maxLength={100} onChange={value=>set('alertLocation',value)}/><Field label="Từ khóa chức danh" value={form.alertKeyword} maxLength={200} onChange={value=>set('alertKeyword',value)}/></>}<p><Link href="/quen-mat-khau">Đặt lại mật khẩu qua email</Link></p></>}<Feedback action={action}/><button className="button primary" disabled={action.isPending}>{action.isPending?'Đang lưu…':'Lưu thông tin'}</button></form>;}
function Resumes(){const query=useQuery({queryKey:['resumes'],queryFn:getResumes,retry:false});const action=useAction([['resumes']]);return <><div className="portal-actions"><Link className="button primary" href="/tao-cv">Tạo CV mới</Link></div><form className="portal-card" onSubmit={e=>{e.preventDefault();const file=e.currentTarget.elements.file.files[0];if(file)action.mutate(()=>uploadResume(file));}}><h2>Tải CV của bạn</h2><p>Chỉ nhận PDF, tối đa 2 MB. Tệp được giữ riêng trong tài khoản.</p><Field label="Chọn tệp PDF"><input name="file" type="file" accept="application/pdf,.pdf" required/></Field><button className="button home-outline" disabled={action.isPending}>Tải CV lên</button></form><Feedback action={action}/><QueryState query={query} empty="Chưa có CV. Hãy chọn mẫu để tạo hoặc tải CV PDF của bạn.">{rows=><div className="portal-grid">{rows.map(cv=><article key={cv.id} className="portal-card"><h2>{cv.label}</h2><p className="portal-muted">{cv.isDefault?'CV mặc định · ':''}Cập nhật {new Date(cv.updatedAt).toLocaleDateString('vi-VN')}</p><div className="portal-actions"><Link className="button home-outline" href={`/tao-cv?id=${cv.id}`}>Chỉnh sửa / Đặt mặc định</Link>{cv.hasPdf&&<a className="button home-outline" href={`/api/recruitment/resumes/${cv.id}/file`}>Tải PDF</a>}<button className="home-text-button portal-danger" disabled={action.isPending} onClick={()=>{if(window.confirm('Xóa CV này? Bản sao đã gửi trong đơn ứng tuyển vẫn được giữ.'))action.mutate(()=>deleteResume(cv.id));}}>Xóa CV</button></div></article>)}</div>}</QueryState></>;}
function Saved(){
 const query=useQuery({queryKey:['jobs','saved','details'],queryFn:async()=>{const ids=await getSavedJobIds();return Promise.all(ids.map(async id=>{try{return (await getJob(id)).job;}catch(error){return {id,error:error.message};}}));},retry:false});
 const action=useAction([['jobs','saved']]);
 return <><Feedback action={action}/><QueryState query={query} empty="Bạn chưa lưu việc làm nào.">{rows=><div className="portal-list">{rows.map(job=><article className="portal-card" key={job.id}>{job.error?<p>{job.error}</p>:<><h2><Link href={`/viec-lam/${job.id}`}>{job.title}</Link></h2><p>{job.company.name} · {job.location}</p></>}<div className="portal-actions"><ActionButton action={action} run={()=>setJobSaved(job.id,false)}>Bỏ lưu</ActionButton></div></article>)}</div>}</QueryState></>;
}

export function Notifications(){const {query,pagination}=useListPage(['notifications'],getNotifications);const action=useAction([['notifications']]);return <><Feedback action={action}/><QueryState query={query} empty="Bạn chưa có thông báo.">{rows=><div className="portal-list">{rows.map(n=><article className="portal-card" key={n.id}><p><strong>{n.message}</strong></p><p className="portal-muted">{new Date(n.createdAt).toLocaleString('vi-VN')}</p><div className="portal-actions">{n.targetType==='job'&&<Link href={`/viec-lam/${n.targetId}`}>Xem việc làm</Link>}{!n.isRead&&<ActionButton action={action} run={()=>markRead(n.id)}>Đánh dấu đã đọc</ActionButton>}</div></article>)}</div>}</QueryState>{pagination}</>;}
export function AccountDashboard({tab='profile'}){
 const session=useSession();
 const profile=useQuery({queryKey:['profile'],queryFn:getProfile,enabled:!!session.data,retry:false});
 const current=tab==='notifications'||tabs.some(t=>t[0]===tab)?tab:'profile';
 return <Portal session={session} className={session.data?.accountType==='candidate'?'account-page':''} title="Tài khoản của tôi" description="Quản lý hồ sơ, theo dõi ứng tuyển và những cơ hội bạn quan tâm.">
  <SignIn session={session}>
   {session.data?.accountType==='employer'?<div className="portal-card"><p>Khu vực của nhà tuyển dụng</p><Link className="button primary" href="/nha-tuyen-dung">Quản lý tuyển dụng</Link><div className="portal-actions"><Link href="/tai-khoan?tab=notifications">Thông báo</Link></div>{current==='notifications'&&<Notifications/>}</div>:
    <div className="account-workspace">
     <aside className="account-sidebar">
      <p className="account-sidebar-title">Danh mục tài khoản</p>
      <nav className="portal-tabs account-nav" aria-label="Tài khoản ứng viên">
       {tabs.map(([id,title,icon])=><Link key={id} href={`/tai-khoan?tab=${id}`} aria-current={current===id?'page':undefined}><Icon name={icon}/><span>{title}</span></Link>)}
      </nav>
     </aside>
     <div className="account-content">
      {['profile','settings'].includes(current)&&<QueryState query={profile}>{data=><ProfileForm key={current+data.id} initial={data} settings={current==='settings'}/>}</QueryState>}
      {current==='settings'&&<><PasswordChange/><DeleteCandidateAccount userId={session.data?.id}/></>}
      {current==='resumes'&&<Resumes/>}
      {current==='applications'&&<Applications/>}
      {current==='interviews'&&<Interviews/>}
      {current==='saved'&&<Saved/>}
      {current==='notifications'&&<Notifications/>}
     </div>
    </div>}
  </SignIn>
 </Portal>;
}
