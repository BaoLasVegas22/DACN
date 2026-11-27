import { z } from 'zod';

export const MIN_PASSWORD_LENGTH = 6;

const fullNameSchema = z.string().trim().min(1, 'Vui lòng nhập họ và tên của bạn.')
  .max(150, 'Họ và tên không được vượt quá 150 ký tự.');
const emailSchema = z.string().trim()
  .min(1, 'Vui lòng nhập địa chỉ email.')
  .max(254, 'Email không được vượt quá 254 ký tự.')
  .regex(/^[^\s@]+@[^\s@]+\.[^\s@]+$/, 'Địa chỉ email không đúng định dạng.');
const passwordSchema = z.string()
  .min(1, 'Vui lòng nhập mật khẩu.')
  .max(1024, 'Mật khẩu không được vượt quá 1024 ký tự.')
  .refine(value => value.trim().length > 0, 'Vui lòng nhập mật khẩu.')
  .min(MIN_PASSWORD_LENGTH, `Mật khẩu cần có ít nhất ${MIN_PASSWORD_LENGTH} ký tự.`);

export const accountTypeSchema = z.enum(['candidate', 'employer']);

export const registrationSchema = z.object({
  fullName: fullNameSchema,
  email: emailSchema,
  password: passwordSchema,
  confirmPassword: z.string().min(1, 'Vui lòng xác nhận mật khẩu.'),
}).refine(fields => !fields.confirmPassword || fields.confirmPassword === fields.password, {
  path: ['confirmPassword'],
  message: 'Mật khẩu xác nhận chưa trùng khớp.',
});

export const registrationPayloadSchema = z.object({
  fullName: fullNameSchema,
  email: emailSchema,
  password: passwordSchema,
  accountType: accountTypeSchema,
});

export function validateRegistration(fields) {
  const result = registrationSchema.safeParse(fields);
  if (result.success) return {};

  const errors = {};
  for (const issue of result.error.issues) {
    const field = issue.path[0];
    if (typeof field === 'string' && !Object.hasOwn(errors, field)) {
      errors[field] = issue.message;
    }
  }
  return errors;
}

export function createRegistrationPayload(fields, accountType) {
  const { fullName, email, password } = registrationSchema.parse(fields);
  return registrationPayloadSchema.parse({ fullName, email, password, accountType });
}
