'use client';

import { useRef, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { AuthApiError, getCurrentAccount, loginAccount, logoutAccount } from '../auth-api';
import { LoginForm } from './LoginForm';
import { Icon } from './Icon';

const sessionKey = ['auth', 'me'];
const roleLabels = { candidate: 'Ứng viên', employer: 'Nhà tuyển dụng', admin: 'Quản trị viên' };

export function LoginSession({ accountType, onAccountTypeChange }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const session = useQuery({
    queryKey: sessionKey, queryFn: getCurrentAccount, retry: false, gcTime: 0, networkMode: 'always',
  });
  const [logoutError, setLogoutError] = useState(null);
  const signingOut = useRef(false);
  const logout = useMutation({
    mutationKey: ['auth', 'logout'], mutationFn: logoutAccount, retry: false, gcTime: 0, networkMode: 'always',
  });

  async function handleLogin(payload) {
    const response = await loginAccount(payload);
    await queryClient.cancelQueries({ queryKey: sessionKey });
    queryClient.setQueryData(sessionKey, response.user);
    setLogoutError(null);
    router.replace(response.user.accountType === 'employer' ? '/employer' : response.user.accountType === 'admin' ? '/admin' : '/');
  }

  async function handleLogout() {
    if (signingOut.current) return;
    signingOut.current = true;
    setLogoutError(null);
    try {
      await logout.mutateAsync();
      await queryClient.cancelQueries({ queryKey: sessionKey });
      queryClient.setQueryData(sessionKey, null);
    } catch (error) {
      setLogoutError(error instanceof AuthApiError ? error.message : 'Chưa thể đăng xuất. Vui lòng thử lại.');
    } finally {
      signingOut.current = false;
      logout.reset();
    }
  }

  if (session.isPending) {
    return <section className="registration-content login-content" aria-live="polite" aria-busy="true">
      <p>Đang kiểm tra phiên đăng nhập…</p>
    </section>;
  }

  if (session.data) {
    return <section className="registration-content login-content" id="dang-nhap" tabIndex={-1} aria-labelledby="session-title">
      <div className="form-heading">
        <span className="eyebrow">JOBCONNECT · TÀI KHOẢN CỦA BẠN</span>
        <h1 id="session-title">Xin chào, {session.data.fullName}</h1>
        <p>{session.data.email} · {roleLabels[session.data.accountType]}</p>
      </div>
      <p className="feedback feedback-success" role="status"><Icon name="check" size={19} />Bạn đã đăng nhập.</p>
      <p><Link className="button demo-button" href="/">Khám phá việc làm</Link></p>
      {(logoutError || session.isError) && <p className="feedback feedback-error" role="alert">
        {logoutError || 'Chưa thể kiểm tra lại phiên đăng nhập. Vui lòng tải lại trang.'}
      </p>}
      <button className="button primary submit-button" type="button" disabled={logout.isPending} onClick={handleLogout}>
        {logout.isPending ? 'Đang đăng xuất…' : 'Đăng xuất'}
      </button>
    </section>;
  }

  return <LoginForm accountType={accountType} onAccountTypeChange={onAccountTypeChange} onLogin={handleLogin}
    sessionError={session.isError ? 'Chưa thể kiểm tra phiên đăng nhập. Bạn có thể thử lại hoặc đăng nhập bên dưới.' : null}
    onRetrySession={() => session.refetch()} />;
}
