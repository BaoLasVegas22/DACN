'use client';
import Link from 'next/link';
import {useState} from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { getCurrentAccount } from '../auth-api';
import {Icon} from './Icon';
import { RecruitmentHeader, RecruitmentFooter } from './RecruitmentLayout';

export function useSession(){return useQuery({queryKey:['auth','me'],queryFn:getCurrentAccount,retry:false,networkMode:'always'});}
export function Portal({session,title,description,children,className='',navigation,current,workspaceLabel}){return <div className={`home-page portal-page ${navigation?'account-page workspace-page ':''}${className}`}><a className="skip-link" href="#portal-main">Đến nội dung</a><RecruitmentHeader session={session}/><main id="portal-main" className="container portal-main"><div className="portal-heading"><div><span className="eyebrow">{workspaceLabel||'JOBCONNECT'}</span><h1>{title}</h1>{description&&<p>{description}</p>}</div></div>{navigation?<><aside className="account-sidebar workspace-sidebar"><p className="account-sidebar-title">{workspaceLabel}</p><nav className="portal-tabs account-nav" aria-label={workspaceLabel}>{navigation.map(([id,label,icon,href])=><Link key={id} href={href} aria-current={id===current?'page':undefined}><Icon name={icon}/><span>{label}</span></Link>)}</nav></aside><div className="account-content workspace-content">{children}</div></>:children}</main><RecruitmentFooter/></div>;}
export function QueryState({query,children,empty='Chưa có dữ liệu.'}){
 if(query.isPending)return <div role="status" className="portal-state portal-loading"><span className="spinner" aria-hidden="true"/>Đang tải…</div>;
 if(query.isError)return <div role="alert" className="portal-state portal-error"><Icon name="info" size={24}/><p>{query.error.message}</p><button type="button" className="button home-outline" onClick={()=>query.refetch()}>Thử lại</button></div>;
 if(query.data==null||(Array.isArray(query.data)&&!query.data.length))return <div className="portal-state portal-empty" role="status"><span><Icon name="file" size={26}/></span><p>{empty}</p></div>;
 return typeof children==='function'?children(query.data):children;
}

export function SignIn({session,children,role}){if(session.isPending)return <p role="status">Đang kiểm tra tài khoản…</p>;if(session.isError)return <QueryState query={session}/>;if(!session.data)return <div className="portal-state"><h2>Đăng nhập để tiếp tục</h2><p>Thông tin và hồ sơ được quản lý riêng theo tài khoản.</p><Link className="button primary" href="/dang-nhap">Đăng nhập</Link></div>;if(role&&session.data.accountType!==role)return <p className="portal-state">Khu vực này dành cho {role==='candidate'?'ứng viên':'nhà tuyển dụng'}. <Link href="/tai-khoan">Về tài khoản</Link></p>;return children;}
export function useAction(keys=[]){const client=useQueryClient();const mutation=useMutation({mutationFn:action=>action(),retry:false,onSuccess:async()=>{await Promise.all(keys.map(key=>client.invalidateQueries({queryKey:key})));}});return mutation;}
export function Feedback({action,successMessage='Đã cập nhật thành công.'}){return <div aria-live="polite">{action.isError&&<p className="feedback feedback-error" role="alert">{action.error?.message||'Chưa thể thực hiện. Vui lòng thử lại.'}</p>}{action.isSuccess&&successMessage&&<p className="feedback feedback-success">{successMessage}</p>}</div>;}
export function ActionButton({action,run,children,className='button home-outline',disabled=false}){return <button type="button" className={className} disabled={disabled||action.isPending} onClick={()=>action.mutate(run)}>{action.isPending?'Đang xử lý…':children}</button>;}
export function Field({label,name,type='text',value,onChange,required=false,maxLength=2000,children,...props}){return <label className="portal-field"><span>{label.replace(/\s*\*$/,'')}{required||label.endsWith('*')?' *':''}</span>{children||(type==='textarea'?<textarea name={name} value={value??''} maxLength={maxLength} required={required} rows={5} onChange={e=>onChange(e.target.value)} {...props}/>:<input name={name} type={type} value={value??''} maxLength={maxLength} required={required} onChange={e=>onChange(e.target.value)} {...props}/>)}</label>;}
export function SelectField({label,value,onChange,options,required=false}){return <Field label={label}><select value={value??''} onChange={e=>onChange(e.target.value)} required={required}><option value="">Chọn…</option>{options.map(([id,name])=><option key={id} value={id}>{name}</option>)}</select></Field>;}
export function Status({value,labels}){return <span className="portal-tag">{labels[value]||value}</span>;}

export function useListPage(queryKey,fetchPage,size=100,enabled=true){
 const [page,setPage]=useState(0);const query=useQuery({queryKey:[...queryKey,page],queryFn:()=>fetchPage(page),enabled,retry:false});
 const count=Array.isArray(query.data)?query.data.length:query.data?Math.max(...Object.values(query.data).filter(Array.isArray).map(rows=>rows.length)):0;
 const pagination=(page>0||count===size)&&<nav className="portal-actions" aria-label="Phân trang"><button className="button home-outline" disabled={page===0||query.isFetching} onClick={()=>setPage(page-1)}>Trước</button><span>Trang {page+1}</span><button className="button home-outline" disabled={count<size||query.isFetching} onClick={()=>setPage(page+1)}>Tiếp</button></nav>;
 return {query,pagination,setPage};
}
