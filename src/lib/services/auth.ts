import { requireSupabase } from '../supabase';
import { normalizeEmail, validateAuthInput } from '../../domain/authValidation';

export type AuthLocale = 'es' | 'en' | 'he';

export async function signInWithEmail(email: string, password: string) {
  const errors = validateAuthInput({ email, password, mode: 'sign_in' });
  if (Object.values(errors).some(Boolean)) throw new Error(Object.values(errors).find(Boolean));

  const client = requireSupabase();
  const { data, error } = await client.auth.signInWithPassword({
    email: normalizeEmail(email),
    password,
  });
  if (error) throw new Error(error.message);
  return data;
}

export async function signUpWithEmail(input: {
  email: string;
  password: string;
  fullName: string;
  locale: AuthLocale;
}) {
  const errors = validateAuthInput({ ...input, mode: 'sign_up' });
  if (Object.values(errors).some(Boolean)) throw new Error(Object.values(errors).find(Boolean));

  const client = requireSupabase();
  const { data, error } = await client.auth.signUp({
    email: normalizeEmail(input.email),
    password: input.password,
    options: {
      data: {
        full_name: input.fullName.trim(),
        preferred_language: input.locale,
      },
    },
  });
  if (error) throw new Error(error.message);
  return {
    ...data,
    requiresEmailConfirmation: !data.session,
  };
}

export async function signOut() {
  const client = requireSupabase();
  const { error } = await client.auth.signOut();
  if (error) throw new Error(error.message);
}
