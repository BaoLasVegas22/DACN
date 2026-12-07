'use client';
import Link from 'next/link';
import {useState} from 'react';
import {useRouter} from 'next/navigation';
import {useQueryClient} from '@tanstack/react-query';
import {changePassword} from '../recruitment-api';
import {Field,useAction,Feedback} from './Portal';
export function PasswordChange(){
 const [current,setCurrent]=useState('');const [password,setPassword]=useState('');const [confirm,setConfirm]=useState('');const action=useAction();const client=useQueryClient();const router=useRouter();
 return <form className="portal-card portal-form password-change-form" onSubmit={e=>{e.preventDefault();if(password!==confirm){action.mutate(()=>Promise.reject(new Error('Mật khẩu xác nhận chưa khớp.')));return;}action.mutate(async()=>{await changePassword(current,password);setCurrent('');setPassword('');setConfirm('');await client.cancelQueries();client.clear();router.replace('/dang-nhap');});}}><h2>Đổi mật khẩu</h2><p className="portal-muted">Sau khi đổi, các phiên đăng nhập cũ sẽ kết thúc. Bạn cần đăng nhập lại bằng mật khẩu mới.</p><Field label="Mật khẩu hiện tại *" type="password" required autoComplete="current-password" value={current} maxLength={1024} onChange={setCurrent}/><div className="portal-fields"><Field label="Mật khẩu mới *" type="password" required autoComplete="new-password" value={password} minLength={6} maxLength={1024} onChange={setPassword}/><Field label="Nhập lại mật khẩu mới *" type="password" required autoComplete="new-password" value={confirm} minLength={6} maxLength={1024} onChange={setConfirm}/></div><Feedback action={action}/><div className="portal-actions"><button className="button primary" disabled={action.isPending}>{action.isPending?'Đang cập nhật…':'Cập nhật mật khẩu'}</button><Link href="/quen-mat-khau">Quên mật khẩu hiện tại?</Link></div></form>;
}
