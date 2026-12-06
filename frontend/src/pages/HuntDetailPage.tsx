import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { useCart } from '@/cart';
import { ConfirmDialog } from '@/components/ConfirmDialog';
import FeedbackForm from '@/components/FeedbackForm';
import { useCancelOrder, useOrder } from '@/hooks/orderHooks';
import { useHunt, useOrderProgress } from '@/hooks/ksagarHooks';
import { ksagar } from '@/services/ksagarService';
import { StageTimeline, inr, usePageTitle } from '@/components/site/bits';

export default function HuntDetailPage() {
  const { id } = useParams<{ id: string }>();
  const huntId = id ? Number(id) : null;
  const { data: hunt, isLoading, isError } = useHunt(huntId);
  usePageTitle(hunt ? `Hunt ${hunt.huntNumber} | K'sagar Book Centre` : "Hunt | K'sagar Book Centre");
  const { data: progress } = useOrderProgress(hunt?.orderId);
  const { data: order } = useOrder(hunt?.orderId ?? null);
  const cancel = useCancelOrder();
  const qc = useQueryClient();
  const { addItem } = useCart();
  const [confirm, setConfirm] = useState(false);

  if (isLoading) return <p className="page muted">Loading…</p>;
  if (isError || !hunt) return <div className="page"><p>We couldn’t find that hunt.</p><Link className="link-ink" to="/my-books/hunts">My hunts</Link></div>;

  const addFound = async () => {
    const items = hunt.foundItems.filter((i) => i.productSlug);
    for (const it of items) {
      const b = await ksagar.book(it.productSlug as string);
      addItem({ id: `PRODUCT:${b.productId}`, name: b.name, unitPrice: b.price, imageUrl: b.imageUrl, metadata: { itemType: 'PRODUCT', itemId: b.productId } });
    }
    toast.success(`${items.length} found book${items.length === 1 ? '' : 's'} added to your bag`);
  };
  const linked = hunt.foundItems.filter((i) => i.productSlug).length;

  return (
    <div className="page page--narrow space-y-6">
      <header>
        <p className="font-label num-label">Hunt {hunt.huntNumber}</p>
        <h1 className="font-display text-[clamp(1.9rem,1.2rem+2.4vw,3rem)] font-bold">{hunt.title ?? 'Your list'}</h1>
        <p className="muted">{hunt.stageLabel}</p>
      </header>
      {progress && <StageTimeline progress={progress} />}
      {hunt.cancelReason && <p role="status">Closed: {hunt.cancelReason}</p>}

      <section className="ticket p-5 text-[#1A1F26]" aria-label="Your request">
        <h2 className="font-display text-xl font-bold">Your request</h2>
        <dl className="mt-2 grid gap-1 sm:grid-cols-2">
          {hunt.kind === 'SINGLE' ? (<>
            {hunt.author && <><dt className="font-semibold">Author</dt><dd>{hunt.author}</dd></>}
            {hunt.edition && <><dt className="font-semibold">Edition</dt><dd>{hunt.edition}</dd></>}
            <dt className="font-semibold">Quantity</dt><dd>{hunt.quantity}</dd>
          </>) : (<>
            <dt className="font-semibold">Exam or course</dt><dd>{hunt.examOrCourse ?? '-'}</dd>
            <dt className="font-semibold">Copies</dt><dd>{hunt.copies}</dd>
          </>)}
          <dt className="font-semibold">Fulfilment</dt><dd>{hunt.fulfilmentPreference === 'PICKUP' ? 'Pick up at the ABC counter' : `Delivery to ${hunt.pincode}`}</dd>
        </dl>
        {hunt.kind === 'LIST' && hunt.listText && <pre className="mt-3 whitespace-pre-wrap font-[inherit]">{hunt.listText}</pre>}
      </section>

      {hunt.staffNote && <section className="ticket p-5 text-[#1A1F26]"><h2 className="font-display text-xl font-bold">A note from the counter</h2><p className="mt-1 whitespace-pre-line">{hunt.staffNote}</p></section>}

      {hunt.foundItems.length > 0 && (
        <section aria-labelledby="found">
          <h2 id="found" className="font-display text-2xl font-bold">Found for you</h2>
          <ul className="mt-2 space-y-2">{hunt.foundItems.map((i) => <li key={i.title} className="ticket p-3 text-[#1A1F26]"><strong>{i.title}</strong>{i.edition && <span className="muted"> · {i.edition}</span>}{i.price != null && <span> · {inr(i.price)}</span>}{!i.productSlug && <span className="muted block text-sm">Collect and pay at the counter, or call or WhatsApp to confirm.</span>}</li>)}</ul>
          {linked > 0 && <button type="button" className="btn-saffron mt-3" onClick={addFound}>Add found books to bag</button>}
        </section>
      )}

      <div className="flex flex-wrap items-center gap-4">
        {hunt.cancellable && hunt.orderId != null && <button type="button" className="btn-outline-chalk" style={{ color: 'inherit', borderColor: 'currentColor' }} onClick={() => setConfirm(true)}>Cancel this hunt (no charge, nothing to refund)</button>}
        <Link className="link-ink" to="/support">Need help with this hunt?</Link>
        <Link className="link-ink" to="/my-books">My books</Link>
        <Link className="link-ink" to="/account">My account</Link>
      </div>
      <ConfirmDialog open={confirm} onOpenChange={setConfirm} title="Cancel this hunt?" description="No charge applies. You can start a new hunt any time." confirmLabel="Cancel hunt" pendingLabel="Cancelling…" pending={cancel.isPending} destructive
        onConfirm={() => hunt.orderId != null && cancel.mutate({ id: hunt.orderId, reason: 'Cancelled by customer' }, { onSuccess: () => { setConfirm(false); qc.invalidateQueries({ queryKey: ['hunt'] }); qc.invalidateQueries({ queryKey: ['order-progress'] }); } })} />

      {hunt.stageCode === 'CLOSED' && order && !order.feedbackSubmitted && <FeedbackForm orderId={order.id} />}
      {hunt.stageCode === 'CLOSED' && <p className="muted">Bought a found book? Open it from the <Link className="link-ink" to="/shelves">shelves</Link> to rate it and earn coins.</p>}
    </div>
  );
}
