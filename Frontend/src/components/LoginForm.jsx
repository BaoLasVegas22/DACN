'use client';

import Link from 'next/link';
import { useEffect, useRef, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { createLoginPayload, validateLogin } from '../login';
import { loginMutationOptions } from '../login-mutation';
import { MIN_PASSWORD_LENGTH } from '../registration';
import { Icon } from './Icon';
import { AuthApiError } from '../auth-api';

const initialFields = { email: '', password: '' };
const accountTypes = [
  { value: 'candidate', label: 'Ứng viên', icon: 'user' },
  { value: 'employer', label: 'Nhà tuyển dụng', icon: 'building' },
  { value: 'admin', label: 'Quản trị viên', icon: 'shield' },
];

export function LoginForm({ accountType, onAccountTypeChange, onLogin, sessionError, onRetrySession }) {
  const [fields, setFields] = useState(initialFields);
  const [touched, setTouched] = useState({});
  const [submitted, setSubmitted] = useState(false);
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [feedback, setFeedback] = useState(null);
  const [serverErrors, setServerErrors] = useState({});
  const inputs = useRef({});
  const serverErrorFocus = useRef(null);
  const submitting = useRef(false);
  const loginMutation = useMutation(loginMutationOptions(onLogin));
  const pending = loginMutation.isPending;
  const clientErrors = validateLogin(fields, accountType);
  const errors = { ...serverErrors, ...clientErrors };

  useEffect(() => {
    if (!pending && serverErrorFocus.current) {
      inputs.current[serverErrorFocus.current]?.focus();
      serverErrorFocus.current = null;
    }
  }, [pending, serverErrors]);

  function updateField(name, value) {
    setFields(current => ({ ...current, [name]: value }));
    setFeedback(null);
    setServerErrors(current => { const next = { ...current }; delete next[name]; return next; });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (submitting.current) return;
    setSubmitted(true);
    setFeedback(null);
    setServerErrors({});
    const firstInvalid = ['email', 'password'].find(name => clientErrors[name]);
    if (firstInvalid) {
      inputs.current[firstInvalid]?.focus();
      return;
    }

    if (!onLogin) {
      setFeedback({
        type: 'info',
        message: 'Thông tin đã hợp lệ. Chức năng đăng nhập đang được hoàn thiện; thông tin của bạn chưa được gửi đi.',
      });
      return;
    }

    submitting.current = true;
    try {
      await loginMutation.mutateAsync(createLoginPayload(fields, accountType));
      setFields(current => ({ ...current, password: '' }));
      setPasswordVisible(false);
      setTouched({});
      setSubmitted(false);
      setFeedback({ type: 'success', message: 'Đăng nhập thành công.' });
    } catch (error) {
      const fieldErrors = error instanceof AuthApiError ? error.fieldErrors : {};
      setServerErrors(fieldErrors);
      serverErrorFocus.current = ['email', 'password'].find(name => fieldErrors[name]) || null;
      setFeedback({ type: 'error', message: error instanceof AuthApiError ? error.message : 'Chưa thể đăng nhập. Vui lòng kiểm tra thông tin hoặc thử lại sau.' });
    } finally {
      submitting.current = false;
      loginMutation.reset();
    }
  }

  function renderField(name, label, placeholder) {
    const isPassword = name === 'password';
    const error = (submitted || touched[name]) ? errors[name] : undefined;
    return (
      <div className={`form-field${error ? ' has-error' : ''}`}>
        <label htmlFor={name}>{label} <span className="required" aria-hidden="true">*</span></label>
        <div className="input-wrap">
          <input
            id={name} name={name}
            ref={element => { if (element) inputs.current[name] = element; }}
            type={isPassword ? (passwordVisible ? 'text' : 'password') : 'email'}
            value={fields[name]}
            onChange={event => updateField(name, event.target.value)}
            onBlur={() => setTouched(current => ({ ...current, [name]: true }))}
            placeholder={placeholder}
            autoComplete={isPassword ? 'current-password' : 'email'}
            autoCapitalize="none" spellCheck={false} required disabled={pending}
            minLength={isPassword ? MIN_PASSWORD_LENGTH : undefined}
            aria-invalid={Boolean(error)}
            aria-describedby={error ? `${name}-error` : undefined}
          />
          {isPassword && (
            <button className="password-toggle" type="button" disabled={pending}
              aria-controls="password" aria-pressed={passwordVisible}
              aria-label={passwordVisible ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
              onClick={() => setPasswordVisible(current => !current)}>
              <Icon name={passwordVisible ? 'eyeOff' : 'eye'} size={19} />
            </button>
          )}
        </div>
        {error && <p className="field-error" id={`${name}-error`}><Icon name="info" size={14} />{error}</p>}
      </div>
    );
  }

  return (
    <div className="registration-content login-content" id="dang-nhap" tabIndex={-1}>
      <div className="form-heading">
        <span className="eyebrow">CHÀO MỪNG ĐẾN JOBCONNECT</span>
        <h1>Rất vui được gặp lại bạn</h1>
        <p>Đăng nhập để tiếp tục hành trình sự nghiệp.</p>
      </div>
      {sessionError && <div className="form-feedback" role="alert">
        <p className="feedback feedback-error">{sessionError}</p>
        <button className="button demo-button" type="button" disabled={pending} onClick={onRetrySession}>Kiểm tra lại phiên đăng nhập</button>
      </div>}
      <form noValidate onSubmit={handleSubmit} aria-busy={pending}>
        <fieldset className="account-picker login-role-picker" disabled={pending}>
          <legend className="sr-only">Bạn muốn đăng nhập với vai trò nào?</legend>
          {accountTypes.map(role => (
            <label key={role.value} className={`account-option${accountType === role.value ? ' selected' : ''}`}>
              <input type="radio" name="accountType" value={role.value} checked={accountType === role.value}
                onChange={() => { onAccountTypeChange(role.value); setFeedback(null); setServerErrors({}); }} />
              <Icon name={role.icon} size={18} />
              <span>{role.label}</span>
            </label>
          ))}
        </fieldset>
        {renderField('email', 'Địa chỉ email', 'ban@example.com')}
        {renderField('password', 'Mật khẩu', 'Nhập mật khẩu của bạn')}
        <p className="forgot-password-link"><Link href="/dat-lai-mat-khau">Quên mật khẩu?</Link></p>
        <div className="form-feedback" aria-live="polite" aria-atomic="true">
          {feedback && <p className={`feedback feedback-${feedback.type}`}><Icon name={feedback.type === 'success' ? 'check' : 'info'} size={19} />{feedback.message}</p>}
          {submitted && Object.keys(errors).length > 0 && <span className="sr-only">Vui lòng kiểm tra các trường có thông báo lỗi.</span>}
        </div>
        <button className="button primary submit-button" type="submit" disabled={pending}>
          {pending && <span className="spinner" aria-hidden="true" />}
          {pending ? 'Đang đăng nhập…' : 'Đăng nhập'}
        </button>
      </form>
      <p className="login-prompt">Bạn chưa có tài khoản? <Link href="/dang-ky">Đăng ký miễn phí</Link></p>
      <div className="privacy-note login-privacy-note"><Icon name="shield" size={17} /><p>Thông tin đăng nhập được giữ riêng trong phiên nhập liệu của bạn.</p></div>
    </div>
  );
}
