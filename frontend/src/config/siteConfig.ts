import type { SiteConfig } from '@/shell';

export const siteConfig: SiteConfig = {
  header: {
    brandName: "K'sagar Book Centre",
    logoUrl: null,
    navLinks: [
      { label: 'Shelves', href: '/shelves' },
      { label: 'Find a book', href: '/find-a-book' },
      { label: 'My books', href: '/my-books' },
      { label: 'Our story', href: '/our-story' },
      { label: 'Visit', href: '/visit' },
      { label: 'Support', href: '/support' },
    ],
    ctaButton: { label: 'Find this book for me', href: '/find-a-book' },
    showAuth: true,
    showCart: true,
    bgClass: 'bg-[#141B24] border-b-[#C9A26B]',
    textClass: 'text-[#ECEAE3]',
    hoverClass: 'hover:text-[#F08C2E]',
    ctaClass: 'bg-[#F08C2E] text-[#141B24] hover:bg-[#F5A04F]',
  },
  footer: {
    brandName: "K'sagar Book Centre",
    tagline: "Tell us the book, we'll find it. पुस्तक सांगा, आम्ही शोधतो. Prices include the printed MRP for comparison. Reviews earn coins whatever the rating.",
    address: 'Appa Balwant Chowk, 639, Nuten Classic Building, NC Kelkar Road, Narayan Peth, Pune, Maharashtra 411030',
    phone: '+919823121395',
    email: null,
    openingHours: 'Mon–Sun 10 AM–9 PM · Call 098231 21395 in shop hours, or open a Support case any time',
    quickLinks: [
      { label: 'Shelves', href: '/shelves' },
      { label: 'Find a book', href: '/find-a-book' },
      { label: 'My account', href: '/account' },
      { label: 'My books', href: '/my-books' },
      { label: 'Suggest an idea', href: '/ideas' },
      { label: 'Loyalty terms', href: '/loyalty-terms' },
      { label: 'Support', href: '/support' },
      { label: 'Directions', href: 'https://www.google.com/maps/dir/?api=1&destination=K%27sagar+Book+Centre&destination_place_id=ChIJq6qqWnrAwjsRPvnr9zO8pGY', external: true },
    ],
    socialLinks: [{ platform: 'whatsapp', url: 'https://wa.me/919823121395' }],
    // Fixed paper stub: headings/borders pinned so it reads the same in light and dark theme.
    bgClass: 'bg-[#F4EFE3] border-t-4 border-dashed border-[#141B24] [&_h3]:text-[#1A1F26] [&_h4]:text-[#1A1F26] [&_.border-border]:border-[#C9A26B]',
    textClass: 'text-[#3E4651]',
    accentClass: 'hover:text-[#24407A] underline-offset-4 hover:underline',
  },
};

export default siteConfig;
