export type QueueJobStatus = 'searching' | 'candidate_pending' | 'confirmed' | 'cancelled';
export type CandidateStatus = 'priority' | 'queued' | 'approved' | 'rejected' | 'expired' | 'withdrawn';

export type QueueCandidate = {
  id: string;
  providerId: string;
  status: CandidateStatus;
  queuePosition: number;
  acceptedAt: number;
  expiresAt: number | null;
};

export type AcceptanceState = {
  jobStatus: QueueJobStatus;
  activeCandidateId: string | null;
  approvalDeadline: number | null;
  candidates: QueueCandidate[];
};

export type QueueResult = {
  state: AcceptanceState;
  result: 'priority' | 'queued' | 'already_in_queue' | 'promoted' | 'searching' | 'approved';
};

export const DEFAULT_APPROVAL_WINDOW_MS = 120_000;

function activePriority(state: AcceptanceState) {
  return state.candidates.filter((candidate) => candidate.status === 'priority');
}

function assertInvariant(state: AcceptanceState) {
  const active = activePriority(state);
  if (active.length > 1) {
    throw new Error('Invariant violation: more than one priority candidate.');
  }
  if (state.activeCandidateId === null && active.length !== 0) {
    throw new Error('Invariant violation: priority candidate exists without an active job holder.');
  }
  if (state.activeCandidateId !== null && active[0]?.id !== state.activeCandidateId) {
    throw new Error('Invariant violation: active candidate does not match the priority record.');
  }
}

export function createAcceptanceState(): AcceptanceState {
  return {
    jobStatus: 'searching',
    activeCandidateId: null,
    approvalDeadline: null,
    candidates: [],
  };
}

function promoteNext(state: AcceptanceState, now: number, approvalWindowMs: number): AcceptanceState {
  const next = [...state.candidates]
    .filter((candidate) => candidate.status === 'queued')
    .sort((a, b) => a.queuePosition - b.queuePosition || a.acceptedAt - b.acceptedAt)[0];

  if (!next) {
    const result: AcceptanceState = {
      ...state,
      jobStatus: 'searching',
      activeCandidateId: null,
      approvalDeadline: null,
    };
    assertInvariant(result);
    return result;
  }

  const candidates = state.candidates.map((candidate) =>
    candidate.id === next.id
      ? { ...candidate, status: 'priority' as const, expiresAt: now + approvalWindowMs }
      : candidate,
  );

  const result: AcceptanceState = {
    ...state,
    jobStatus: 'candidate_pending',
    activeCandidateId: next.id,
    approvalDeadline: now + approvalWindowMs,
    candidates,
  };
  assertInvariant(result);
  return result;
}

export function claimPriority(
  input: AcceptanceState,
  providerId: string,
  now = Date.now(),
  approvalWindowMs = DEFAULT_APPROVAL_WINDOW_MS,
): QueueResult {
  if (input.jobStatus === 'confirmed' || input.jobStatus === 'cancelled') {
    throw new Error('This job is no longer accepting candidates.');
  }
  if (
    input.candidates.some(
      (candidate) =>
        candidate.providerId === providerId &&
        ['priority', 'queued', 'approved'].includes(candidate.status),
    )
  ) {
    return { state: input, result: 'already_in_queue' };
  }

  let state = input;
  if (state.activeCandidateId && state.approvalDeadline !== null && state.approvalDeadline <= now) {
    const expiredId = state.activeCandidateId;
    state = {
      ...state,
      candidates: state.candidates.map((candidate) =>
        candidate.id === expiredId ? { ...candidate, status: 'expired' } : candidate,
      ),
      activeCandidateId: null,
      approvalDeadline: null,
    };
    state = promoteNext(state, now, approvalWindowMs);
  }

  const queuePosition =
    state.candidates.reduce((max, candidate) => Math.max(max, candidate.queuePosition), 0) + 1;
  const candidate: QueueCandidate = {
    id: `candidate-${providerId}-${now}`,
    providerId,
    status: state.activeCandidateId ? 'queued' : 'priority',
    queuePosition,
    acceptedAt: now,
    expiresAt: state.activeCandidateId ? null : now + approvalWindowMs,
  };

  state = {
    ...state,
    jobStatus: 'candidate_pending',
    activeCandidateId: state.activeCandidateId ?? candidate.id,
    approvalDeadline: state.activeCandidateId ? state.approvalDeadline : now + approvalWindowMs,
    candidates: [...state.candidates, candidate],
  };
  assertInvariant(state);
  return { state, result: candidate.status === 'priority' ? 'priority' : 'queued' };
}

export function rejectPriority(
  input: AcceptanceState,
  candidateId: string,
  now = Date.now(),
  approvalWindowMs = DEFAULT_APPROVAL_WINDOW_MS,
): QueueResult {
  if (input.activeCandidateId !== candidateId) {
    throw new Error('Only the active priority candidate can be rejected.');
  }
  const state: AcceptanceState = {
    ...input,
    activeCandidateId: null,
    approvalDeadline: null,
    candidates: input.candidates.map((candidate) =>
      candidate.id === candidateId ? { ...candidate, status: 'rejected' } : candidate,
    ),
  };
  const next = promoteNext(state, now, approvalWindowMs);
  return { state: next, result: next.activeCandidateId ? 'promoted' : 'searching' };
}

export function expirePriority(
  input: AcceptanceState,
  now = Date.now(),
  approvalWindowMs = DEFAULT_APPROVAL_WINDOW_MS,
): QueueResult {
  if (!input.activeCandidateId || input.approvalDeadline === null || input.approvalDeadline > now) {
    return { state: input, result: 'already_in_queue' };
  }
  const expiredId = input.activeCandidateId;
  const state: AcceptanceState = {
    ...input,
    activeCandidateId: null,
    approvalDeadline: null,
    candidates: input.candidates.map((candidate) =>
      candidate.id === expiredId ? { ...candidate, status: 'expired' } : candidate,
    ),
  };
  const next = promoteNext(state, now, approvalWindowMs);
  return { state: next, result: next.activeCandidateId ? 'promoted' : 'searching' };
}

export function approvePriority(
  input: AcceptanceState,
  candidateId: string,
  now = Date.now(),
): QueueResult {
  if (input.jobStatus !== 'candidate_pending' || input.activeCandidateId !== candidateId) {
    throw new Error('This candidate is not currently awaiting approval.');
  }
  if (input.approvalDeadline !== null && input.approvalDeadline <= now) {
    throw new Error('The approval window has expired.');
  }
  const state: AcceptanceState = {
    ...input,
    jobStatus: 'confirmed',
    approvalDeadline: null,
    candidates: input.candidates.map((candidate) =>
      candidate.id === candidateId ? { ...candidate, status: 'approved', expiresAt: null } : candidate,
    ),
  };
  assertInvariant({ ...state, activeCandidateId: null });
  state.activeCandidateId = null;
  return { state, result: 'approved' };
}

export function hasSinglePriorityCandidate(state: AcceptanceState) {
  return (
    activePriority(state).length <= 1 &&
    (state.activeCandidateId === null
      ? activePriority(state).length === 0
      : activePriority(state)[0]?.id === state.activeCandidateId)
  );
}
