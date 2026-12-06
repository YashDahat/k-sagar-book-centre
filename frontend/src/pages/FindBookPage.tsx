import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { useCreateHunt, useMyHunts } from '@/hooks/ksagarHooks';
import { supportService } from '@/services/supportService';
import { HankoStamp, usePageTitle } from '@/components/site/bits';
import type { HuntCreated, HuntRequest } from '@/services/ksagarService';

const DRAFT = 'ksagar.hunt.draft';
const PHONE = /^(?:\+?91|0)?[6-9]\d{9}$/;
const invalid = 'border-destructive focus-visible:ring-destructive';
const field = 'mt-1 block min-h-[2.75rem] w-full rounded border bg-background px-3 text-base';

interface FormState {
  kind: 'SINGLE' | 'LIST'; title: string; author: string; publisher: string; edition: string; language: string; quantity: string;
  listText: string; examOrCourse: string; copies: string; fulfilmentPreference: 'PICKUP' | 'DELIVERY'; pincode: string; phone: string; note: string; listPhotoUrl: string;
}
const empty: FormState = {
  kind: 'SINGLE', title: '', author: '', publisher: '', edition: '', language: 'ANY', quantity: '1', listText: '', examOrCourse: '', copies: '1',
  fulfilmentPreference: 'PICKUP', pincode: '', phone: '', note: '', listPhotoUrl: '',
};

function load(params: URLSearchParams): FormState {
  let base = empty;
  try { const raw = localStorage.getItem(DRAFT); if (raw) base = { ...empty, ...JSON.parse(raw) }; } catch { /* storage unavailable */ }
  const title = params.get('title'); const list = params.get('list');
  if (title) base = { ...base, kind: 'SINGLE', title };
  if (params.get('tab') === 'list' || list) base = { ...base, kind: 'LIST', listText: list ?? base.listText };
  return base;
}

export default function FindBookPage() {
  usePageTitle("Find this book for me | K'sagar Book Centre, Pune");
  const { isAuthenticated } = useAuth();
  const nav = useNavigate();
  const [params] = useSearchParams();
  const [f, setF] = useState<FormState>(() => load(params));
  const [touched, setTouched] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [done, setDone] = useState<HuntCreated | null>(null);
  const create = useCreateHunt();
  const { data: mine } = useMyHunts();
  const set = (p: Partial<FormState>) => { setTouched(true); setF((s) => ({ ...s, ...p })); };

  useEffect(() => { try { localStorage.setItem(DRAFT, JSON.stringify(f)); } catch { /* ignore */ } }, [f]);

  const errors = useMemo(() => {
    const e: Record<string, string> = {};
    if (f.kind === 'SINGLE') {
      if (f.title.trim().length < 2 || f.title.length > 200) e.title = 'Enter the book title (2 to 200 characters).';
      const q = Number(f.quantity); if (!Number.isInteger(q) || q < 1 || q > 20) e.quantity = 'Quantity must be 1 to 20.';
    } else {
      if (f.listText.trim().length < 1 || f.listText.length > 4000) e.listText = 'Paste your list, one title per line (up to 4,000 characters).';
      const c = Number(f.copies); if (!Number.isInteger(c) || c < 1 || c > 200) e.copies = 'Copies must be 1 to 200.';
    }
    if (!PHONE.test(f.phone.replace(/[\s-]/g, ''))) e.phone = 'Enter a 10-digit Indian mobile number.';
    if (f.fulfilmentPreference === 'DELIVERY' && !/^[1-9]\d{5}$/.test(f.pincode)) e.pincode = 'Enter a 6-digit pincode for delivery.';
    if (f.note.length > 500) e.note = 'Notes can be up to 500 characters.';
    return e;
  }, [f]);
  const valid = Object.keys(errors).length === 0;

  const body = (): HuntRequest => {
    const common = { fulfilmentPreference: f.fulfilmentPreference, phone: f.phone.replace(/[\s-]/g, ''), pincode: f.fulfilmentPreference === 'DELIVERY' ? f.pincode : undefined, note: f.note || undefined, listPhotoUrl: f.listPhotoUrl || undefined };
    return f.kind === 'SINGLE'
      ? { kind: 'SINGLE', ...common, title: f.title.trim(), author: f.author || undefined, publisher: f.publisher || undefined, edition: f.edition || undefined, language: f.language, quantity: Number(f.quantity) }
      : { kind: 'LIST', ...common, listText: f.listText, examOrCourse: f.examOrCourse || undefined, copies: Number(f.copies) };
  };

  const submit = () => {
    if (!isAuthenticated) { nav('/login?redirect=%2Ffind-a-book'); return; }
    create.mutate(body(), { onSuccess: (r) => { setDone(r); try { localStorage.removeItem(DRAFT); } catch { /* ignore */ } } });
  };

  const onPhoto = async (file: File | undefined) => {
    if (!file) return;
    setUploading(true);
    try { const a = await supportService.uploadAttachment(file); set({ listPhotoUrl: a.url }); } finally { setUploading(false); }
  };

  if (done) {
    return (
      <div className="page page--narrow space-y-4" role="status">
        <div className="ticket flex items-center gap-4 p-6">
          <HankoStamp className="h-20 w-20">Hunt on</HankoStamp>
          <div><h1 className="font-display text-3xl font-bold">Request sent, the hunt is on.</h1><p>Your hunt number is <strong>{done.huntNumber}</strong>. We start looking during shop hours (10 AM–9 PM) and email you at each step.</p></div>
        </div>
        <div className="flex flex-wrap gap-3"><Link className="btn-saffron" to={`/find-a-book/${done.huntId}`}>Track this hunt</Link><Link className="link-ink" to="/my-books">My books</Link><Link className="link-ink" to="/account">My account</Link><Link className="link-ink" to="/support">Need help?</Link></div>
      </div>
    );
  }

  return (
    <div className="page page--narrow space-y-6">
      <header>
        <p className="font-label num-label">The hunt <span className="edition-stamp ml-2" style={{ color: '#B23A22' }}>New</span></p>
        <h1 className="font-display text-[clamp(2rem,1.3rem+3vw,3.5rem)] font-bold">Find this book for me</h1>
        <p className="muted mt-2 text-lg">In the shop, customers often get their books in minutes. Online, tell us what you need and the hunt starts during shop hours (10 AM–9 PM).</p>
      </header>

      {touched && !valid && (
        <div role="alert" className="rounded border border-destructive p-3 text-destructive"><p className="font-semibold">Please fix:</p><ul className="list-disc pl-5">{Object.values(errors).map((m) => <li key={m}>{m}</li>)}</ul></div>
      )}

      <form className="ticket space-y-4 p-5 text-[#1A1F26]" onSubmit={(e) => { e.preventDefault(); if (valid) submit(); }} noValidate>
        <div role="tablist" aria-label="Request type" className="flex gap-2">
          {(['SINGLE', 'LIST'] as const).map((k) => (
            <button key={k} type="button" role="tab" aria-selected={f.kind === k} onClick={() => set({ kind: k })}
              className={`min-h-[2.75rem] flex-1 rounded border px-3 font-semibold ${f.kind === k ? 'bg-[#141B24] text-[#ECEAE3]' : ''}`}>{k === 'SINGLE' ? 'One book' : 'A whole list'}</button>
          ))}
        </div>

        {f.kind === 'SINGLE' ? (
          <div className="grid gap-4 sm:grid-cols-2">
            <label className="sm:col-span-2">Title *<input className={`${field} ${errors.title && touched ? invalid : ''}`} value={f.title} onChange={(e) => set({ title: e.target.value })} maxLength={200} /></label>
            <label>Author<input className={field} value={f.author} onChange={(e) => set({ author: e.target.value })} maxLength={200} /></label>
            <label>Publisher<input className={field} value={f.publisher} onChange={(e) => set({ publisher: e.target.value })} maxLength={200} /></label>
            <label>Edition (e.g. 6th, 2025)<input className={field} value={f.edition} onChange={(e) => set({ edition: e.target.value })} maxLength={100} /></label>
            <label>Language<select className={field} value={f.language} onChange={(e) => set({ language: e.target.value })}><option value="ANY">Any</option><option value="ENGLISH">English</option><option value="MARATHI">Marathi</option><option value="HINDI">Hindi</option></select></label>
            <label>Quantity<input type="number" min={1} max={20} className={`${field} ${errors.quantity && touched ? invalid : ''}`} value={f.quantity} onChange={(e) => set({ quantity: e.target.value })} /></label>
          </div>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2">
            <label className="sm:col-span-2">Your list, one title per line *<textarea rows={7} className={`${field} ${errors.listText && touched ? invalid : ''}`} value={f.listText} onChange={(e) => set({ listText: e.target.value })} maxLength={4000} /></label>
            <label>Exam or course (optional)<input className={field} value={f.examOrCourse} onChange={(e) => set({ examOrCourse: e.target.value })} placeholder="MPSC Rajyaseva, MBBS 2nd year…" maxLength={200} /></label>
            <label>Copies (for study circles)<input type="number" min={1} max={200} className={`${field} ${errors.copies && touched ? invalid : ''}`} value={f.copies} onChange={(e) => set({ copies: e.target.value })} /></label>
            <label className="sm:col-span-2">Photo of a handwritten list (optional)<input type="file" accept="image/*" className={field} onChange={(e) => onPhoto(e.target.files?.[0])} />{uploading && <span className="muted text-sm">Uploading…</span>}{f.listPhotoUrl && <span className="text-sm">Photo attached.</span>}</label>
          </div>
        )}

        <fieldset className="grid gap-4 sm:grid-cols-2">
          <legend className="font-label mb-1">Pickup or delivery</legend>
          <label>How will you get it?<select className={field} value={f.fulfilmentPreference} onChange={(e) => set({ fulfilmentPreference: e.target.value as 'PICKUP' | 'DELIVERY' })}><option value="PICKUP">Pick up at the ABC counter</option><option value="DELIVERY">Delivery</option></select></label>
          {f.fulfilmentPreference === 'DELIVERY' && <label>Pincode *<input inputMode="numeric" maxLength={6} className={`${field} ${errors.pincode && touched ? invalid : ''}`} value={f.pincode} onChange={(e) => set({ pincode: e.target.value })} /></label>}
          <label>Mobile number *<input type="tel" inputMode="tel" className={`${field} ${errors.phone && touched ? invalid : ''}`} value={f.phone} onChange={(e) => set({ phone: e.target.value })} placeholder="98xxxxxxxx" /></label>
          <label className="sm:col-span-2">Anything else we should know?<textarea rows={2} className={`${field} ${errors.note && touched ? invalid : ''}`} value={f.note} onChange={(e) => set({ note: e.target.value })} maxLength={500} /></label>
        </fieldset>

        <button type="submit" className="btn-saffron w-full sm:w-auto" disabled={!valid || create.isPending || uploading}>
          {create.isPending ? 'Sending…' : isAuthenticated ? 'Start the hunt' : 'Sign in to start the hunt'}
        </button>
        <p className="muted text-sm">A hunt costs nothing. We reply by email, and you can also call 098231 21395 in shop hours. {!isAuthenticated && 'Your form is saved while you sign in.'}</p>
      </form>

      {isAuthenticated && mine && mine.length > 0 && (
        <section aria-labelledby="recent"><h2 id="recent" className="font-display text-2xl font-bold">My recent hunts</h2>
          <ul className="mt-2 space-y-2">{mine.slice(0, 5).map((h) => <li key={h.id}><Link className="link-ink" to={`/find-a-book/${h.id}`}>{h.huntNumber}</Link> · {h.title ?? h.listPreview} · <span className="muted">{h.stageLabel}</span></li>)}</ul></section>
      )}
    </div>
  );
}
