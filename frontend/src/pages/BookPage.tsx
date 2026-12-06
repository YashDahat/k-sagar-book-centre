import { Link, useParams } from 'react-router-dom';
import { useEarnRules, useBookBySlug } from '@/hooks/ksagarHooks';
import { useBranch } from '@/context/BranchContext';
import RecommendationWidget from '@/components/recommendations/RecommendationWidget';
import ProductReviews from '@/components/reviews/ProductReviews';
import { AddToBag, EditionStamp, PriceMrp, StudyListButton, WhatsAppShare, usePageTitle, SHOP } from '@/components/site/bits';

export default function BookPage() {
  const { slug } = useParams<{ slug: string }>();
  const { data: book, isLoading, isError } = useBookBySlug(slug);
  const { data: rules } = useEarnRules();
  const { selectedBranchId } = useBranch();
  usePageTitle(book ? `${book.name} | K'sagar Book Centre, Pune` : "Book | K'sagar Book Centre");
  if (isLoading) return <p className="page muted">Loading…</p>;
  if (isError || !book) return <div className="page"><p>We couldn’t find that book.</p><Link className="link-ink" to="/shelves">Back to shelves</Link></div>;
  const reviewCoins = rules?.find((r) => r.eventType === 'REVIEW')?.coins;
  const hunt = `/find-a-book?title=${encodeURIComponent(`Newer edition than ${book.name}${book.edition ? ` (${book.edition})` : ''}`)}`;
  return (
    <div className="page space-y-10">
      <nav aria-label="Breadcrumb" className="text-sm"><Link className="link-ink" to="/shelves">Shelves</Link> / {book.name}</nav>
      <div className="grid gap-8 lg:grid-cols-[minmax(0,2fr)_minmax(0,3fr)]">
        <div className="ticket roll-box flex aspect-[3/4] items-end bg-[#E9E1CF] p-6" role="img" aria-label={`Cover placeholder for ${book.name}`}>
          {book.imageUrl ? <img src={book.imageUrl} alt="" className="h-full w-full object-cover" /> : <span className="font-display text-3xl font-bold text-[#1A1F26]">{book.name}</span>}
        </div>
        <div className="space-y-4">
          <h1 className="font-display text-[clamp(1.9rem,1.2rem+2.4vw,3rem)] font-bold">{book.name}</h1>
          {book.author && <p className="text-lg">by {book.author}</p>}
          <EditionStamp book={book} />
          <div className="flex flex-wrap gap-2">{book.language && <span className="edition-stamp">{book.language}</span>}{book.examTags.map((t) => <span key={t} className="edition-stamp">{t.replace('_', ' ')}</span>)}{book.rare && <span className="edition-stamp" style={{ color: '#B23A22' }}>Rare find</span>}</div>
          <section aria-label="Price" className="rule-hinoki pt-3">
            <div className="text-2xl"><PriceMrp price={book.price} mrp={book.mrp} /></div>
            <p className="muted text-sm">Not sure? <a className="link-ink" href={SHOP.tel}>Call the counter</a> before you buy.</p>
          </section>
          <p>{book.available ? 'In stock' : 'Out of stock right now. Ask us and we’ll hunt it.'}</p>
          <div className="flex flex-wrap items-center gap-3">
            <AddToBag book={book} />
            <StudyListButton productId={book.productId} label />
            <Link className="link-ink" to={hunt}>Is there a newer edition? Ask us</Link>
          </div>
          <WhatsAppShare text={`${book.name} at K'sagar Book Centre: ${window.location.href}`} />
          {book.description && <p className="whitespace-pre-line">{book.description}</p>}
          {book.features && book.features.length > 0 && <ul className="list-disc pl-5">{book.features.map((f) => <li key={f}>{f}</li>)}</ul>}
        </div>
      </div>
      <section id="reviews" className="space-y-3">
        <h2 className="font-display text-2xl font-bold">Rate this book{reviewCoins ? ` (+${reviewCoins} coins)` : ''}</h2>
        <p className="muted">We reward every honest review with coins, good or bad. Reviews are never filtered or re-ordered by rating.</p>
        <ProductReviews productId={book.productId} />
      </section>
      <RecommendationWidget itemType="PRODUCT" itemId={book.productId} type="CROSS_SELL" branchId={selectedBranchId ?? undefined} />
    </div>
  );
}
