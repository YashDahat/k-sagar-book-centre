import { Link, useParams, useSearchParams } from 'react-router-dom';
import { useCart } from '@/cart';
import { toast } from 'sonner';
import { useBooks, useFacets, useShelf, useShelves } from '@/hooks/ksagarHooks';
import { BookGrid, inr, usePageTitle } from '@/components/site/bits';
import type { BookQuery } from '@/services/ksagarService';

function Filters({ params, setParam }: { params: URLSearchParams; setParam: (k: string, v: string | null) => void }) {
  const { data: f } = useFacets();
  const sel = (key: string, label: string, opts: { value: string; count: number }[] | undefined) => (
    <label className="block text-sm font-medium">{label}
      <select className="mt-1 block min-h-[2.75rem] w-full rounded border bg-background px-2" value={params.get(key) ?? ''} onChange={(e) => setParam(key, e.target.value || null)}>
        <option value="">Any</option>
        {(opts ?? []).map((o) => <option key={o.value} value={o.value}>{o.value} ({o.count})</option>)}
      </select>
    </label>
  );
  return (
    <form className="grid gap-3 sm:grid-cols-2 lg:grid-cols-6" onSubmit={(e) => e.preventDefault()} aria-label="Filter books">
      <label className="block text-sm font-medium lg:col-span-2">Search
        <input className="mt-1 block min-h-[2.75rem] w-full rounded border bg-background px-2" value={params.get('q') ?? ''} onChange={(e) => setParam('q', e.target.value || null)} placeholder="Title, author or exam" />
      </label>
      {sel('language', 'Language', f?.languages)}
      {sel('exam', 'Exam', f?.exams)}
      {sel('author', 'Author', f?.authors)}
      {sel('publisher', 'Publisher', f?.publishers)}
      <label className="flex min-h-[2.75rem] items-center gap-2 text-sm"><input type="checkbox" checked={params.get('latestOnly') === 'true'} onChange={(e) => setParam('latestOnly', e.target.checked ? 'true' : null)} /> Latest edition only</label>
      <label className="flex min-h-[2.75rem] items-center gap-2 text-sm"><input type="checkbox" checked={params.get('inStock') === 'true'} onChange={(e) => setParam('inStock', e.target.checked ? 'true' : null)} /> In stock</label>
    </form>
  );
}

function useParamState() {
  const [params, setParams] = useSearchParams();
  const setParam = (k: string, v: string | null) => {
    const next = new URLSearchParams(params);
    if (v == null) next.delete(k); else next.set(k, v);
    setParams(next, { replace: true });
  };
  const query: BookQuery = {
    q: params.get('q') ?? undefined, language: params.get('language') ?? undefined, exam: params.get('exam') ?? undefined,
    author: params.get('author') ?? undefined, publisher: params.get('publisher') ?? undefined,
    latestOnly: params.get('latestOnly') === 'true' || undefined, inStock: params.get('inStock') === 'true' || undefined, size: 60,
  };
  return { params, setParam, query };
}

function HuntLink({ q }: { q?: string }) {
  return (
    <div className="ticket my-6 p-5">
      <p className="font-display text-xl font-bold">Not here? We’ll hunt it for you.</p>
      <p className="muted">Tell us the title or paste your whole list. A hunt costs nothing.</p>
      <Link className="btn-saffron mt-3" to={`/find-a-book${q ? `?title=${encodeURIComponent(q)}` : ''}`}>Find this book for me</Link>
    </div>
  );
}

/** /shelves: all shelves + a searchable, filterable book grid. */
export function ShelvesPage() {
  usePageTitle("Exam shelves | K'sagar Book Centre, Pune");
  const { data: shelves } = useShelves();
  const { params, setParam, query } = useParamState();
  const searching = Object.values(query).some((v) => v && v !== 60);
  const { data: books, isLoading } = useBooks(query);
  return (
    <div className="page space-y-8">
      <header><p className="font-label num-label">Shelves</p><h1 className="font-display text-[clamp(2rem,1.3rem+3vw,3.5rem)] font-bold">Start from your exam</h1></header>
      <Filters params={params} setParam={setParam} />
      {!searching && (
        <ul className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-4">
          {(shelves ?? []).map((s) => (
            <li key={s.slug}><Link to={`/shelves/${s.slug}`} className="ema"><span className="font-label">{s.bookCount} titles</span><span className="font-display block text-2xl font-bold">{s.nameEn} {s.nameMr && `· ${s.nameMr}`}</span>{s.intro && <span className="muted block text-sm">{s.intro}</span>}</Link></li>
          ))}
        </ul>
      )}
      <section aria-live="polite">
        <h2 className="font-display mb-4 text-2xl font-bold">{searching ? 'Matching books' : 'All books'}</h2>
        {isLoading ? <p className="muted">Loading books…</p> : (books?.content.length ?? 0) === 0 ? <HuntLink q={query.q} /> : <BookGrid books={books?.content ?? []} />}
      </section>
    </div>
  );
}

/** /shelves/:slug: one shelf with its starter list. */
export default function ShelfPage() {
  const { slug } = useParams<{ slug: string }>();
  const { data: shelf, isLoading, isError } = useShelf(slug);
  usePageTitle(shelf ? `${shelf.nameEn} books near Appa Balwant Chowk | K'sagar Book Centre, Pune` : "Shelf | K'sagar Book Centre");
  const { params, setParam, query } = useParamState();
  const { data: books } = useBooks({ ...query, shelf: slug });
  const { addItem } = useCart();
  if (isLoading) return <p className="page muted">Loading…</p>;
  if (isError || !shelf) return <div className="page"><p>We couldn’t find that shelf.</p><Link className="link-ink" to="/shelves">All shelves</Link></div>;
  const list = shelf.starterList.filter((b) => b.available && b.cartable);
  const total = list.reduce((s, b) => s + b.price, 0);
  const addAll = () => {
    list.forEach((b) => addItem({ id: `PRODUCT:${b.productId}`, name: b.name, unitPrice: b.price, imageUrl: b.imageUrl, metadata: { itemType: 'PRODUCT', itemId: b.productId } }));
    toast.success(`${list.length} books added to your bag`);
  };
  const missing = shelf.starterList.length - list.length;
  return (
    <div className="page space-y-8">
      <header>
        <p className="font-label num-label">Shelf</p>
        <h1 className="font-display text-[clamp(2rem,1.3rem+3vw,3.5rem)] font-bold">{shelf.nameEn} {shelf.nameMr && <span>· {shelf.nameMr}</span>}</h1>
        {shelf.intro && <p className="muted mt-2 max-w-3xl text-lg">{shelf.intro}</p>}
      </header>
      {shelf.starterList.length > 0 && (
        <section className="ticket p-5 text-[#1A1F26]" aria-labelledby="starter">
          <h2 id="starter" className="font-display text-2xl font-bold">Starter list</h2>
          <ol className="mt-2 list-decimal pl-5">{shelf.starterList.map((b) => <li key={b.productId}><Link className="link-ink" to={`/books/${b.slug}`}>{b.name}</Link> <span className="muted">{inr(b.price)}{b.available ? '' : ' (out of stock)'}</span></li>)}</ol>
          <div className="mt-4 flex flex-wrap gap-3">
            <button type="button" className="btn-saffron" onClick={addAll} disabled={list.length === 0}>Add the whole list ({inr(total)})</button>
            {missing > 0 && <Link className="btn-saffron" to={`/find-a-book?tab=list&list=${encodeURIComponent(shelf.starterList.filter((b) => !b.available).map((b) => b.name).join('\n'))}`}>Hunt the rest</Link>}
          </div>
        </section>
      )}
      <Filters params={params} setParam={setParam} />
      {(books?.content.length ?? 0) === 0 ? <HuntLink q={query.q} /> : <BookGrid books={books?.content ?? []} />}
    </div>
  );
}
