import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { toast } from 'sonner';
import { useCart } from '@/cart';
import { useAuth } from '@/context/AuthContext';
import { useOrder } from '@/hooks/orderHooks';
import { useEarnRules, useMySuggestions, usePublicSuggestions, useSetOwned, useShelves, useStudyList, useSuggest, useToggleStudy, useOrderProgress } from '@/hooks/ksagarHooks';
import { HankoStamp, Reveal, SectionHead, StageTimeline, VisitBand, WaysToEarn, WhatsAppShare, inr, usePageTitle, SHOP } from '@/components/site/bits';

/* /my-books/study-list */
export function StudyListPage() {
  usePageTitle("My study list | K'sagar Book Centre");
  const { data, isLoading } = useStudyList();
  const setOwned = useSetOwned();
  const toggle = useToggleStudy();
  const { addItem } = useCart();
  const groups = (data ?? []).reduce<Record<string, typeof data>>((m, s) => { const k = s.book.category ?? 'other'; (m[k] ||= []).push(s); return m; }, {});
  const unticked = (data ?? []).filter((s) => !s.owned && s.book.available && s.book.cartable);
  const addAll = () => { unticked.forEach((s) => addItem({ id: `PRODUCT:${s.book.productId}`, name: s.book.name, unitPrice: s.book.price, imageUrl: s.book.imageUrl, metadata: { itemType: 'PRODUCT', itemId: s.book.productId } })); toast.success(`${unticked.length} books added to your bag`); };
  const share = `My study list at K'sagar Book Centre:\n${(data ?? []).map((s) => `- ${s.book.name}`).join('\n')}\n${window.location.origin}/shelves`;
  return (
    <div className="page page--narrow space-y-6">
      <header><p className="font-label num-label">My books <span className="edition-stamp ml-2" style={{ color: '#B23A22' }}>New</span></p><h1 className="font-display text-[clamp(2rem,1.3rem+3vw,3.5rem)] font-bold">My study list</h1></header>
      {isLoading ? <p className="muted">Loading…</p> : (data ?? []).length === 0 ? (
        <div className="ticket p-5 text-[#1A1F26]"><p>Your list is empty. Tap the heart on any book to keep it here, tick it off once you own it.</p><Link className="btn-saffron mt-3" to="/shelves">Browse the shelves</Link></div>
      ) : (<>
        {Object.entries(groups).map(([shelf, rows]) => (
          <section key={shelf} aria-label={shelf}><h2 className="font-label num-label">{shelf}</h2>
            <ul className="mt-2 space-y-2">{(rows ?? []).map((s) => (
              <li key={s.productId} className="ticket flex flex-wrap items-center gap-3 p-3 text-[#1A1F26]">
                <label className="flex min-h-[2.75rem] items-center gap-2"><input type="checkbox" checked={s.owned} onChange={(e) => setOwned.mutate({ productId: s.productId, owned: e.target.checked })} /> <span className="sr-only">I own</span></label>
                <Link className={`link-ink flex-1 ${s.owned ? 'line-through' : ''}`} to={`/books/${s.book.slug}`}>{s.book.name}</Link>
                <span>{inr(s.book.price)}</span>
                <button type="button" className="underline" onClick={() => toggle.mutate({ productId: s.productId, on: false })}>Remove</button>
              </li>))}</ul></section>
        ))}
        <div className="flex flex-wrap items-center gap-4"><button type="button" className="btn-saffron" onClick={addAll} disabled={unticked.length === 0}>Add unticked to bag ({unticked.length})</button><WhatsAppShare text={share} label="Share my list on WhatsApp" /></div>
      </>)}
      <p><Link className="link-ink" to="/my-books">Back to My books</Link></p>
    </div>
  );
}

/* /my-books/orders/:id : order with the stage timeline (the prebuilt /orders/:id keeps cancel + feedback) */
export function MyOrderPage() {
  const { id } = useParams<{ id: string }>();
  const orderId = id ? Number(id) : null;
  const { data: order, isLoading } = useOrder(orderId);
  const { data: progress } = useOrderProgress(orderId);
  usePageTitle("Order progress | K'sagar Book Centre");
  if (isLoading) return <p className="page muted">Loading…</p>;
  if (!order) return <div className="page"><p>We couldn’t find that order.</p><Link className="link-ink" to="/orders">My orders</Link></div>;
  const delivery = order.fulfillmentType === 'DELIVERY';
  const done = progress?.completed;
  return (
    <div className="page page--narrow space-y-6">
      <header><p className="font-label num-label">Order {order.orderNumber}</p><h1 className="font-display text-[clamp(1.9rem,1.2rem+2.4vw,3rem)] font-bold">{done ? 'Collected. Enjoy the read.' : 'Where your books are'}</h1><p className="muted">{delivery ? 'Delivery' : 'Pick up at the ABC counter, 10 AM–9 PM any day'} · {inr(order.total)}</p></header>
      {progress && <StageTimeline progress={progress} delivery={delivery} />}
      <ul className="ticket space-y-1 p-4 text-[#1A1F26]">{order.items.map((i) => <li key={`${i.itemType}${i.itemId}`}>{i.quantity} × {i.name} <span className="muted">{inr(i.unitPrice)}</span></li>)}</ul>
      {order.cancellable && <p>You can still cancel{order.refundPreview != null ? ` (refund ${inr(order.refundPreview)})` : ''}. <Link className="link-ink" to={`/orders/${order.id}`}>Open the order page</Link></p>}
      {done && !order.feedbackSubmitted && <p className="ticket p-4 text-[#1A1F26]">How did we do? <Link className="link-ink" to={`/orders/${order.id}`}>Give feedback and earn coins</Link>.</p>}
      {done && <p>Liked a book? Find it on the <Link className="link-ink" to="/shelves">shelves</Link> and rate it; coins are for submitting, whatever the rating.</p>}
      <p className="flex flex-wrap gap-4"><Link className="link-ink" to="/support">Need help with this order?</Link><Link className="link-ink" to="/orders">All orders</Link><Link className="link-ink" to="/account">My account</Link></p>
    </div>
  );
}

/* /our-story */
const CHAPTERS = [
  ['At Appa Balwant Chowk', 'The shop stands on NC Kelkar Road in Narayan Peth, the heart of Pune’s old book streets, where students have walked in with a syllabus and walked out with a bag for generations.'],
  ['The hunt', 'Ask the people who shop here. Two of them wrote in the same month that after trying ten or twelve shops, the staff here arranged the books they needed in 5 to 10 minutes. We’ve made that the heart of this website.'],
  ['Shelves for every exam', 'MPSC and UPSC guides, banking and NET-SET prep, many in Marathi, alongside medical textbooks, novels and rare finds. Each shelf opens with a starter list.'],
  ['A seat while you choose', 'There is seating inside, so you can sit with a book before you decide. Prices and the printed MRP are shown side by side, so you always know what you pay.'],
  ['Visit us', 'Open every day, 10 AM to 9 PM. Walk in, call 098231 21395, or start a hunt from your phone.'],
];
export function OurStoryPage() {
  usePageTitle("Our story | K'sagar Book Centre, Appa Balwant Chowk, Pune");
  return (
    <>
      <section className="band-slate chalk-dust"><div className="site-container py-[clamp(2.5rem,6vw,5rem)]"><p className="font-label" style={{ color: '#C9A26B' }}>Our story</p><h1 className="font-display mt-2 max-w-4xl text-[clamp(2.4rem,1.4rem+4.5vw,4.75rem)] font-bold">A bookshop that finds <span className="chalk-underline">the book</span>.</h1></div></section>
      <section className="band-slate"><div className="site-container section"><ol className="page--text mx-auto max-w-[var(--page-text)] space-y-12 border-l-2 border-[#C9A26B] pl-6">
        {CHAPTERS.map(([t, d], i) => (<Reveal key={t} as="li"><span className="font-label num-label">Chapter {i + 1}</span><h2 className="font-display text-3xl font-bold">{t}</h2><p className="muted mt-2 text-lg">{d}</p></Reveal>))}
      </ol></div></section>
      <section className="band-paper"><div className="site-container section"><Link to="/find-a-book" className="btn-saffron">Find this book for me</Link></div></section>
    </>
  );
}

/* /visit */
export function VisitPage() {
  usePageTitle("Visit K'sagar Book Centre, Appa Balwant Chowk, Narayan Peth, Pune");
  return (
    <div className="page space-y-8">
      <header><p className="font-label num-label">Visit</p><h1 className="font-display text-[clamp(2rem,1.3rem+3vw,3.5rem)] font-bold">Visit the counter</h1></header>
      <VisitBand />
      <iframe title="Map to K'sagar Book Centre" loading="lazy" className="h-80 w-full rounded border" src="https://maps.google.com/maps?q=18.516281,73.852808&z=17&output=embed" />
      <p className="muted">Phone {SHOP.phoneDisplay}. WhatsApp is shown as “if available” until the shop confirms the number.</p>
    </div>
  );
}

/* /ideas */
export function IdeasPage() {
  usePageTitle("Suggest an idea | K'sagar Book Centre");
  const { isAuthenticated } = useAuth();
  const nav = useNavigate();
  const { data: rules } = useEarnRules();
  const { data: pub } = usePublicSuggestions();
  const { data: mine } = useMySuggestions();
  const suggest = useSuggest();
  const [text, setText] = useState('');
  const [category, setCategory] = useState('BOOKS');
  const [msg, setMsg] = useState<string | null>(null);
  const coins = rules?.find((r) => r.eventType === 'SUGGESTION')?.coins;
  const valid = text.trim().length >= 10 && text.length <= 1000;
  const submit = () => {
    if (!isAuthenticated) { nav('/login?redirect=%2Fideas'); return; }
    suggest.mutate({ text: text.trim(), category }, { onSuccess: (r) => { setText(''); setMsg(r.coinsAwarded ? `Thank you! +${r.coinsAwarded} coins for your idea.` : 'Thank you! Your idea is with the team.'); } });
  };
  return (
    <div className="page page--narrow space-y-8">
      <header><p className="font-label num-label">Ideas</p><h1 className="font-display text-[clamp(2rem,1.3rem+3vw,3.5rem)] font-bold">Suggest an idea</h1><p className="muted mt-2 text-lg">A title we should stock, a service we should offer, something on this website that could be better.{coins ? ` Submitting an idea earns ${coins} coins (limits apply).` : ''}</p></header>
      {msg && <p role="status" className="ticket p-4 text-[#1A1F26]"><HankoStamp className="mr-3 h-12 w-12 text-xs">Thanks</HankoStamp>{msg}</p>}
      {text.length > 0 && !valid && <div role="alert" className="rounded border border-destructive p-3 text-destructive">Please write 10 to 1,000 characters.</div>}
      <form className="ticket space-y-3 p-5 text-[#1A1F26]" onSubmit={(e) => { e.preventDefault(); if (valid) submit(); }}>
        <label className="block">Your idea<textarea rows={4} maxLength={1000} className={`mt-1 block w-full rounded border bg-white px-3 py-2 ${text.length > 0 && !valid ? 'border-destructive' : ''}`} value={text} onChange={(e) => setText(e.target.value)} /></label>
        <label className="block">About<select className="mt-1 block min-h-[2.75rem] w-full rounded border bg-white px-3" value={category} onChange={(e) => setCategory(e.target.value)}><option value="BOOKS">Books we should stock</option><option value="SERVICE">Our service</option><option value="WEBSITE">This website</option><option value="OTHER">Something else</option></select></label>
        <button type="submit" className="btn-saffron" disabled={!valid || suggest.isPending}>{isAuthenticated ? 'Send my idea' : 'Sign in to send'}</button>
      </form>
      <section aria-labelledby="acted"><h2 id="acted" className="font-display text-2xl font-bold">Ideas we acted on</h2>
        {(pub ?? []).length === 0 ? <p className="muted">Nothing here yet. Be the first.</p> : <ul className="mt-2 space-y-2">{(pub ?? []).map((s) => <li key={s.text} className="ticket p-3 text-[#1A1F26]"><span className="edition-stamp mr-2">{s.status === 'DONE' ? 'Done' : 'Planned'}</span>{s.text}{s.publicNote && <span className="muted block text-sm">{s.publicNote}</span>}</li>)}</ul>}</section>
      {isAuthenticated && (mine ?? []).length > 0 && <section aria-labelledby="mine"><h2 id="mine" className="font-display text-2xl font-bold">My ideas</h2><ul className="mt-2 list-disc pl-5">{(mine ?? []).map((s) => <li key={s.id}>{s.text} <span className="muted">({s.status.toLowerCase()})</span></li>)}</ul></section>}
      <p><Link className="link-ink" to="/my-books">My books</Link> · <Link className="link-ink" to="/support">Support</Link></p>
    </div>
  );
}

/* /near/:area : SEO landing pages */
const AREAS: Record<string, string> = { 'narayan-peth': 'Narayan Peth', 'sadashiv-peth': 'Sadashiv Peth', 'shaniwar-peth': 'Shaniwar Peth', 'kasba-peth': 'Kasba Peth', shivajinagar: 'Shivajinagar', 'tilak-road': 'Tilak Road' };
export function NearPage() {
  const { area = '' } = useParams<{ area: string }>();
  const name = AREAS[area] ?? area.replace(/-/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  usePageTitle(`MPSC & UPSC books near ${name} | K'sagar Book Centre, ABC Pune`);
  const { data: shelves } = useShelves();
  return (
    <>
      <section className="band-slate chalk-dust"><div className="site-container py-[clamp(2.5rem,6vw,5rem)]"><p className="font-label" style={{ color: '#C9A26B' }}>Near {name}</p><h1 className="font-display mt-2 max-w-4xl text-[clamp(2.2rem,1.3rem+4vw,4.25rem)] font-bold">Exam books near {name}</h1><p className="muted mt-4 max-w-2xl text-lg">K’sagar Book Centre is at Appa Balwant Chowk on NC Kelkar Road, Narayan Peth, a short ride from {name}. Tell us the book and we’ll find it.</p><Link to="/find-a-book" className="btn-saffron mt-6">Find this book for me</Link></div></section>
      <section className="band-slate"><div className="site-container section"><SectionHead n="01" title="Exam shelves" /><div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-4">{(shelves ?? []).map((s) => <Link key={s.slug} to={`/shelves/${s.slug}`} className="ema"><span className="font-display block text-2xl font-bold">{s.nameEn}</span><span className="muted text-sm">{s.bookCount} titles</span></Link>)}</div></div></section>
      <section className="band-paper"><div className="site-container section"><SectionHead n="02" title="Visit the counter" /><VisitBand /><div className="mt-8"><WaysToEarn /></div></div></section>
    </>
  );
}
