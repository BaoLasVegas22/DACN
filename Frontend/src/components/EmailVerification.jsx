'use client';

import Link from 'next/link';
import { useEffect, useRef, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { AuthApiError, verifyEmail } from '../auth-api';
import { Icon } from './Icon';

export function EmailVerification() {
  const [token, setToken] = useState(null);
  const [result, setResult] = useState(null);
  const submitting = useRef(false);
  const mutation = useMutation({
    mutationKey: ['auth', 'verify-email'], mutationFn: verifyEmail,
    retry: false, gcTime: 0, networkMode: 'always',
  });

  useEffect(() => {
    function readToken() {
      const value = new URLSearchParams(window.location.hash.slice(1)).get('token');
      if (value) {
        setToken(value);
        setResult(null);
        window.history.replaceState(null, '', window.location.pathname);
      } else {
        setToken(current => current === null ? '' : current);
      }
    }
    readToken();
    window.addEventListener('hashchange', readToken);
    return () => window.removeEventListener('hashchange', readToken);
  }, []);

  async function handleVerify() {
    if (submitting.current || !token || result?.type === 'success') return;
    submitting.current = true;
    setResult(null);
    try {
      const response = await mutation.mutateAsync(token);
      setResult({ type: 'success', message: response.message });
      setToken('');
    } catch (error) {
      setResult({ type: 'error', message: error instanceof AuthApiError ? error.message : 'Chưa thể xác thực email. Vui lòng thử lại sau.' });
    } finally {
      submitting.current = false;
      mutation.reset();
    }
  }

  return (
    <main className="container main-content">
      <section className="verification-card" aria-labelledby="verification-title">
        <span className="brand-symbol"><Icon name="shield" size={25} /></span>
        <span className="eyebrow">JOBCONNECT · XÁC THỰC TÀI KHOẢN</span>
        <h1 id="verification-title">Xác thực email của bạn</h1>
        <p>Chọn xác thực để kích hoạt tài khoản và hoàn tất đăng ký.</p>
        <div aria-live="polite" aria-atomic="true">
          {result && <p className={`feedback feedback-${result.type}`}>{result.message}</p>}
          {token === '' && !result && <p className="feedback feedback-error">Thiếu mã xác thực. Hãy mở đầy đủ liên kết trong email đã nhận.</p>}
        </div>
        {result?.type !== 'success' && <button className="button primary" type="button" disabled={!token || mutation.isPending} onClick={handleVerify}>
          {mutation.isPending ? 'Đang xác thực…' : 'Xác thực email'}
        </button>}
        <div className="verification-links"><Link href="/dang-nhap">Đến trang đăng nhập</Link><Link href="/dang-ky">Quay lại đăng ký</Link></div>
      </section>
    </main>
  );
}
