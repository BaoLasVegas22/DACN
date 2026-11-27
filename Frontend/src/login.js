import { z } from 'zod';
import { registrationPayloadSchema } from './registration.js';

export const loginAccountTypeSchema = z.enum(['candidate', 'employer', 'admin']);

// Match the mockup's credential rules and keep them consistent with registration.
export const loginSchema = registrationPayloadSchema.pick({ email: true, password: true }).extend({
  accountType: loginAccountTypeSchema,
});

export function validateLogin(fields, accountType) {
  const result = loginSchema.safeParse({ ...fields, accountType });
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

export function createLoginPayload(fields, accountType) {
  return loginSchema.parse({ ...fields, accountType });
}
