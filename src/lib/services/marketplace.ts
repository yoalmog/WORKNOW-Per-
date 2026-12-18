import { requireSupabase } from '../supabase';
import type { JobStatus, PaymentMethod } from '../../types/database';

export type CreateJobInput = {
  categoryId: string;
  title: string;
  description: string;
  offeredPrice: number;
  paymentMethod: PaymentMethod;
  city: string;
  region?: string;
  addressLine: string;
  district?: string;
  referenceNote?: string;
  latitude?: number;
  longitude?: number;
  scheduledFor?: string;
  isUrgent?: boolean;
};

export type RpcResult = Record<string, unknown>;

async function runRpc(name: string, args: Record<string, unknown>): Promise<RpcResult> {
  const client = requireSupabase();
  const { data, error } = await client.rpc(name, args);
  if (error) throw new Error(`${name}: ${error.message}`);
  if (data && typeof data === 'object') return data as RpcResult;
  return { result: data };
}

export async function createJob(input: CreateJobInput) {
  return runRpc('create_job', {
    p_category_id: input.categoryId,
    p_title: input.title,
    p_description: input.description,
    p_offered_price: input.offeredPrice,
    p_payment_method: input.paymentMethod,
    p_city: input.city,
    p_region: input.region ?? input.city,
    p_address_line: input.addressLine,
    p_district: input.district ?? null,
    p_reference_note: input.referenceNote ?? null,
    p_exact_latitude: input.latitude ?? null,
    p_exact_longitude: input.longitude ?? null,
    p_scheduled_for: input.scheduledFor ?? null,
    p_is_urgent: input.isUrgent ?? false,
  });
}

export function claimJobPriority(jobId: string) {
  return runRpc('claim_job_priority', { p_job_id: jobId });
}

export function approveJobCandidate(jobId: string) {
  return runRpc('approve_job_candidate', { p_job_id: jobId });
}

export function rejectJobCandidate(jobId: string) {
  return runRpc('reject_job_candidate', { p_job_id: jobId });
}

export function withdrawJobPriority(jobId: string) {
  return runRpc('withdraw_job_priority', { p_job_id: jobId });
}

export function cancelJob(jobId: string, reason: string) {
  return runRpc('cancel_job', { p_job_id: jobId, p_reason: reason });
}

export function advanceJobStatus(jobId: string, nextStatus: Extract<JobStatus, 'en_route' | 'arrived' | 'in_progress' | 'awaiting_customer_approval'>) {
  return runRpc('advance_job_status', { p_job_id: jobId, p_next_status: nextStatus });
}

export function confirmJobCompletion(jobId: string) {
  return runRpc('confirm_job_completion', { p_job_id: jobId });
}

export function reportCashPayment(bookingId: string) {
  return runRpc('report_cash_payment', { p_booking_id: bookingId });
}

export function confirmCashPayment(bookingId: string) {
  return runRpc('confirm_cash_payment', { p_booking_id: bookingId });
}

export async function subscribeToJob(jobId: string, onChange: (job: Record<string, unknown>) => void) {
  const client = requireSupabase();
  const channel = client
    .channel(`worknow-job-${jobId}`)
    .on('postgres_changes', {
      event: 'UPDATE',
      schema: 'public',
      table: 'jobs',
      filter: `id=eq.${jobId}`,
    }, (payload) => onChange(payload.new as Record<string, unknown>))
    .subscribe();

  return () => {
    void client.removeChannel(channel);
  };
}
