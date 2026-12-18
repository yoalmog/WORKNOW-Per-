import test from 'node:test';
import assert from 'node:assert/strict';
import {
  createAcceptanceState,
  claimPriority,
  rejectPriority,
  expirePriority,
  approvePriority,
  hasSinglePriorityCandidate,
} from '../src/domain/acceptanceEngine.ts';

test('first provider receives priority and only one candidate can hold it', () => {
  let state = createAcceptanceState();
  let result = claimPriority(state, 'pro-a', 1000, 120000);
  state = result.state;
  assert.equal(result.result, 'priority');
  assert.equal(state.jobStatus, 'candidate_pending');
  assert.equal(state.activeCandidateId, 'candidate-pro-a-1000');

  result = claimPriority(state, 'pro-b', 1500, 120000);
  state = result.state;
  assert.equal(result.result, 'queued');
  assert.equal(state.candidates.filter((candidate) => candidate.status === 'priority').length, 1);
  assert.equal(hasSinglePriorityCandidate(state), true);
});

test('rejecting the priority provider promotes the next queued provider', () => {
  let state = createAcceptanceState();
  state = claimPriority(state, 'pro-a', 1000, 120000).state;
  state = claimPriority(state, 'pro-b', 1100, 120000).state;
  const first = state.activeCandidateId;
  const result = rejectPriority(state, first, 2000, 120000);
  state = result.state;
  assert.equal(result.result, 'promoted');
  assert.equal(state.candidates.find((candidate) => candidate.providerId === 'pro-a').status, 'rejected');
  assert.equal(state.candidates.find((candidate) => candidate.providerId === 'pro-b').status, 'priority');
  assert.equal(hasSinglePriorityCandidate(state), true);
});

test('expired approval window advances the queue', () => {
  let state = createAcceptanceState();
  state = claimPriority(state, 'pro-a', 1000, 120000).state;
  state = claimPriority(state, 'pro-b', 2000, 120000).state;
  const result = expirePriority(state, 121001, 120000);
  assert.equal(result.result, 'promoted');
  assert.equal(result.state.candidates.find((candidate) => candidate.providerId === 'pro-a').status, 'expired');
  assert.equal(result.state.candidates.find((candidate) => candidate.providerId === 'pro-b').status, 'priority');
});

test('customer can approve only the active candidate within the deadline', () => {
  let state = createAcceptanceState();
  state = claimPriority(state, 'pro-a', 1000, 120000).state;
  const candidateId = state.activeCandidateId;
  const result = approvePriority(state, candidateId, 5000);
  assert.equal(result.state.jobStatus, 'confirmed');
  assert.equal(result.state.candidates[0].status, 'approved');
  assert.equal(result.state.activeCandidateId, null);
  assert.throws(() => approvePriority(state, candidateId, 121000));
});

test('same provider cannot join the same queue twice', () => {
  let state = createAcceptanceState();
  state = claimPriority(state, 'pro-a', 1000).state;
  const result = claimPriority(state, 'pro-a', 1100);
  assert.equal(result.result, 'already_in_queue');
  assert.equal(result.state.candidates.length, 1);
});

test('rejecting the only candidate returns the job to searching', () => {
  let state = createAcceptanceState();
  state = claimPriority(state, 'pro-a', 1000, 120000).state;
  const result = rejectPriority(state, state.activeCandidateId, 2000, 120000);
  assert.equal(result.result, 'searching');
  assert.equal(result.state.jobStatus, 'searching');
  assert.equal(result.state.activeCandidateId, null);
  assert.equal(hasSinglePriorityCandidate(result.state), true);
});

test('confirmed jobs cannot accept more providers', () => {
  let state = createAcceptanceState();
  state = claimPriority(state, 'pro-a', 1000, 120000).state;
  state = approvePriority(state, state.activeCandidateId, 2000).state;
  assert.throws(() => claimPriority(state, 'pro-b', 3000), /no longer accepting/i);
});
