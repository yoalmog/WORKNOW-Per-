export type AppRole = 'customer' | 'provider' | 'admin' | 'support';
export type JobStatus =
  | 'published'
  | 'searching'
  | 'candidate_pending'
  | 'confirmed'
  | 'en_route'
  | 'arrived'
  | 'in_progress'
  | 'awaiting_customer_approval'
  | 'completed'
  | 'cancelled'
  | 'disputed'
  | 'expired';
export type PaymentMethod = 'cash' | 'digital';
export type PaymentStatus = 'created' | 'pending' | 'approved' | 'rejected' | 'refunded' | 'cash_reported' | 'cash_confirmed' | 'charged_back';

export type PublicProfile = {
  id: string;
  full_name: string;
  avatar_url: string | null;
  city: string | null;
  preferred_language: 'es' | 'en' | 'he';
};

export type JobCard = {
  id: string;
  title: string;
  description: string;
  category_id: string;
  offered_price: number;
  currency: 'PEN';
  city: string;
  status: JobStatus;
  payment_method: PaymentMethod;
  created_at: string;
};
