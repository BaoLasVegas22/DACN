'use client';
import {useRef, useState} from 'react';
import {useQueryClient} from '@tanstack/react-query';
import {deleteCandidateAccount} from '../recruitment-api';
import {Feedback, Field, useAction} from './Portal';

export function DeleteCandidateAccount({userId}) {
  const dialog = useRef(null);
  const [password, setPassword] = useState('');
  const client = useQueryClient();
  const action = useAction();

  function submit(event) {
    event.preventDefault();
    if (action.isPending) return;
    action.mutate(async () => {
      await deleteCandidateAccount(password);
      setPassword('');
      try { sessionStorage.removeItem(`jobconnect-cv-draft-${userId}`); } catch { /* Browser storage may be disabled. */ }
      await client.cancelQueries();
      client.clear();
      window.location.replace('/dang-nhap');
    });
  }

  return <section className="portal-card portal-form delete-candidate-account">
    <h2>Xóa tài khoản</h2>
    <p>Xóa vĩnh viễn tài khoản ứng viên, hồ sơ cá nhân, CV và việc đã lưu của bạn.</p>
    <button type="button" className="button delete-account-button" onClick={()=>dialog.current.showModal()}>Xóa tài khoản</button>
    <dialog ref={dialog} className="home-job-dialog delete-account-dialog" aria-labelledby="delete-account-title"
      onCancel={event=>{if (action.isPending) event.preventDefault();}} onClose={()=>{setPassword('');action.reset();}}>
      <form onSubmit={submit}>
        <h2 id="delete-account-title">Xóa vĩnh viễn tài khoản ứng viên?</h2>
        <p>Đơn đang xét sẽ được rút và lịch phỏng vấn sắp tới sẽ bị hủy. Lịch sử đơn trên JobConnect sẽ được ẩn danh và gỡ CV đính kèm.</p>
        <p>Bạn sẽ được đăng xuất khỏi các thiết bị. Thao tác này không thể hoàn tác.</p>
        <Field label="Mật khẩu hiện tại" type="password" autoComplete="current-password" value={password}
          onChange={setPassword} maxLength={1024} disabled={action.isPending} required/>
        <Feedback action={action} successMessage={false}/>
        <div className="portal-actions">
          <button type="button" className="button home-outline" disabled={action.isPending} onClick={()=>dialog.current.close()}>Hủy</button>
          <button className="button delete-account-confirm" disabled={action.isPending||!password.trim()}>{action.isPending?'Đang xóa…':'Xóa vĩnh viễn'}</button>
        </div>
      </form>
    </dialog>
  </section>;
}
