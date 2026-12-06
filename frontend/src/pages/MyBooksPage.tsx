import { Link } from 'react-router-dom';
import { useLoyaltyMe } from '@/hooks/loyaltyHooks';
import { useMyOrders } from '@/hooks/orderHooks';
import { useGetStarted, useMyHunts, useStudyList } from '@/hooks/ksagarHooks';
import { HankoStamp, WaysToEarn, usePageTitle } from '@/components/site/bits';

const STEPS: Record<string, { label: string; to: string }> = {
  profile_address: { label: 'Add your delivery address', to: '/account' },
  first_hunt: { label: 'Start your first book hunt', to: '/find-a-book' },
  first_order: { label: 'Place your first book order (pickup or delivery)', to: '/shelves' },
  study_list: { label: 'Save a book to your study list', to: '/shelves' },
  feedback: { label: 'Give feedback on an order', to: '/orders' },
  review: { label: 'Review a book', to: '/shelves' },
  suggestion: { label: 'Suggest an idea', to: '/ideas' },
};

export default function MyBooksPage() {
  usePageTitle("My books | K'sagar Book Centre");
  const { data: me } = useLoyaltyMe();
  const { data: gs } = useGetStarted();
  const { data: orders } = useMyOrders();
  const { data: hunts } = useMyHunts();
  const { data: study } = useStudyList();
  return (
    <div className="page page--narrow space-y-10">
      <header>
        <p className="font-label num-label">My books</p>
        <h1 className="font-display text-[clamp(2rem,1.3rem+3vw,3.5rem)] font-bold">Welcome back</h1>
        <p className="mt-1">{me ? <>You have <strong>{me.coinBalance} coins</strong>. </> : null}<Link className="link-ink" to="/account">My account</Link> · <Link className="link-ink" to="/loyalty-terms">Loyalty terms</Link> · <Link className="link-ink" to="/support">Support</Link></p>
      </header>

      <section aria-labelledby="gs" className="ticket p-5 text-[#1A1F26]">
        <h2 id="gs" className="font-display text-2xl font-bold">Get started {gs && <span className="muted text-base font-normal">{gs.doneCount} of {gs.total} done</span>}</h2>
        <ul className="mt-3 space-y-2">
          {(gs?.items ?? []).map((i) => {
            const s = STEPS[i.key] ?? { label: i.key, to: '/' };
            return (<li key={i.key} className="flex items-center gap-3">{i.done ? <HankoStamp className="h-10 w-10 text-xs">Done</HankoStamp> : <span className="roll-box inline-block h-10 w-10" aria-hidden="true" />}{i.done ? <span className="line-through">{s.label}</span> : <Link className="link-ink" to={s.to}>{s.label}</Link>}</li>);
          })}
        </ul>
      </section>

      <section aria-labelledby="act"><h2 id="act" className="font-display text-2xl font-bold">Active hunts and orders</h2>
        <ul className="mt-2 space-y-2">
          {(hunts ?? []).filter((h) => !h.terminal).map((h) => <li key={`h${h.id}`}><Link className="link-ink" to={`/find-a-book/${h.id}`}>Hunt {h.huntNumber}</Link> · {h.title ?? h.listPreview} · <span className="muted">{h.stageLabel}</span></li>)}
          {(orders ?? []).filter((o) => o.workflowCode === 'book-order').slice(0, 5).map((o) => <li key={`o${o.id}`}><Link className="link-ink" to={`/my-books/orders/${o.id}`}>Order {o.orderNumber}</Link> · <span className="muted">{o.currentStageCode}</span></li>)}
        </ul>
        {(hunts ?? []).filter((h) => !h.terminal).length === 0 && (orders ?? []).length === 0 && <p className="muted">Nothing in progress. <Link className="link-ink" to="/find-a-book">Start a hunt</Link> or <Link className="link-ink" to="/shelves">browse the shelves</Link>.</p>}
        <p className="mt-2"><Link className="link-ink" to="/my-books/hunts">All my hunts</Link> · <Link className="link-ink" to="/orders">All my orders</Link></p>
      </section>

      <section aria-labelledby="sl"><h2 id="sl" className="font-display text-2xl font-bold">Study list</h2>
        {(study ?? []).length === 0 ? <p className="muted">Empty so far. Tap the heart on any book to save it. <Link className="link-ink" to="/shelves">Browse shelves</Link></p>
          : <ul className="list-disc pl-5">{(study ?? []).slice(0, 5).map((s) => <li key={s.productId}>{s.book.name}</li>)}</ul>}
        <Link className="link-ink" to="/my-books/study-list">Open my study list</Link>
      </section>

      <section aria-labelledby="wte"><h2 id="wte" className="font-display mb-3 text-2xl font-bold">Ways to earn</h2><WaysToEarn /></section>
      <p><Link className="btn-saffron" to="/ideas">Suggest an idea</Link></p>
    </div>
  );
}

export function MyHuntsPage() {
  usePageTitle("My hunts | K'sagar Book Centre");
  const { data: hunts, isLoading } = useMyHunts();
  return (
    <div className="page page--narrow space-y-4">
      <h1 className="font-display text-[clamp(2rem,1.3rem+3vw,3.5rem)] font-bold">My hunts</h1>
      {isLoading ? <p className="muted">Loading…</p> : (hunts ?? []).length === 0 ? <p>No hunts yet. <Link className="link-ink" to="/find-a-book">Tell us the book you can’t find.</Link></p>
        : <ul className="space-y-2">{(hunts ?? []).map((h) => <li key={h.id} className="ticket p-3 text-[#1A1F26]"><Link className="link-ink" to={`/find-a-book/${h.id}`}>{h.huntNumber}</Link> · {h.title ?? h.listPreview} · <span className="muted">{h.stageLabel}</span></li>)}</ul>}
      <p><Link className="link-ink" to="/my-books">Back to My books</Link> · <Link className="link-ink" to="/support">Need help?</Link></p>
    </div>
  );
}
