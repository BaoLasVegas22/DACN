'use client';
import Link from 'next/link';
import { useEffect, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { AuthApiError, forgotPassword, resetPassword } from '../auth-api';
export function PasswordReset() {
  const [token, setToken] = useState(''); const [email, setEmail] = useState(''); const [password, setPassword] = useState(''); const [result, setResult] = useState(null);
  useEffect(() => setToken(new URLSearchParams(window.location.search).get('token') || ''), []);
  const mutation = useMutation({ mutationFn: () => token ? resetPassword(token, password) : forgotPassword(email), onSuccess: data => setResult({ type: 'success', message: data.message }), onError: error => setResult({ type: 'error', message: error instanceof AuthApiError ? error.message : 'Chưa thể xử lý yêu cầu.' }) });
  return <main className="container main-content"><section className="verification-card password-reset-card"><span className="eyebrow">JOBCONNECT · BẢO MẬT TÀI KHOẢN</span><h1>{token ? 'Đặt lại mật khẩu' : 'Quên mật khẩu?'}</h1><p>{token ? 'Tạo mật khẩu mới cho tài khoản của bạn.' : 'Nhập email để nhận liên kết đặt lại mật khẩu.'}</p>{token ? <label>Mật khẩu mới<input type="password" minLength="6" value={password} onChange={e => setPassword(e.target.value)} /></label> : <label>Email đăng ký<input type="email" value={email} onChange={e => setEmail(e.target.value)} /></label>}{result && <p className={`feedback feedback-${result.type}`}>{result.message}</p>}<button className="button primary" disabled={mutation.isPending} onClick={() => mutation.mutate()}>{mutation.isPending ? 'Đang xử lý…' : token ? 'Cập nhật mật khẩu' : 'Gửi liên kết'}</button><div className="verification-links"><Link href="/dang-nhap">Quay lại đăng nhập</Link></div></section></main>;
}
