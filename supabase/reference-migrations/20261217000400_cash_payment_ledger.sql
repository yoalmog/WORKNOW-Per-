-- Cash collection is between the customer and the provider. WORKNOW records the event and commission receivable.
create unique index payments_one_cash_payment_per_booking_idx
  on public.payments(booking_id) where method = 'cash';

create or replace function private.report_cash_payment(p_booking_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_booking public.bookings%rowtype;
  v_job public.jobs%rowtype;
  v_payment_id uuid;
  v_fee numeric(12,2);
  v_rate numeric(6,3) := 10.000;
begin
  select * into v_booking from public.bookings where id = p_booking_id for update;
  if not found then raise exception 'Booking not found'; end if;
  if v_booking.customer_id is distinct from v_uid then raise exception 'Only the customer can report the cash payment'; end if;
  select * into v_job from public.jobs where id = v_booking.job_id for update;
  if v_job.payment_method <> 'cash' then raise exception 'This booking is not configured for cash'; end if;
  if v_job.status <> 'completed' then raise exception 'Cash can be reported only after completion'; end if;

  v_fee := round(v_booking.agreed_price * v_rate / 100, 2);
  insert into public.payments (
    booking_id, payer_id, provider_id, method, status, gross_amount,
    platform_fee, provider_net_amount, provider_name, external_reference, cash_commission_due, paid_at
  ) values (
    v_booking.id, v_booking.customer_id, v_booking.provider_id, 'cash', 'cash_reported',
    v_booking.agreed_price, v_fee, v_booking.agreed_price - v_fee,
    'cash', 'cash:' || v_booking.id::text, true, now()
  ) on conflict (external_reference) do nothing
  returning id into v_payment_id;

  if v_payment_id is null then
    select id into v_payment_id from public.payments where external_reference = 'cash:' || v_booking.id::text;
  end if;
  insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
    values (v_uid, 'booking', v_booking.id, 'cash_payment_reported', jsonb_build_object('payment_id', v_payment_id, 'platform_fee_due', v_fee));
  return jsonb_build_object('result', 'cash_reported', 'payment_id', v_payment_id, 'platform_fee_due', v_fee);
end;
$$;

create or replace function private.confirm_cash_payment(p_booking_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = pg_catalog, public, private
as $$
declare
  v_uid uuid := auth.uid();
  v_booking public.bookings%rowtype;
  v_payment public.payments%rowtype;
begin
  select * into v_booking from public.bookings where id = p_booking_id for update;
  if not found then raise exception 'Booking not found'; end if;
  if v_booking.provider_id is distinct from v_uid then raise exception 'Only the assigned provider can confirm cash receipt'; end if;
  select * into v_payment from public.payments where booking_id = p_booking_id and method = 'cash' for update;
  if not found or v_payment.status <> 'cash_reported' then raise exception 'No customer-reported cash payment is awaiting confirmation'; end if;
  update public.payments set status = 'cash_confirmed', updated_at = now() where id = v_payment.id;
  insert into public.audit_events (actor_id, entity_type, entity_id, action, metadata)
    values (v_uid, 'booking', v_booking.id, 'cash_payment_confirmed', jsonb_build_object('payment_id', v_payment.id));
  return jsonb_build_object('result', 'cash_confirmed', 'payment_id', v_payment.id, 'platform_commission_due', v_payment.platform_fee);
end;
$$;

create or replace function public.report_cash_payment(p_booking_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.report_cash_payment(p_booking_id); $$;
create or replace function public.confirm_cash_payment(p_booking_id uuid)
returns jsonb language sql security invoker set search_path = pg_catalog, public, private
as $$ select private.confirm_cash_payment(p_booking_id); $$;
revoke all on function private.report_cash_payment(uuid) from public, anon, authenticated;
revoke all on function private.confirm_cash_payment(uuid) from public, anon, authenticated;
grant execute on function private.report_cash_payment(uuid) to authenticated;
grant execute on function private.confirm_cash_payment(uuid) to authenticated;
revoke all on function public.report_cash_payment(uuid) from public, anon;
revoke all on function public.confirm_cash_payment(uuid) from public, anon;
grant execute on function public.report_cash_payment(uuid) to authenticated;
grant execute on function public.confirm_cash_payment(uuid) to authenticated;
