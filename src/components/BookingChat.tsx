import { useRef, useState } from 'react';
import {
  Check,
  ImagePlus,
  MessageSquare,
  Send,
  Tag,
  X,
} from 'lucide-react';
import { COPY, money } from '../data/worknowData';
import { readFilesAsDataUrls } from '../lib/storage';
import type { ChatMessage, Job, Locale, Mode } from '../types/database';
import { Button, StatusPill } from './ui';

type SendPayload = {
  body: string;
  imageUrl?: string;
  offerAmount?: number;
};

type Props = {
  jobs: Job[];
  activeJob: Job | null;
  messages: ChatMessage[];
  mode: Mode;
  locale: Locale;
  onSelectJob: (jobId: string) => void;
  onSend: (payload: SendPayload) => void;
  onRespondOffer: (messageId: string, action: 'accepted' | 'rejected') => void;
};

export function BookingChat({
  jobs,
  activeJob,
  messages,
  mode,
  locale,
  onSelectJob,
  onSend,
  onRespondOffer,
}: Props) {
  const [draft, setDraft] = useState('');
  const [pendingPhoto, setPendingPhoto] = useState<string | null>(null);
  const [offerOpen, setOfferOpen] = useState(false);
  const [offerDraft, setOfferDraft] = useState('');
  const fileRef = useRef<HTMLInputElement | null>(null);

  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const senderRole = mode === 'provider' ? 'provider' : 'customer';

  const jobMessages = activeJob
    ? messages.filter((m) => m.jobId === activeJob.id)
    : [];

  const quickReplies = [
    t('quickReply1'),
    t('quickReply2'),
    t('quickReply3'),
    t('quickReply4'),
  ];

  const handlePhotoChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const urls = await readFilesAsDataUrls(e.target.files, 1);
    if (urls[0]) setPendingPhoto(urls[0]);
    e.target.value = '';
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const text = draft.trim();
    if (!text && !pendingPhoto) return;
    onSend({
      body: text || (pendingPhoto ? '📷' : ''),
      imageUrl: pendingPhoto ?? undefined,
    });
    setDraft('');
    setPendingPhoto(null);
  };

  const handleSendOffer = (e: React.FormEvent) => {
    e.preventDefault();
    const amount = Number(offerDraft);
    if (!Number.isFinite(amount) || amount <= 0) return;
    onSend({
      body: `${t('offerLabel')}: ${money(amount)}`,
      offerAmount: amount,
    });
    setOfferDraft('');
    setOfferOpen(false);
  };

  const openOfferComposer = () => {
    setOfferOpen((prev) => {
      if (!prev && activeJob) setOfferDraft(String(activeJob.price));
      return !prev;
    });
  };

  return (
    <div className="rounded-[20px] border border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface)] shadow-[var(--wn-shadow-sm)] overflow-hidden grid lg:grid-cols-[270px_1fr]">
      {/* Multi-job Inbox Thread List */}
      <aside className="border-b lg:border-b-0 lg:border-e border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface-low)]/60 flex flex-col max-h-[220px] lg:max-h-[620px]">
        <div className="px-4 py-3.5 border-b border-[var(--wn-outline-variant)]/30 flex items-center justify-between">
          <span className="font-display text-sm font-bold text-[var(--wn-ink)]">
            {t('inboxThreads')}
          </span>
          <span className="rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] px-2 py-0.5 text-[11px] font-bold tabular-nums">
            {jobs.length}
          </span>
        </div>

        {jobs.length === 0 ? (
          <div className="p-4 text-xs text-[var(--wn-ink-variant)] text-center">
            {t('noThreads')}
          </div>
        ) : (
          <div className="overflow-y-auto divide-y divide-[var(--wn-outline-variant)]/25">
            {jobs.map((item) => {
              const selected = activeJob?.id === item.id;
              const threadMsgs = messages.filter((m) => m.jobId === item.id);
              const lastMsg = threadMsgs[threadMsgs.length - 1];
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => onSelectJob(item.id)}
                  className={`w-full p-3.5 text-start transition cursor-pointer space-y-1 ${
                    selected
                      ? 'bg-[var(--wn-secondary-container)]/75'
                      : 'hover:bg-[var(--wn-surface-mid)]/60'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono-num text-[11px] font-semibold text-[var(--wn-primary)]">
                      {item.id}
                    </span>
                    <StatusPill status={item.status} locale={locale} />
                  </div>
                  <div className="font-semibold text-xs text-[var(--wn-ink)] truncate">
                    {item.title}
                  </div>
                  <div className="flex items-center justify-between gap-2 text-[11px] text-[var(--wn-ink-variant)]">
                    <span className="truncate">
                      {lastMsg ? lastMsg.body : item.activeProvider?.name ?? item.district}
                    </span>
                    <span className="font-mono-num shrink-0">{money(item.price)}</span>
                  </div>
                </button>
              );
            })}
          </div>
        )}
      </aside>

      {/* Active Thread Panel */}
      <div className="flex flex-col min-h-[460px]">
        <div className="border-b border-[var(--wn-outline-variant)]/40 px-5 py-4 flex items-start justify-between gap-4">
          <div className="space-y-0.5 min-w-0">
            <div className="inline-flex items-center gap-2">
              <MessageSquare className="w-5 h-5 text-[var(--wn-primary)] shrink-0" />
              <h1 className="font-display text-[19px] font-bold text-[var(--wn-ink)] truncate">
                {activeJob ? activeJob.title : t('chatTitle')}
              </h1>
            </div>
            <p className="text-xs text-[var(--wn-ink-variant)] truncate">
              {activeJob
                ? `${activeJob.district} · ${money(activeJob.price)} · ${t('chatSub')}`
                : t('chatSub')}
            </p>
          </div>
          {activeJob && (
            <span className="font-mono-num text-xs font-bold text-[var(--wn-primary)] bg-[var(--wn-secondary-container)]/70 rounded-full px-3 py-1 shrink-0">
              {activeJob.id}
            </span>
          )}
        </div>

        {!activeJob ? (
          <div className="flex-1 p-8 flex items-center justify-center text-center text-sm text-[var(--wn-ink-variant)]">
            {t('noJob')}
          </div>
        ) : (
          <>
            {/* Message Stream */}
            <div className="flex-1 h-[320px] max-h-[380px] overflow-y-auto p-5 space-y-3 bg-[var(--wn-bg)]">
              {jobMessages.length === 0 ? (
                <div className="h-full flex items-center justify-center text-center text-sm text-[var(--wn-ink-variant)]">
                  {t('chatEmpty')}
                </div>
              ) : (
                jobMessages.map((msg) => {
                  const mine = msg.senderRole === senderRole;
                  const isOffer = typeof msg.offerAmount === 'number' && msg.offerAmount > 0;
                  return (
                    <div
                      key={msg.id}
                      className={`flex flex-col ${mine ? 'items-end' : 'items-start'}`}
                    >
                      <div
                        className={`max-w-[85%] sm:max-w-[75%] rounded-[18px] px-4 py-2.5 text-sm leading-relaxed space-y-2 ${
                          isOffer
                            ? 'bg-[var(--wn-surface)] text-[var(--wn-ink)] border-2 border-[var(--wn-primary)]/45 shadow-[var(--wn-shadow-sm)]'
                            : mine
                              ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                              : 'bg-[var(--wn-surface)] text-[var(--wn-ink)] border border-[var(--wn-outline-variant)]/40'
                        }`}
                      >
                        <div className="flex items-center justify-between gap-3 text-[11px] font-semibold opacity-75">
                          <span>{msg.senderName}</span>
                          {isOffer && (
                            <span className="inline-flex items-center gap-1 text-[var(--wn-primary)] opacity-100">
                              <Tag className="w-3 h-3" />
                              {t('offerLabel')}
                            </span>
                          )}
                        </div>

                        {msg.imageUrl && (
                          <img
                            src={msg.imageUrl}
                            alt=""
                            className="rounded-[12px] max-h-52 w-full object-cover border border-black/10"
                          />
                        )}

                        {isOffer ? (
                          <div className="space-y-2.5">
                            <div className="flex items-baseline justify-between gap-4">
                              <span className="font-mono-num text-2xl font-bold text-[var(--wn-primary)]">
                                {money(msg.offerAmount!)}
                              </span>
                              <span
                                className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold uppercase ${
                                  msg.offerStatus === 'accepted'
                                    ? 'bg-[#DCFCE7] text-[#15803D]'
                                    : msg.offerStatus === 'rejected'
                                      ? 'bg-[#FEE2E2] text-[#B91C1C]'
                                      : 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)]'
                                }`}
                              >
                                {msg.offerStatus === 'accepted'
                                  ? t('offerAccepted')
                                  : msg.offerStatus === 'rejected'
                                    ? t('offerRejected')
                                    : t('offerPending')}
                              </span>
                            </div>

                            {msg.offerStatus === 'pending' && !mine && (
                              <div className="flex gap-2">
                                <Button
                                  size="sm"
                                  className="flex-1"
                                  onClick={() => onRespondOffer(msg.id, 'accepted')}
                                >
                                  <Check className="w-3.5 h-3.5" />
                                  <span>{t('acceptOffer')}</span>
                                </Button>
                                <Button
                                  size="sm"
                                  variant="secondary"
                                  onClick={() => onRespondOffer(msg.id, 'rejected')}
                                >
                                  <X className="w-3.5 h-3.5" />
                                  <span>{t('rejectOffer')}</span>
                                </Button>
                              </div>
                            )}
                          </div>
                        ) : (
                          <p dir={isRtl ? 'rtl' : 'ltr'}>{msg.body}</p>
                        )}
                      </div>
                      <span className="mt-1 px-1 font-mono-num text-[11px] text-[var(--wn-ink-subtle)]">
                        {msg.createdAt}
                      </span>
                    </div>
                  );
                })
              )}
            </div>

            {/* Quick Reply Chips */}
            <div className="border-t border-[var(--wn-outline-variant)]/30 px-4 pt-3 pb-1 flex gap-2 overflow-x-auto no-scrollbar">
              {quickReplies.map((reply) => (
                <button
                  key={reply}
                  type="button"
                  onClick={() => onSend({ body: reply })}
                  className="shrink-0 rounded-full bg-[var(--wn-surface-low)] hover:bg-[var(--wn-secondary-container)] text-[var(--wn-ink)] border border-[var(--wn-outline-variant)]/40 px-3 py-1 text-xs font-medium transition cursor-pointer"
                >
                  {reply}
                </button>
              ))}
            </div>

            {/* Inline Price Counter-Offer Composer */}
            {offerOpen && (
              <form
                onSubmit={handleSendOffer}
                className="mx-4 mt-2 rounded-[14px] bg-[var(--wn-secondary-container)]/50 border border-[var(--wn-primary)]/35 p-3 flex flex-wrap items-center gap-2"
              >
                <span className="text-xs font-semibold text-[var(--wn-primary)] inline-flex items-center gap-1.5">
                  <Tag className="w-4 h-4" />
                  {t('offerLabel')}
                </span>
                <div className="relative flex-1 min-w-[120px]">
                  <span className="absolute start-3 top-1/2 -translate-y-1/2 text-xs font-bold text-[var(--wn-ink-variant)]">
                    S/
                  </span>
                  <input
                    type="number"
                    min={10}
                    max={10000}
                    value={offerDraft}
                    onChange={(e) => setOfferDraft(e.target.value)}
                    placeholder={t('offerPlaceholder')}
                    className="w-full h-9 rounded-full bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/60 ps-8 pe-3 text-sm font-mono-num font-bold text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
                  />
                </div>
                <Button size="sm" type="submit" disabled={!offerDraft || Number(offerDraft) <= 0}>
                  {t('sendOffer')}
                </Button>
                <button
                  type="button"
                  onClick={() => setOfferOpen(false)}
                  aria-label={t('close')}
                  className="w-8 h-8 rounded-full bg-[var(--wn-surface)] text-[var(--wn-ink-variant)] inline-flex items-center justify-center cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              </form>
            )}

            {/* Pending photo preview */}
            {pendingPhoto && (
              <div className="mx-4 mt-2 flex items-center gap-3">
                <div className="relative w-16 h-16 rounded-[12px] overflow-hidden border border-[var(--wn-primary)]/40">
                  <img src={pendingPhoto} alt="" className="w-full h-full object-cover" />
                  <button
                    type="button"
                    onClick={() => setPendingPhoto(null)}
                    aria-label={t('removePhoto')}
                    className="absolute top-0.5 end-0.5 w-5 h-5 rounded-full bg-black/70 text-white flex items-center justify-center cursor-pointer"
                  >
                    <X className="w-3 h-3" />
                  </button>
                </div>
              </div>
            )}

            {/* Composer */}
            <form onSubmit={handleSubmit} className="p-4 flex items-center gap-2">
              <input
                ref={fileRef}
                type="file"
                accept="image/*"
                onChange={handlePhotoChange}
                className="hidden"
              />
              <button
                type="button"
                onClick={() => fileRef.current?.click()}
                aria-label={t('attachPhoto')}
                title={t('attachPhoto')}
                className="w-10 h-10 rounded-full bg-[var(--wn-surface-low)] hover:bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center shrink-0 transition cursor-pointer"
              >
                <ImagePlus className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={openOfferComposer}
                aria-label={t('makeOffer')}
                title={t('makeOffer')}
                className={`h-10 rounded-full px-3 inline-flex items-center gap-1.5 text-xs font-bold shrink-0 transition cursor-pointer ${
                  offerOpen
                    ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                    : 'bg-[var(--wn-surface-low)] hover:bg-[var(--wn-secondary-container)] text-[var(--wn-primary)]'
                }`}
              >
                <Tag className="w-3.5 h-3.5" />
                <span className="hidden sm:inline">{t('makeOffer')}</span>
              </button>
              <input
                type="text"
                value={draft}
                onChange={(e) => setDraft(e.target.value)}
                placeholder={t('chatPlaceholder')}
                dir={isRtl ? 'rtl' : 'ltr'}
                className="flex-1 min-h-[44px] rounded-full border border-[var(--wn-outline-variant)]/60 bg-[var(--wn-surface-low)] px-4 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-2 focus:outline-[var(--wn-primary)]"
              />
              <Button
                type="submit"
                disabled={!draft.trim() && !pendingPhoto}
                className="shrink-0"
              >
                <Send className="w-4 h-4" />
                <span className="hidden sm:inline">{t('send')}</span>
              </Button>
            </form>
          </>
        )}
      </div>
    </div>
  );
}
