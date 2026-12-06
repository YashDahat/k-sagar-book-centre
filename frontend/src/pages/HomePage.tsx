import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Search } from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { useLoyaltyMe } from '@/hooks/loyaltyHooks';
import { useBooks, useMyHunts, useShelves } from '@/hooks/ksagarHooks';
import { BookGrid, HankoStamp, Reveal, SectionHead, SHOP, VisitBand, WaysToEarn, usePageTitle } from '@/components/site/bits';

const QUOTES = [
  { who: 'Sadhana D.', when: 'Oct 2026', text: 'I had been searching for these books at 10–12 different shops, but couldn’t find them anywhere. The staff here managed to arrange all the books I needed within just 10 minutes.' },
  { who: 'Agneya K.', when: 'Oct 2026', text: 'Very good store, I even got medical books here. Staff was cooperative and helpful, they arrange my books in 5 min.' },
  { who: 'Pratap B.', when: 'Oct 2026', text: 'Amazing books and novels. I got rare books here and the staff have good knowledge about books.' },
];

const JSON_LD = {
  '@context': 'https://schema.org', '@type': 'BookStore', name: "K'sagar Book Centre",
  address: { '@type': 'PostalAddress', streetAddress: 'Appa Balwant Chowk, 639, Nuten Classic Building, NC Kelkar Road, Narayan Peth', addressLocality: 'Pune', addressRegion: 'Maharashtra', postalCode: '411030', addressCountry: 'IN' },
  telephone: '+919823121395', geo: { '@type': 'GeoCoordinates', latitude: 18.516281, longitude: 73.852808 },
  openingHours: 'Mo-Su 10:00-21:00', url: SHOP.maps,
};

function WelcomeBack() {
  const { data: me } = useLoyaltyMe();
  const { data: hunts } = useMyHunts();
  const found = hunts?.find((h) => h.stageCode === 'FOUND');
  const open = hunts?.find((h) => !h.terminal);
  const next = found
    ? { to: `/find-a-book/${found.id}`, text: `Your hunt ${found.huntNumber} is found and kept aside` }
    : open ? { to: `/find-a-book/${open.id}`, text: `Your hunt ${open.huntNumber} is at: ${open.stageLabel ?? 'in progress'}` }
    : { to: '/my-books/study-list', text: 'Start your study list' };
  return (
    <div className="mt-6 border-l-2 border-[#C9A26B] pl-4" data-testid="welcome-back">
      <p className="font-display text-xl font-bold">Welcome back{me ? ` · ${me.coinBalance} coins` : ''}</p>
      <p className="mt-1"><Link className="underline" to={next.to}>{next.text}</Link> · <Link className="underline" to="/my-books">My books</Link> · <Link className="underline" to="/account">My account</Link></p>
    </div>
  );
}

export default function HomePage() {
  usePageTitle("K'sagar Book Centre, Appa Balwant Chowk Pune | MPSC, UPSC, medical & rare books");
  const { isAuthenticated } = useAuth();
  const nav = useNavigate();
  const [q, setQ] = useState('');
  const { data: shelves } = useShelves();
  const { data: fresh } = useBooks({ sort: 'newest', size: 8 });
  const submit = (e: FormEvent) => { e.preventDefault(); nav(`/shelves${q.trim() ? `?q=${encodeURIComponent(q.trim())}` : ''}`); };

  return (
    <>
      <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(JSON_LD) }} />

      {/* 00 Hero: hall ticket */}
      <section className="band-slate chalk-dust">
        <div className="site-container grid items-center gap-10 py-[clamp(2.5rem,6vw,5rem)] lg:grid-cols-12">
          <div className="lg:col-span-7">
            <p className="font-label" style={{ color: '#C9A26B' }}>Hall ticket · ABC · Pune 411030</p>
            <p className="muted mt-1">Appa Balwant Chowk · Narayan Peth · के’सागर बुक सेंटर</p>
            <h1 className="font-display mt-4 text-[clamp(2.6rem,1.4rem+5vw,5.25rem)] font-bold">
              Tell us the book. <span className="chalk-underline">We’ll find it.</span>
            </h1>
            <p className="muted mt-6 max-w-2xl text-lg">Exam guides, medical texts, Marathi classics and rare editions, sourced fast by people who know the shelves.</p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/find-a-book" className="btn-saffron">Find this book for me</Link>
              <Link to="/shelves" className="btn-outline-chalk">Browse exam shelves</Link>
            </div>
            <p className="muted mt-4"><a className="underline" href="#visit">Open daily 10 AM–9 PM</a></p>
            {isAuthenticated && <WelcomeBack />}
          </div>
          <div className="lg:col-span-5">
            <form onSubmit={submit} role="search" className="ticket ticket--tilt relative p-5">
              <p className="font-label">Hall ticket · Roll no. ______</p>
              <label htmlFor="hero-search" className="mt-3 block text-lg font-semibold">Which book are you looking for?</label>
              <div className="roll-boxes mt-2">
                <input id="hero-search" value={q} onChange={(e) => setQ(e.target.value)} placeholder="Title, author or exam" className="roll-box min-w-0 flex-1 bg-white px-3 text-base text-[#1A1F26]" />
                <button type="submit" aria-label="Search shelves" className="btn-saffron"><Search size={18} aria-hidden="true" /></button>
              </div>
              <div className="mt-4 flex items-end justify-between">
                <p className="muted max-w-[14rem] text-sm">Not on the shelf? We’ll hunt it for you.</p>
                <span className="stamp stamp-press" aria-hidden="true">ABC</span>
              </div>
            </form>
          </div>
        </div>
      </section>

      {/* 01 Exam shelves */}
      <section className="band-slate">
        <div className="site-container section">
          <Reveal>
            <SectionHead n="01" title="Exam shelves" intro="Start from your exam. Every shelf opens with a starter list you can bag in one tap." />
            <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-4">
              {(shelves ?? []).map((s) => (
                <Link key={s.slug} to={`/shelves/${s.slug}`} className={`ema ${s.slug === 'mpsc' ? 'sm:col-span-2 xl:col-span-1 2xl:col-span-2' : ''}`}>
                  <span className="font-label">{s.bookCount} titles</span>
                  <span className="font-display block text-2xl font-bold">{s.nameEn} {s.nameMr && <span className="text-xl">· {s.nameMr}</span>}</span>
                  {s.intro && <span className="muted mt-1 block text-sm">{s.intro}</span>}
                </Link>
              ))}
            </div>
          </Reveal>
        </div>
      </section>

      {/* 02 The hunt */}
      <section className="band-surface">
        <div className="site-container section">
          <Reveal>
            <SectionHead n="02" title="The hunt" intro="The shop’s signature service, now online." />
            <ol className="grid gap-8 lg:grid-cols-3 lg:pl-[8%]">
              {[['Name it', 'Title, author, edition, or paste your whole list.'], ['We look', 'Our staff search the shelves and our suppliers.'], ['Pick it up or get it delivered', 'We’ll message you the price and edition first.']].map(([t, d], i) => (
                <li key={t} className="ledger-line"><span className="font-label num-label">Step {i + 1}</span><h3 className="font-display text-2xl font-bold">{t}</h3><p className="muted">{d}</p></li>
              ))}
            </ol>
            <blockquote className="mt-10 max-w-3xl border-l-4 border-[#F08C2E] pl-4 text-lg">
              “{QUOTES[0].text}”<footer className="muted mt-1 text-base">{QUOTES[0].who}, Google review, {QUOTES[0].when}</footer>
            </blockquote>
            <Link to="/find-a-book" className="btn-saffron mt-6">Start a hunt</Link>
          </Reveal>
        </div>
      </section>

      {/* 03 Why readers come back */}
      <section className="band-paper">
        <div className="site-container section">
          <Reveal>
            <SectionHead n="03" title="Why readers come back" />
            <p className="font-display text-2xl font-bold">4.0★ from 1,771 Google reviews <span className="muted text-base font-normal">(as of Dec 2026)</span> <a className="text-base font-normal underline" href={SHOP.reviews} target="_blank" rel="noopener noreferrer">Read them on Google</a></p>
            <div className="mt-6 grid gap-4 lg:grid-cols-3">
              {QUOTES.map((q) => (
                <figure key={q.who} className="ticket p-5"><blockquote>“{q.text}”</blockquote><figcaption className="muted mt-3 text-sm">{q.who}, Google review, {q.when}</figcaption></figure>
              ))}
            </div>
            <ul className="mt-6 grid gap-2 lg:grid-cols-2">
              <li>Seating inside, so sit and check the contents before you buy.</li>
              <li>Our price and the printed MRP, side by side, on every book.</li>
            </ul>
          </Reveal>
        </div>
      </section>

      {/* 04 New on the shelves */}
      <section className="band-slate">
        <div className="site-container section">
          <Reveal>
            <SectionHead n="04" title="New on the shelves" />
            <div className="text-[#1A1F26]"><BookGrid books={fresh?.content ?? []} /></div>
            <p className="muted mt-3 text-sm">Prices shown are demo values until the shop confirms its catalogue.</p>
          </Reveal>
        </div>
      </section>

      {/* 05 Ways to earn */}
      <section className="band-paper">
        <div className="site-container section">
          <Reveal>
            <SectionHead n="05" title="Ways to earn" />
            <WaysToEarn guest={!isAuthenticated} />
            {isAuthenticated ? <Link to="/my-books" className="btn-saffron mt-6">See your checklist</Link> : <Link to="/signup" className="btn-saffron mt-6">Join free</Link>}
          </Reveal>
        </div>
      </section>

      {/* 06 Visit */}
      <section id="visit" className="band-slate">
        <div className="site-container section">
          <Reveal>
            <SectionHead n="06" title="Visit the counter" />
            <div className="flex items-start gap-4"><HankoStamp>ABC</HankoStamp><div className="flex-1"><VisitBand /></div></div>
          </Reveal>
        </div>
      </section>
    </>
  );
}
