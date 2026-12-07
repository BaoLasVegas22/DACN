'use client';

import { useEffect, useRef } from 'react';
import { useRouter } from 'next/navigation';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { getCurrentAccount, loginAccount } from '../auth-api';
import { LoginForm } from './LoginForm';

const sessionKey = ['auth', 'me'];

export function LoginSession({ accountType, onAccountTypeChange }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const session = useQuery({
    queryKey: sessionKey, queryFn: getCurrentAccount, retry: false, gcTime: 0, networkMode: 'always',
  });
  const justSignedIn = useRef(false);

  useEffect(() => {
    if (session.data && !justSignedIn.current) {
      router.replace(session.data.accountType === 'employer' ? '/nha-tuyen-dung' : '/tai-khoan');
    }
  }, [session.data, router]);

  async function handleLogin(payload) {
    const response = await loginAccount(payload);
    await queryClient.cancelQueries({ queryKey: sessionKey });
    justSignedIn.current = true;
    queryClient.clear();
    queryClient.setQueryData(sessionKey, response.user);
    router.replace(response.user.accountType === 'employer' ? '/nha-tuyen-dung' : response.user.accountType === 'admin' ? '/quan-tri' : '/');
  }

  if (session.isPending || session.data) {
    return <section className="registration-content login-content" role="status" aria-busy="true">
      <p>{session.data ? 'Đang mở trang quản lý tài khoản…' : 'Đang kiểm tra phiên đăng nhập…'}</p>
    </section>;
  }

  return <LoginForm accountType={accountType} onAccountTypeChange={onAccountTypeChange} onLogin={handleLogin}
    sessionError={session.isError ? 'Chưa thể kiểm tra phiên đăng nhập. Bạn có thể thử lại hoặc đăng nhập bên dưới.' : null}
    onRetrySession={() => session.refetch()} />;
}
