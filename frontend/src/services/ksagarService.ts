import apiClient from '@/api/client';
import type { BulkUploadResult } from '@/types/bulkUpload';

export interface BookCard {
  productId: number;
  itemType: string;
  slug: string;
  name: string;
  author?: string | null;
  publisher?: string | null;
  edition?: string | null;
  editionYear?: number | null;
  language?: string | null;
  examTags: string[];
  price: number;
  mrp?: number | null;
  latestEdition: boolean;
  rare: boolean;
  imageUrl?: string | null;
  available: boolean;
  cartable: boolean;
  category?: string | null;
  workflowCode?: string | null;
}
export interface BookFull extends BookCard {
  description?: string | null;
  features?: string[];
  images?: string[];
  pages?: number | null;
  isbn?: string | null;
  shelfSlugs?: string[];
}
export interface Shelf { slug: string; nameEn: string; nameMr?: string | null; intro?: string | null; sortOrder: number; bookCount: number }
export interface ShelfDetail extends Shelf { starterList: BookCard[] }
export interface PageOf<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }
export interface FacetValue { value: string; count: number }
export interface Facets { authors: FacetValue[]; publishers: FacetValue[]; languages: FacetValue[]; exams: FacetValue[] }
export interface BookQuery {
  shelf?: string; q?: string; language?: string; exam?: string; author?: string; publisher?: string;
  latestOnly?: boolean; inStock?: boolean; sort?: string; page?: number; size?: number;
}
export interface ProgressStage {
  code: string; label: string; ordinal: number; terminal: boolean; cancelled: boolean; cancellable: boolean;
  refundPolicy?: string | null; refundPercent?: number | null; targetMinutes?: number | null;
  reached: boolean; current: boolean; enteredAt?: string | null; expectedBy?: string | null;
}
export interface OrderProgress {
  orderId: number; orderNumber: string; workflowCode: string; currentStageCode: string; currentStageLabel: string;
  cancelled: boolean; completed: boolean; stageEnteredAt?: string | null; stages: ProgressStage[];
}
export interface StageInfo {
  code: string; label: string; ordinal: number; initial: boolean; onPaidEntry: boolean; terminal: boolean;
  cancelled: boolean; cancellable: boolean; refundPolicy?: string | null; refundPercent?: number | null; targetMinutes?: number | null;
}
export interface FoundItem { title: string; edition?: string | null; price?: number | null; productId?: number | null; productSlug?: string | null }
export interface Hunt {
  id: number; huntNumber: string; kind: 'SINGLE' | 'LIST'; title?: string | null; author?: string | null; publisher?: string | null;
  edition?: string | null; language?: string | null; quantity?: number | null; listText?: string | null; listPreview?: string | null;
  examOrCourse?: string | null; copies?: number | null; fulfilmentPreference: 'PICKUP' | 'DELIVERY'; pincode?: string | null;
  phone?: string | null; note?: string | null; listPhotoUrl?: string | null; foundItems: FoundItem[];
  orderId?: number | null; orderNumber?: string | null; stageCode?: string | null; stageLabel?: string | null;
  cancellable: boolean; terminal: boolean; cancelReason?: string | null; createdAt: string; updatedAt: string;
  staffNote?: string | null; userId?: number; customerName?: string | null;
}
export interface HuntRequest {
  kind: 'SINGLE' | 'LIST'; fulfilmentPreference: 'PICKUP' | 'DELIVERY'; phone: string; pincode?: string; note?: string;
  listPhotoUrl?: string; title?: string; author?: string; publisher?: string; edition?: string; language?: string; quantity?: number;
  listText?: string; examOrCourse?: string; copies?: number;
}
export interface HuntCreated { huntId: number; huntNumber: string; orderId: number; orderNumber?: string; stageCode: string; stageLabel?: string }
export interface EarnRule { eventType: string; label: string; coins: number; limitNote?: string | null }
export interface StudyEntry { productId: number; owned: boolean; createdAt: string; book: BookCard }
export interface PublicSuggestion { text: string; publicNote?: string | null; status: string; category?: string | null; createdAt: string }
export interface MySuggestion { id: number; text: string; category: string; status: string; publicNote?: string | null; createdAt: string }
export interface GetStarted { items: { key: string; done: boolean }[]; doneCount: number; total: number }

// Admin
export interface AdminShelf {
  id: number; slug: string; nameEn: string; nameMr?: string | null; intro?: string | null; sortOrder: number; active: boolean; starterProductIds?: number[];
}
export interface AdminBook {
  productId: number; productName: string; productSlug: string; price: number; active: boolean; category?: string | null; workflowCode?: string | null;
  hasDetail: boolean; author?: string | null; publisher?: string | null; edition?: string | null; editionYear?: number | null;
  language?: string | null; examTags?: string[]; isbn?: string | null; mrp?: number | null; latestEdition?: boolean; rare?: boolean; pages?: number | null;
}
export interface AdminSuggestion {
  id: number; text: string; category: string; status: 'NEW' | 'PLANNED' | 'DONE'; publicNote?: string | null; showPublic: boolean; createdAt: string; userId?: number;
}

const d = <T,>(p: Promise<{ data: T }>) => p.then((r) => r.data);
const upload = (url: string) => (file: File): Promise<BulkUploadResult> => {
  const fd = new FormData();
  fd.append('file', file);
  return d<BulkUploadResult>(apiClient.post(url, fd));
};

export const ksagar = {
  shelves: () => d<Shelf[]>(apiClient.get('/api/v1/shelves')),
  shelf: (slug: string) => d<ShelfDetail>(apiClient.get(`/api/v1/shelves/${slug}`)),
  books: (params: BookQuery) => d<PageOf<BookCard>>(apiClient.get('/api/v1/books', { params })),
  book: (slug: string) => d<BookFull>(apiClient.get(`/api/v1/books/${slug}`)),
  facets: () => d<Facets>(apiClient.get('/api/v1/books/facets')),
  stages: (code: string) => d<StageInfo[]>(apiClient.get(`/api/v1/workflows/${code}/stages`)),
  earnRules: () => d<EarnRule[]>(apiClient.get('/api/v1/rewards/earn-rules')),
  publicSuggestions: () => d<PublicSuggestion[]>(apiClient.get('/api/v1/suggestions/public')),
  progress: (orderId: number) => d<OrderProgress>(apiClient.get(`/api/v1/order-progress/${orderId}`)),
  createHunt: (body: HuntRequest) => d<HuntCreated>(apiClient.post('/api/v1/book-hunts', body)),
  myHunts: () => d<Hunt[]>(apiClient.get('/api/v1/book-hunts')),
  hunt: (id: number) => d<Hunt>(apiClient.get(`/api/v1/book-hunts/${id}`)),
  studyList: () => d<StudyEntry[]>(apiClient.get('/api/v1/study-list')),
  studyIds: () => d<number[]>(apiClient.get('/api/v1/study-list/ids')),
  addStudy: (productId: number) => d<StudyEntry>(apiClient.post('/api/v1/study-list', { productId })),
  setOwned: (productId: number, owned: boolean) => d<StudyEntry>(apiClient.patch(`/api/v1/study-list/${productId}`, { owned })),
  removeStudy: (productId: number) => apiClient.delete(`/api/v1/study-list/${productId}`),
  suggest: (text: string, category: string) => d<{ id: number; status: string; coinsAwarded?: number }>(apiClient.post('/api/v1/suggestions', { text, category })),
  mySuggestions: () => d<MySuggestion[]>(apiClient.get('/api/v1/suggestions/mine')),
  getStarted: () => d<GetStarted>(apiClient.get('/api/v1/me/get-started')),
  // admin
  adminShelves: () => d<AdminShelf[]>(apiClient.get('/api/v1/admin/shelves')),
  saveShelf: (s: Partial<AdminShelf>) => (s.id == null ? d<AdminShelf>(apiClient.post('/api/v1/admin/shelves', s)) : d<AdminShelf>(apiClient.put(`/api/v1/admin/shelves/${s.id}`, s))),
  deleteShelf: (id: number) => apiClient.delete(`/api/v1/admin/shelves/${id}`),
  bulkShelves: upload('/api/v1/admin/shelves/bulk-upload'),
  adminBooks: () => d<AdminBook[]>(apiClient.get('/api/v1/admin/books')),
  saveBook: (productId: number, body: Record<string, unknown>) => d<unknown>(apiClient.put(`/api/v1/admin/books/${productId}`, body)),
  deleteBook: (productId: number) => apiClient.delete(`/api/v1/admin/books/${productId}`),
  bulkBooks: upload('/api/v1/admin/books/bulk-upload'),
  adminHunts: () => d<Hunt[]>(apiClient.get('/api/v1/admin/book-hunts')),
  saveHunt: (id: number, body: { staffNote: string; foundItems: FoundItem[] }) => d<Hunt>(apiClient.put(`/api/v1/admin/book-hunts/${id}`, body)),
  createProductFromHunt: (id: number, body: Record<string, unknown>) => d<{ productId: number; slug: string; name: string }>(apiClient.post(`/api/v1/admin/book-hunts/${id}/create-product`, body)),
  bulkHunts: upload('/api/v1/admin/book-hunts/bulk-upload'),
  adminSuggestions: () => d<AdminSuggestion[]>(apiClient.get('/api/v1/admin/suggestions')),
  saveSuggestion: (id: number, body: { status: string; publicNote: string; showPublic: boolean }) => d<AdminSuggestion>(apiClient.put(`/api/v1/admin/suggestions/${id}`, body)),
  deleteSuggestion: (id: number) => apiClient.delete(`/api/v1/admin/suggestions/${id}`),
  bulkSuggestions: upload('/api/v1/admin/suggestions/bulk-upload'),
};
