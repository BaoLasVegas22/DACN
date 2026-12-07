'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { useMutation } from '@tanstack/react-query';
import { registrationMutationOptions } from '../registration-mutation';
import { createRegistrationPayload, MIN_PASSWORD_LENGTH, validateRegistration } from '../registration';
import { Icon } from './Icon';
import { AuthApiError, resendVerification } from '../auth-api';
const initialFields = {
    fullName: '', email: '', password: '', confirmPassword: '', companyName:'', registrationNumber:'', companyAddress:'',
};
const fieldOrder = ['fullName', 'email', 'companyName', 'registrationNumber', 'companyAddress', 'password', 'confirmPassword'];
export function RegisterForm({ accountType, onAccountTypeChange, onRegister, loginHref }) {
    const [fields, setFields] = useState(initialFields);
    const [touched, setTouched] = useState({});
    const [submitted, setSubmitted] = useState(false);
    const [visiblePasswords, setVisiblePasswords] = useState({ password: false, confirmPassword: false });
    const registrationMutation = useMutation(registrationMutationOptions(onRegister));
    const pending = registrationMutation.isPending;
    const [feedback, setFeedback] = useState(null);
    const [serverErrors, setServerErrors] = useState({});
    const [googleNoticeVisible, setGoogleNoticeVisible] = useState(false);
    const [registeredEmail, setRegisteredEmail] = useState('');
    const [resendFeedback, setResendFeedback] = useState(null);
    const [resending, setResending] = useState(false);
    const inputs = useRef({});
    const serverErrorFocus = useRef(null);
    const submitting = useRef(false);
    const clientErrors = validateRegistration(fields, accountType);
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
        setServerErrors(current => {
            const next = { ...current };
            delete next[name];
            return next;
        });
    }
    async function handleSubmit(event) {
        event.preventDefault();
        if (submitting.current)
            return;
        setSubmitted(true);
        setFeedback(null);
        setServerErrors({});
        const firstInvalid = fieldOrder.find(name => clientErrors[name]);
        if (firstInvalid) {
            inputs.current[firstInvalid]?.focus();
            return;
        }
        if (!onRegister) {
            setFeedback({ type: 'info', message: 'Thông tin đã hợp lệ. Chức năng tạo tài khoản đang được hoàn thiện; thông tin của bạn chưa được gửi đi.' });
            return;
        }
        submitting.current = true;
        try {
            await registrationMutation.mutateAsync(createRegistrationPayload(fields, accountType));
            setRegisteredEmail(fields.email.trim());
            setResendFeedback(null);
            setFields(initialFields);
            setTouched({});
            setSubmitted(false);
            setVisiblePasswords({ password: false, confirmPassword: false });
            setFeedback({ type: 'success', message: accountType === 'employer' ? 'Đã gửi hồ sơ công ty. Bạn sẽ nhận email kích hoạt khi quản trị viên duyệt đăng ký.' : 'Đăng ký thành công. Vui lòng kiểm tra email và xác thực tài khoản trước khi đăng nhập.' });
        }
        catch (error) {
            if (error instanceof AuthApiError) {
                setServerErrors(error.fieldErrors);
                setFeedback({ type: 'error', message: error.message });
                serverErrorFocus.current = fieldOrder.find(name => error.fieldErrors[name]) || null;
            } else {
                setFeedback({ type: 'error', message: 'Chưa thể tạo tài khoản lúc này. Vui lòng thử lại sau.' });
            }
        }
        finally {
            submitting.current = false;
            // Remove password-bearing mutation variables after completion.
            registrationMutation.reset();
        }
    }
    async function handleResendVerification() {
        if (!registeredEmail || resending) return;
        setResending(true);
        setResendFeedback(null);
        try {
            const response = await resendVerification(registeredEmail);
            setResendFeedback({ type: 'success', message: response.message });
        } catch (error) {
            setResendFeedback({ type: 'error', message: error instanceof AuthApiError ? error.message : 'Chưa thể gửi lại email lúc này.' });
        } finally {
            setResending(false);
        }
    }
    function renderField(name, label, placeholder, autoComplete) {
        const isPassword = name === 'password' || name === 'confirmPassword';
        const visible = isPassword && visiblePasswords[name];
        const error = (submitted || touched[name]) ? errors[name] : undefined;
        const helpId = name === 'password' ? 'password-help' : undefined;
        return (<div className={`form-field${error ? ' has-error' : ''}`}>
        <label htmlFor={name}>{label} <span className="required" aria-hidden="true">*</span></label>
        <div className="input-wrap">
          <input id={name} name={name} ref={element => { if (element)
            inputs.current[name] = element; }} type={isPassword ? (visible ? 'text' : 'password') : name === 'email' ? 'email' : 'text'} value={fields[name]} onChange={event => updateField(name, event.target.value)} onBlur={() => setTouched(current => ({ ...current, [name]: true }))} placeholder={placeholder} autoComplete={autoComplete} required disabled={pending} spellCheck={false} autoCapitalize={isPassword || name === 'email' ? 'none' : 'words'} aria-invalid={Boolean(error)} aria-describedby={[helpId, error ? `${name}-error` : undefined].filter(Boolean).join(' ') || undefined} minLength={isPassword ? MIN_PASSWORD_LENGTH : undefined}/>
          {isPassword && (<button className="password-toggle" type="button" disabled={pending} aria-controls={name} aria-pressed={Boolean(visible)} aria-label={`${visible ? 'Ẩn' : 'Hiện'} ${name === 'confirmPassword' ? 'mật khẩu xác nhận' : 'mật khẩu'}`} onClick={() => setVisiblePasswords(current => ({ ...current, [name]: !current[name] }))}>
              <Icon name={visible ? 'eyeOff' : 'eye'} size={19}/>
            </button>)}
        </div>
        {name === 'password' && <p className="field-hint" id="password-help">Sử dụng ít nhất {MIN_PASSWORD_LENGTH} ký tự cho mật khẩu của bạn.</p>}
        {error && <p className="field-error" id={`${name}-error`}><Icon name="info" size={14}/>{error}</p>}
      </div>);
    }
    return (<div className="registration-content" id="dang-ky" tabIndex={-1}>
      <div className="form-heading">
        <span className="eyebrow">CHÀO MỪNG ĐẾN JOBCONNECT</span>
        <h1>Tạo tài khoản mới</h1>
        <p>{accountType === 'employer' ? 'Quản trị viên sẽ đối chiếu thông tin công ty trước khi gửi email kích hoạt tài khoản nhà tuyển dụng.' : 'Bắt đầu tìm kiếm cơ hội dành riêng cho bạn.'}</p>
      </div>
      <form noValidate onSubmit={handleSubmit} aria-busy={pending}>
        <fieldset className="account-picker" disabled={pending}>
          <legend className="sr-only">Bạn muốn đăng ký với vai trò nào?</legend>
          {['candidate', 'employer'].map(type => (<label key={type} className={`account-option${accountType === type ? ' selected' : ''}`}>
              <input type="radio" name="accountType" value={type} checked={accountType === type} onChange={() => { onAccountTypeChange(type); setFeedback(null); setServerErrors({}); }}/>
              <Icon name={type === 'candidate' ? 'user' : 'building'} size={19}/>
              <span>{type === 'candidate' ? 'Ứng viên' : 'Nhà tuyển dụng'}</span>
            </label>))}
        </fieldset>
        {renderField('fullName', 'Họ và tên', 'Nhập họ và tên của bạn', 'name')}
        {renderField('email', 'Địa chỉ email', 'ban@example.com', 'email')}
        {accountType === 'employer' && <>
          {renderField('companyName', 'Tên pháp lý của công ty', 'Tên trên giấy đăng ký doanh nghiệp', 'organization')}
          {renderField('registrationNumber', 'Mã số doanh nghiệp hoặc mã số thuế', 'Nhập mã số đăng ký của công ty', 'off')}
          {renderField('companyAddress', 'Địa chỉ đăng ký của công ty', 'Số nhà, đường, tỉnh hoặc thành phố', 'street-address')}
        </>}
        {renderField('password', 'Mật khẩu', 'Nhập mật khẩu của bạn', 'new-password')}
        {renderField('confirmPassword', 'Xác nhận mật khẩu', 'Nhập lại mật khẩu', 'new-password')}
        <div className="form-feedback" aria-live="polite" aria-atomic="true">
          {feedback && <p className={`feedback feedback-${feedback.type}`}><Icon name={feedback.type === 'success' ? 'check' : 'info'} size={19}/>{feedback.message}</p>}
          {registeredEmail && feedback?.type === 'success' && <div className="resend-verification"><p>Chưa nhận được email? Kiểm tra thư rác hoặc gửi lại tới <b>{registeredEmail}</b>.</p><button className="button secondary" type="button" onClick={handleResendVerification} disabled={resending}>{resending ? 'Đang gửi…' : 'Gửi lại email xác thực'}</button>{resendFeedback && <p className={`feedback feedback-${resendFeedback.type}`}>{resendFeedback.message}</p>}</div>}
          {submitted && Object.keys(errors).length > 0 && <span className="sr-only">Vui lòng kiểm tra các trường có thông báo lỗi.</span>}
        </div>
        <button className="button primary submit-button" type="submit" disabled={pending}>
          {pending && <span className="spinner" aria-hidden="true"/>}
          {pending ? 'Đang gửi…' : accountType === 'employer' ? 'Gửi đăng ký xét duyệt' : 'Tạo tài khoản'}
        </button>
      </form>
      <p className="login-prompt">Bạn đã có tài khoản?{' '}
        {loginHref ? <Link href={loginHref}>Đăng nhập</Link> : <span>Đăng nhập <small>(sắp có)</small></span>}
      </p>
      <div className="privacy-note"><Icon name="shield" size={17}/><p>Thông tin đăng ký chỉ được dùng để tạo tài khoản của bạn.</p></div>
    </div>);
}
