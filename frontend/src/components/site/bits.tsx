import { useEffect, useRef, useState, type ReactNode } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Heart, MessageCircle, Phone, MapPin, Share2 } from 'lucide-react';
import { toast } from 'sonner';
import { useCart } from '@/cart';
import { useAuth } from '@/context/AuthContext';
import { loyaltyService } from '@/services/loyaltyService';
import { useEarnRules, useStudyIds, useToggleStudy } from '@/hooks/ksagarHooks';
import type { BookCard, OrderProgress } from '@/services/ksagarService';

export const SHOP = {
  name: "K'sagar Book Centre",
  phoneDisplay: '098231 21395',
  tel: 'tel:+919823121395',
  wa: 'https://wa.me/919823121395',
  address: 'Appa Balwant Chowk, 639, Nuten Classic Building, NC Kelkar Road, Narayan Peth, Pune, Maharashtra 411030',
  maps: 'https://www.google.com/maps/place/?q=place_id:ChIJq6qqWnrAwjsRPvnr9zO8pGY',
  directions: 'https://www.google.com/maps/dir/?api=1&destination=K%27sagar+Book+Centre&destination_place_id=ChIJq6qqWnrAwjsRPvnr9zO8pGY',
  reviews: 'https://www.google.com/maps/place/?q=place_id:ChIJq6qqWnrAwjsRPvnr9zO8pGY',
  thumb: 'https://lh3.googleusercontent.com/grass-cs/AABkmLeg5pQFo3pu10Kqq55aL7b1U4MeOV9PLqPzXaj75NyrMaYzVtm5XL_qXfZo8Yjf53eQpCUax32aiTOQfV3_KyOGyvNF13YSbAxOZA4ABMZojEG41dvLhtoLuKLA12syYZvn9jer=w408-h543-k-no',
};

export const inr = (n: number | null | undefined) =>
  n == null ? '' : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n);

export function usePageTitle(title: string) {
  useEffect(() => { document.title = title; }, [title]);
}

/** Reduced-motion-aware reveal: content is visible by default; pre-animation state only exists once JS enables .js-motion. */
export function Reveal({ children, className = '', as: Tag = 'div' }: { children: ReactNode; className?: string; as?: 'div' | 'section' | 'li' }) {
  const ref = useRef<HTMLElement | null>(null);
  useEffect(() => {
    const reduce = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    const el = ref.current;
    if (reduce || !el || typeof IntersectionObserver === 'undefined') return;
    document.documentElement.classList.add('js-motion');
    const io = new IntersectionObserver((entries) => {
      entries.forEach((e) => { if (e.isIntersecting) { e.target.classList.add('in'); io.unobserve(e.target); } });
    }, { threshold: 0.12 });
    io.observe(el);
    return () => io.disconnect();
  }, []);
  const T = Tag as 'div';
  return <T ref={ref as React.RefObject<HTMLDivElement>} className={`reveal ${className}`}>{children}</T>;
}

export function HankoStamp({ children, className = '' }: { children: ReactNode; className?: string }) {
  return <span className={`stamp stamp-in ${className}`}>{children}</span>;
}

export function SectionHead({ n, title, intro }: { n: string; title: string; intro?: string }) {
  return (
    <header className="mb-8 max-w-3xl">
      <p className="font-label num-label rule-hinoki pt-2">{n} · {title.split(':')[0]}</p>
      <h2 className="font-display mt-2 text-[clamp(1.9rem,1.2rem+2.4vw,3rem)] font-bold">{title}</h2>
      {intro && <p className="muted mt-3 text-lg">{intro}</p>}
    </header>
  );
}

export function EditionStamp({ book }: { book: Pick<BookCard, 'edition' | 'editionYear' | 'latestEdition'> }) {
  if (!book.edition && !book.editionYear && !book.latestEdition) return null;
  return (
    <span className="inline-flex flex-wrap items-center gap-2">
      {(book.edition || book.editionYear) && (
        <span className="edition-stamp">{[book.edition, book.editionYear].filter(Boolean).join(' · ')}</span>
      )}
      {book.latestEdition && <span className="edition-stamp" style={{ color: '#B23A22' }}>Latest edition ✓</span>}
    </span>
  );
}

export function PriceMrp({ price, mrp }: { price: number; mrp?: number | null }) {
  return (
    <p className="text-base">
      <span className="font-semibold">Our price {inr(price)}</span>
      {mrp != null && <span className="muted"> · Printed MRP {inr(mrp)}</span>}
    </p>
  );
}

export function AddToBag({ book, className = '' }: { book: BookCard; className?: string }) {
  const { addItem } = useCart();
  const disabled = !book.available || !book.cartable;
  return (
    <button
      type="button"
      disabled={disabled}
      className={`btn-saffron ${disabled ? 'opacity-50' : ''} ${className}`}
      onClick={() => {
        addItem({
          id: `PRODUCT:${book.productId}`, name: book.name, unitPrice: book.price, imageUrl: book.imageUrl,
          metadata: { itemType: 'PRODUCT', itemId: book.productId },
        });
        toast.success('Added to your bag');
        loyaltyService.recordActivity({ type: 'ADD_TO_CART', itemType: 'PRODUCT', itemId: book.productId });
      }}
    >
      {disabled ? 'Out of stock' : 'Add to bag'}
    </button>
  );
}

export function StudyListButton({ productId, label = false }: { productId: number; label?: boolean }) {
  const { isAuthenticated } = useAuth();
  const nav = useNavigate();
  const { data: ids } = useStudyIds();
  const toggle = useToggleStudy();
  const on = !!ids?.includes(productId);
  return (
    <button
      type="button"
      aria-pressed={on}
      aria-label={on ? 'Remove from study list' : 'Save to study list'}
      className="inline-flex min-h-[2.75rem] min-w-[2.75rem] items-center justify-center gap-2 rounded border border-current px-3"
      onClick={() => (isAuthenticated ? toggle.mutate({ productId, on: !on }) : nav(`/login?redirect=${encodeURIComponent(window.location.pathname)}`))}
    >
      <Heart size={18} aria-hidden="true" fill={on ? 'currentColor' : 'none'} />
      {label && <span>{on ? 'In your study list' : 'Save to study list'}</span>}
    </button>
  );
}

export function BookCardView({ book }: { book: BookCard }) {
  return (
    <article className="ticket flex h-full flex-col p-4">
      <Link to={`/books/${book.slug}`} className="flex-1 no-underline" style={{ color: 'inherit' }}>
        <div className="roll-box mb-3 flex aspect-[3/4] items-end bg-[#E9E1CF] p-3" aria-hidden="true">
          {book.imageUrl
            ? <img src={book.imageUrl} alt="" loading="lazy" className="h-full w-full object-cover" />
            : <span className="font-display text-xl font-bold leading-tight">{book.name}</span>}
        </div>
        <h3 className="font-display text-lg font-bold leading-snug">{book.name}</h3>
        {book.author && <p className="muted text-sm">{book.author}</p>}
        <div className="mt-2"><EditionStamp book={book} /></div>
        {book.rare && <p className="font-label mt-2" style={{ color: '#B23A22' }}>Rare find</p>}
      </Link>
      <div className="mt-3"><PriceMrp price={book.price} mrp={book.mrp} /></div>
      <div className="mt-3 flex items-center gap-2">
        <AddToBag book={book} className="flex-1" />
        <StudyListButton productId={book.productId} />
      </div>
    </article>
  );
}

export function BookGrid({ books }: { books: BookCard[] }) {
  return (
    <div className="grid grid-cols-2 gap-4 md:grid-cols-3 xl:grid-cols-4 2xl:grid-cols-5">
      {books.map((b) => <BookCardView key={b.productId} book={b} />)}
    </div>
  );
}

export function WaysToEarn({ guest = false }: { guest?: boolean }) {
  const { data, isLoading } = useEarnRules();
  return (
    <div>
      {guest && <p className="mb-4 text-lg">Join free to earn coins on orders, reviews, feedback and ideas. Browse without an account.</p>}
      {isLoading && <p className="muted">Loading ways to earn…</p>}
      <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        {(data ?? []).map((r) => (
          <li key={r.eventType} className="ticket flex items-center gap-3 p-4">
            <span className="stamp">+{r.coins}</span>
            <span><span className="block font-semibold">{r.label}</span>{r.limitNote && <span className="muted block text-sm">{r.limitNote}</span>}</span>
          </li>
        ))}
      </ul>
      <p className="muted mt-3 text-sm">Coins are for submitting, whatever the rating. Details in the <Link className="link-ink" to="/loyalty-terms">loyalty terms</Link>.</p>
    </div>
  );
}

export function VisitBand() {
  const [imgOk, setImgOk] = useState(true);
  return (
    <div className="grid items-start gap-8 lg:grid-cols-[1.2fr_1fr]">
      <div>
        <address className="text-lg not-italic">{SHOP.address}</address>
        <table className="mt-4 text-base"><tbody>
          {['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'].map((day) => (
            <tr key={day}><th scope="row" className="pr-6 text-left font-medium">{day}</th><td>10 AM – 9 PM</td></tr>
          ))}
        </tbody></table>
        <p className="mt-4">Seating inside: sit and browse before you buy.</p>
        <div className="mt-5 flex flex-wrap gap-3">
          <a className="btn-saffron" href={SHOP.directions} target="_blank" rel="noopener noreferrer"><MapPin size={18} aria-hidden="true" /> Directions</a>
          <a className="btn-saffron" href={SHOP.tel}><Phone size={18} aria-hidden="true" /> Call {SHOP.phoneDisplay}</a>
          <a className="btn-saffron" href={SHOP.wa} target="_blank" rel="noopener noreferrer"><MessageCircle size={18} aria-hidden="true" /> WhatsApp (if available)</a>
        </div>
        <p className="muted mt-4">Questions about an order? Open a case at <Link className="link-ink" to="/support">Support</Link>. We reply on the case thread and you get an email.</p>
      </div>
      {imgOk && (
        <img src={SHOP.thumb} alt="The K'sagar Book Centre shopfront as listed on Google Maps" loading="lazy" referrerPolicy="no-referrer" onError={() => setImgOk(false)}
          className="ticket aspect-[3/4] w-full max-w-sm justify-self-center object-cover p-2" />
      )}
    </div>
  );
}

export function WhatsAppShare({ text, label = 'Share on WhatsApp' }: { text: string; label?: string }) {
  return (
    <a className="inline-flex min-h-[2.75rem] items-center gap-2 underline" href={`https://wa.me/?text=${encodeURIComponent(text)}`} target="_blank" rel="noopener noreferrer">
      <Share2 size={16} aria-hidden="true" /> {label}
    </a>
  );
}

const LABELS: Record<string, Record<string, string>> = {
  'book-order': { PLACED: 'Order received', CONFIRMED: "Confirmed: we're pulling your books", PACKED: 'Packed and checked', HANDED_OVER: 'Ready at the ABC counter', COMPLETED: 'Collected / delivered', CANCELLED: 'Cancelled' },
  'book-hunt': { RECEIVED: 'Request received', HUNTING: "We're looking for it", FOUND: 'Found and kept aside for you', CLOSED: 'Done', CANCELLED: 'Cancelled' },
};

function eta(min?: number | null) {
  if (!min) return null;
  if (min >= 1440) return 'usually within ~1 day';
  if (min >= 120) return `usually within ~${Math.round(min / 60)} h`;
  return `usually within ~${min} min`;
}

/** Roll-number-box progress timeline for either workflow. */
export function StageTimeline({ progress, delivery = false }: { progress: OrderProgress; delivery?: boolean }) {
  const stages = progress.stages.filter((s) => !s.cancelled).sort((a, b) => a.ordinal - b.ordinal);
  const label = (s: { code: string; label: string }) =>
    s.code === 'HANDED_OVER' && delivery ? 'On its way' : LABELS[progress.workflowCode]?.[s.code] ?? s.label;
  return (
    <section aria-label="Progress">
      <ol className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
        {stages.map((s, i) => (
          <li key={s.code} aria-current={s.current ? 'step' : undefined}
            className={`roll-box relative p-3 ${s.reached ? 'bg-[#F4EFE3] text-[#1A1F26]' : ''} ${s.current ? 'ring-2 ring-[#F08C2E]' : ''}`}>
            <span className="font-label">Step {i + 1}</span>
            <span className="block font-semibold">{label(s)}</span>
            {!s.reached && !progress.cancelled && eta(s.targetMinutes) && <span className="block text-sm opacity-80">{eta(s.targetMinutes)}</span>}
            {s.reached && !s.current && <span className="stamp stamp-in absolute -right-2 -top-3 h-10 w-10 text-xs">Done</span>}
            {s.current && s.terminal && <span className="stamp stamp-in absolute -right-2 -top-3 h-10 w-10 text-xs">Done</span>}
          </li>
        ))}
      </ol>
      {progress.cancelled && <p role="status" className="mt-3 font-semibold">This request was cancelled.</p>}
    </section>
  );
}
