import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { withToast } from '@/lib/apiToast';
import { useAuth } from '@/context/AuthContext';
import { ksagar, type BookQuery, type HuntRequest, type FoundItem } from '@/services/ksagarService';

export const useShelves = () => useQuery({ queryKey: ['shelves'], queryFn: ksagar.shelves, staleTime: 60_000 });
export const useShelf = (slug: string | undefined) =>
  useQuery({ queryKey: ['shelf', slug], queryFn: () => ksagar.shelf(slug as string), enabled: !!slug });
export const useBooks = (q: BookQuery) => useQuery({ queryKey: ['books', q], queryFn: () => ksagar.books(q) });
export const useBookBySlug = (slug: string | undefined) =>
  useQuery({ queryKey: ['book', slug], queryFn: () => ksagar.book(slug as string), enabled: !!slug });
export const useFacets = () => useQuery({ queryKey: ['facets'], queryFn: ksagar.facets, staleTime: 60_000 });
export const useEarnRules = () => useQuery({ queryKey: ['earn-rules'], queryFn: ksagar.earnRules, staleTime: 60_000 });
export const usePublicSuggestions = () => useQuery({ queryKey: ['suggestions-public'], queryFn: ksagar.publicSuggestions });
export const useOrderProgress = (orderId: number | null | undefined) =>
  useQuery({ queryKey: ['order-progress', orderId], queryFn: () => ksagar.progress(orderId as number), enabled: orderId != null, refetchInterval: 30_000 });

export const useMyHunts = () => {
  const { isAuthenticated } = useAuth();
  return useQuery({ queryKey: ['hunts', 'mine'], queryFn: ksagar.myHunts, enabled: isAuthenticated });
};
export const useHunt = (id: number | null) =>
  useQuery({ queryKey: ['hunt', id], queryFn: () => ksagar.hunt(id as number), enabled: id != null });
export const useCreateHunt = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (b: HuntRequest) => withToast(ksagar.createHunt(b), 'Request sent, the hunt is on'),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['hunts'] }); qc.invalidateQueries({ queryKey: ['get-started'] }); },
  });
};

export const useStudyIds = () => {
  const { isAuthenticated } = useAuth();
  return useQuery({ queryKey: ['study-ids'], queryFn: ksagar.studyIds, enabled: isAuthenticated });
};
export const useStudyList = () => useQuery({ queryKey: ['study-list'], queryFn: ksagar.studyList });
export const useToggleStudy = () => {
  const qc = useQueryClient();
  const refresh = () => { qc.invalidateQueries({ queryKey: ['study-ids'] }); qc.invalidateQueries({ queryKey: ['study-list'] }); qc.invalidateQueries({ queryKey: ['get-started'] }); };
  return useMutation({
    mutationFn: async ({ productId, on }: { productId: number; on: boolean }) => {
      if (on) await withToast(ksagar.addStudy(productId), 'Saved to your study list');
      else await withToast(ksagar.removeStudy(productId), 'Removed from your study list');
    },
    onSuccess: refresh,
  });
};
export const useSetOwned = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ productId, owned }: { productId: number; owned: boolean }) => ksagar.setOwned(productId, owned),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['study-list'] }),
  });
};

export const useGetStarted = () => {
  const { isAuthenticated } = useAuth();
  return useQuery({ queryKey: ['get-started'], queryFn: ksagar.getStarted, enabled: isAuthenticated });
};
export const useMySuggestions = () => {
  const { isAuthenticated } = useAuth();
  return useQuery({ queryKey: ['suggestions-mine'], queryFn: ksagar.mySuggestions, enabled: isAuthenticated });
};
export const useSuggest = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ text, category }: { text: string; category: string }) => ksagar.suggest(text, category),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['suggestions-mine'] }); qc.invalidateQueries({ queryKey: ['get-started'] }); qc.invalidateQueries({ queryKey: ['loyalty'] }); },
  });
};

// Admin
export const useAdminShelves = () => useQuery({ queryKey: ['admin-shelves'], queryFn: ksagar.adminShelves });
export const useAdminBooks = () => useQuery({ queryKey: ['admin-books'], queryFn: ksagar.adminBooks });
export const useAdminHunts = () => useQuery({ queryKey: ['admin-hunts'], queryFn: ksagar.adminHunts });
export const useAdminSuggestions = () => useQuery({ queryKey: ['admin-suggestions'], queryFn: ksagar.adminSuggestions });

export function useAdminMutation<T>(key: string, fn: (v: T) => Promise<unknown>, message: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (v: T) => withToast(fn(v), message),
    onSuccess: () => { qc.invalidateQueries({ queryKey: [key] }); qc.invalidateQueries({ queryKey: ['shelves'] }); qc.invalidateQueries({ queryKey: ['books'] }); },
  });
}
export type { FoundItem };
