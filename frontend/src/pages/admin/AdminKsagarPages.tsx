import { useState } from 'react';
import { Pencil, Trash2, PackagePlus } from 'lucide-react';
import { toast } from 'sonner';
import type { ColDef } from 'ag-grid-community';
import { AdminDataGrid } from '@/components/admin/AdminDataGrid';
import { type RowAction } from '@/components/admin/RowActionsCell';
import { BulkUploadDialog } from '@/components/admin/BulkUploadDialog';
import { StepperSheet, type WizardStep } from '@/components/admin/StepperSheet';
import { ConfirmDialog } from '@/components/ConfirmDialog';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { Textarea } from '@/components/ui/textarea';
import { useAdminBooks, useAdminHunts, useAdminMutation, useAdminShelves, useAdminSuggestions } from '@/hooks/ksagarHooks';
import { ksagar, type AdminBook, type AdminShelf, type AdminSuggestion, type FoundItem, type Hunt } from '@/services/ksagarService';

const bad = 'border-destructive focus-visible:ring-destructive';
const ErrorBar = ({ errors }: { errors: string[] }) => errors.length === 0 ? null : (
  <div role="alert" className="rounded border border-destructive p-3 text-sm text-destructive"><ul className="list-disc pl-5">{errors.map((e) => <li key={e}>{e}</li>)}</ul></div>
);
const Header = ({ title, children }: { title: string; children?: React.ReactNode }) => (
  <div className="flex flex-wrap items-center justify-between gap-2"><h1 className="text-2xl font-bold">{title}</h1><div className="flex gap-2">{children}</div></div>
);

/* ── Books (BookDetail) ── */
interface BookForm { productId: number; name: string; price: number; author: string; publisher: string; edition: string; editionYear: string; language: string; examTags: string; isbn: string; mrp: string; latestEdition: boolean; rare: boolean; pages: string }
export function AdminBooksPage() {
  const { data, isLoading } = useAdminBooks();
  const save = useAdminMutation('admin-books', (v: { id: number; body: Record<string, unknown> }) => ksagar.saveBook(v.id, v.body), 'Book saved');
  const remove = useAdminMutation('admin-books', (id: number) => ksagar.deleteBook(id), 'Book details removed');
  const [form, setForm] = useState<BookForm | null>(null);
  const [del, setDel] = useState<AdminBook | null>(null);
  const patch = (p: Partial<BookForm>) => setForm((f) => (f ? { ...f, ...p } : f));
  const errors: string[] = [];
  if (form) {
    if (form.mrp === '' || Number(form.mrp) < 0) errors.push('Printed MRP is required.');
    else if (form.price > Number(form.mrp)) errors.push(`Price can't exceed MRP (price is ₹${form.price}).`);
    if (form.editionYear && (Number(form.editionYear) < 1800 || Number(form.editionYear) > new Date().getFullYear() + 1)) errors.push('Edition year looks wrong.');
    if (form.isbn && !/^(\d{10}|\d{13})$/.test(form.isbn)) errors.push('ISBN must be 10 or 13 digits.');
  }
  const toForm = (b: AdminBook): BookForm => ({ productId: b.productId, name: b.productName, price: b.price, author: b.author ?? '', publisher: b.publisher ?? '', edition: b.edition ?? '', editionYear: b.editionYear?.toString() ?? '', language: b.language ?? 'ENGLISH', examTags: (b.examTags ?? []).join(', '), isbn: b.isbn ?? '', mrp: b.mrp?.toString() ?? '', latestEdition: !!b.latestEdition, rare: !!b.rare, pages: b.pages?.toString() ?? '' });
  const onSave = () => form && save.mutate({ id: form.productId, body: {
    author: form.author, publisher: form.publisher, edition: form.edition, editionYear: form.editionYear ? Number(form.editionYear) : null, language: form.language,
    examTags: form.examTags.split(',').map((t) => t.trim().toUpperCase()).filter(Boolean), isbn: form.isbn || null, mrp: Number(form.mrp), latestEdition: form.latestEdition, rare: form.rare, pages: form.pages ? Number(form.pages) : null,
  } }, { onSuccess: () => setForm(null) });
  const cols: ColDef<AdminBook>[] = [
    { field: 'productName', headerName: 'Book', flex: 2 }, { field: 'author', flex: 1 }, { field: 'edition', maxWidth: 140 }, { field: 'language', maxWidth: 130 },
    { field: 'price', maxWidth: 110 }, { field: 'mrp', headerName: 'MRP', maxWidth: 110 }, { field: 'latestEdition', headerName: 'Latest', valueFormatter: (p) => (p.value ? 'Yes' : ''), maxWidth: 100 }, { field: 'rare', valueFormatter: (p) => (p.value ? 'Yes' : ''), maxWidth: 90 },
  ];
  const actions: RowAction<AdminBook>[] = [{ label: 'Edit details', icon: Pencil, onClick: (r) => setForm(toForm(r)) }, { label: 'Remove details', icon: Trash2, danger: true, onClick: (r) => setDel(r) }];
  const steps: WizardStep[] = form ? [{
    id: 'd', title: 'Book details', error: errors.length > 0, complete: errors.length === 0, content: (<>
      <ErrorBar errors={errors} />
      <p className="text-sm text-muted-foreground">{form.name} · price ₹{form.price} (edit the price in Products).</p>
      {([['author', 'Author'], ['publisher', 'Publisher'], ['edition', 'Edition (e.g. 6th revised)'], ['editionYear', 'Edition year'], ['isbn', 'ISBN (10 or 13 digits)'], ['pages', 'Pages']] as const).map(([k, l]) => (
        <div key={k} className="grid gap-2"><Label htmlFor={`b-${k}`}>{l}</Label><Input id={`b-${k}`} value={form[k]} onChange={(e) => patch({ [k]: e.target.value } as Partial<BookForm>)} /></div>))}
      <div className="grid gap-2"><Label htmlFor="b-lang">Language</Label><select id="b-lang" className="h-10 rounded border bg-background px-2" value={form.language} onChange={(e) => patch({ language: e.target.value })}>{['ENGLISH', 'MARATHI', 'HINDI', 'BILINGUAL'].map((l) => <option key={l}>{l}</option>)}</select></div>
      <div className="grid gap-2"><Label htmlFor="b-tags">Exam tags (comma separated: MPSC, UPSC, BANKING_SSC, NET_SET, MEDICAL, LITERATURE, RARE)</Label><Input id="b-tags" value={form.examTags} onChange={(e) => patch({ examTags: e.target.value })} /></div>
      <div className="grid gap-2"><Label htmlFor="b-mrp">Printed MRP (₹)</Label><Input id="b-mrp" type="number" className={errors.some((e) => e.includes('MRP')) ? bad : ''} value={form.mrp} onChange={(e) => patch({ mrp: e.target.value })} /></div>
      <div className="flex items-center justify-between"><Label htmlFor="b-latest">Latest edition</Label><Switch id="b-latest" checked={form.latestEdition} onCheckedChange={(v) => patch({ latestEdition: v })} /></div>
      <div className="flex items-center justify-between"><Label htmlFor="b-rare">Rare find</Label><Switch id="b-rare" checked={form.rare} onCheckedChange={(v) => patch({ rare: v })} /></div>
    </>) }] : [];
  return (
    <div className="space-y-4">
      <Header title="Books"><BulkUploadDialog title="Bulk upload book details" columns={['productSlug', 'author', 'publisher', 'edition', 'editionYear', 'language', 'examTags', 'isbn', 'mrp', 'latestEdition', 'rare']} sampleRow={['indian-polity-m-laxmikanth', 'M. Laxmikanth', 'McGraw Hill', '7th', '2023', 'ENGLISH', 'UPSC', '', '860', 'true', 'false']} templateName="books-template.csv" onUpload={ksagar.bulkBooks} /></Header>
      <p role="note" className="rounded border p-3 text-sm">Demo catalogue: every price and MRP is a placeholder. Replace with the shop’s real catalogue before launch. Add or change prices in Products.</p>
      {isLoading ? <p className="text-sm text-muted-foreground">Loading…</p> : <AdminDataGrid<AdminBook> rowData={data ?? []} columnDefs={cols} actions={actions} emptyMessage="No books." testId="admin-books-grid" />}
      <StepperSheet open={form != null} onOpenChange={(n) => !n && setForm(null)} title={`Edit — ${form?.name ?? ''}`} steps={steps} canSave={errors.length === 0} saving={save.isPending} onSave={onSave} />
      <ConfirmDialog open={del != null} onOpenChange={() => setDel(null)} title="Remove book details?" description="The product stays; only its author, edition and MRP details are removed." confirmLabel="Remove" pendingLabel="Removing…" pending={remove.isPending} destructive onConfirm={() => del && remove.mutate(del.productId, { onSuccess: () => setDel(null) })} />
    </div>
  );
}

/* ── Shelves ── */
interface ShelfForm { id: number | null; slug: string; nameEn: string; nameMr: string; intro: string; sortOrder: string; active: boolean; starter: string }
export function AdminShelvesPage() {
  const { data, isLoading } = useAdminShelves();
  const save = useAdminMutation('admin-shelves', (b: Partial<AdminShelf>) => ksagar.saveShelf(b), 'Shelf saved');
  const remove = useAdminMutation('admin-shelves', (id: number) => ksagar.deleteShelf(id), 'Shelf deleted');
  const [form, setForm] = useState<ShelfForm | null>(null);
  const [del, setDel] = useState<AdminShelf | null>(null);
  const patch = (p: Partial<ShelfForm>) => setForm((f) => (f ? { ...f, ...p } : f));
  const errors: string[] = [];
  if (form) {
    if (!/^[a-z0-9]+(-[a-z0-9]+)*$/.test(form.slug) || form.slug.length > 60) errors.push('Slug must be lower-case kebab (a-z, 0-9, hyphens), up to 60 characters.');
    if (form.nameEn.trim().length < 2) errors.push('English name is required.');
    if (form.intro.length > 600) errors.push('Intro can be up to 600 characters.');
    if (!/^\d{1,4}$/.test(form.sortOrder)) errors.push('Sort order must be 0 to 9999.');
    if (form.starter && !/^\d+(\s*,\s*\d+)*$/.test(form.starter.trim())) errors.push('Starter list is comma-separated product ids.');
  }
  const toForm = (s: AdminShelf | null): ShelfForm => s ? { id: s.id, slug: s.slug, nameEn: s.nameEn, nameMr: s.nameMr ?? '', intro: s.intro ?? '', sortOrder: String(s.sortOrder), active: s.active, starter: (s.starterProductIds ?? []).join(', ') } : { id: null, slug: '', nameEn: '', nameMr: '', intro: '', sortOrder: '100', active: true, starter: '' };
  const onSave = () => form && save.mutate({ id: form.id ?? undefined, slug: form.slug, nameEn: form.nameEn, nameMr: form.nameMr, intro: form.intro, sortOrder: Number(form.sortOrder), active: form.active, starterProductIds: form.starter.trim() ? form.starter.split(',').map((x) => Number(x.trim())) : [] }, { onSuccess: () => setForm(null) });
  const cols: ColDef<AdminShelf>[] = [{ field: 'slug', maxWidth: 160 }, { field: 'nameEn', headerName: 'Name', flex: 1 }, { field: 'nameMr', headerName: 'Marathi', flex: 1 }, { field: 'sortOrder', headerName: 'Order', maxWidth: 100 }, { field: 'active', valueFormatter: (p) => (p.value ? 'Yes' : 'No'), maxWidth: 100 }];
  const actions: RowAction<AdminShelf>[] = [{ label: 'Edit', icon: Pencil, onClick: (r) => setForm(toForm(r)) }, { label: 'Delete', icon: Trash2, danger: true, onClick: (r) => setDel(r) }];
  const steps: WizardStep[] = form ? [{ id: 's', title: 'Shelf', error: errors.length > 0, complete: errors.length === 0, content: (<>
    <ErrorBar errors={errors} />
    <div className="grid gap-2"><Label htmlFor="s-slug">Slug</Label><Input id="s-slug" value={form.slug} onChange={(e) => patch({ slug: e.target.value })} /></div>
    <div className="grid gap-2"><Label htmlFor="s-en">English name</Label><Input id="s-en" value={form.nameEn} onChange={(e) => patch({ nameEn: e.target.value })} /></div>
    <div className="grid gap-2"><Label htmlFor="s-mr">Marathi name</Label><Input id="s-mr" value={form.nameMr} onChange={(e) => patch({ nameMr: e.target.value })} /></div>
    <div className="grid gap-2"><Label htmlFor="s-intro">Intro</Label><Textarea id="s-intro" value={form.intro} onChange={(e) => patch({ intro: e.target.value })} /></div>
    <div className="grid gap-2"><Label htmlFor="s-ord">Sort order</Label><Input id="s-ord" value={form.sortOrder} onChange={(e) => patch({ sortOrder: e.target.value })} /></div>
    <div className="grid gap-2"><Label htmlFor="s-start">Starter list (product ids, in order)</Label><Input id="s-start" value={form.starter} onChange={(e) => patch({ starter: e.target.value })} /></div>
    <div className="flex items-center justify-between"><Label htmlFor="s-act">Active</Label><Switch id="s-act" checked={form.active} onCheckedChange={(v) => patch({ active: v })} /></div>
  </>) }] : [];
  return (
    <div className="space-y-4">
      <Header title="Shelves"><BulkUploadDialog title="Bulk upload shelves" columns={['slug', 'nameEn', 'nameMr', 'intro', 'sortOrder']} sampleRow={['mpsc', 'MPSC', 'एमपीऎससी', 'State services guides', '10']} templateName="shelves-template.csv" onUpload={ksagar.bulkShelves} /><Button onClick={() => setForm(toForm(null))}>New shelf</Button></Header>
      {isLoading ? <p className="text-sm text-muted-foreground">Loading…</p> : <AdminDataGrid<AdminShelf> rowData={data ?? []} columnDefs={cols} actions={actions} emptyMessage="No shelves." testId="admin-shelves-grid" />}
      <StepperSheet open={form != null} onOpenChange={(n) => !n && setForm(null)} title={form?.id == null ? 'New shelf' : `Edit — ${form?.nameEn}`} steps={steps} canSave={errors.length === 0 && !!form?.slug} saving={save.isPending} onSave={onSave} />
      <ConfirmDialog open={del != null} onOpenChange={() => setDel(null)} title="Delete shelf?" description="Books stay in the catalogue; only the shelf is removed." confirmLabel="Delete" pendingLabel="Deleting…" pending={remove.isPending} destructive onConfirm={() => del && remove.mutate(del.id, { onSuccess: () => setDel(null) })} />
    </div>
  );
}

/* ── Book hunts ── */
interface HuntForm { id: number; number: string; staffNote: string; found: string; ctTitle: string; ctPrice: string; ctMrp: string; ctShelf: string }
const parseFound = (txt: string): FoundItem[] => txt.split('\n').map((l) => l.trim()).filter(Boolean).map((l) => { const [title, edition, price, productId] = l.split('|').map((x) => x.trim()); return { title, edition: edition || null, price: price ? Number(price) : null, productId: productId ? Number(productId) : null }; });
export function AdminHuntsPage() {
  const { data, isLoading } = useAdminHunts();
  const save = useAdminMutation('admin-hunts', (v: { id: number; staffNote: string; foundItems: FoundItem[] }) => ksagar.saveHunt(v.id, { staffNote: v.staffNote, foundItems: v.foundItems }), 'Hunt updated');
  const create = useAdminMutation('admin-hunts', (v: { id: number; body: Record<string, unknown> }) => ksagar.createProductFromHunt(v.id, v.body), 'Catalogue book created');
  const [form, setForm] = useState<HuntForm | null>(null);
  const patch = (p: Partial<HuntForm>) => setForm((f) => (f ? { ...f, ...p } : f));
  const errors: string[] = [];
  if (form) {
    if (form.staffNote.length > 4000) errors.push('Note can be up to 4,000 characters.');
    parseFound(form.found).forEach((i, n) => { if (!i.title || i.title.length > 200) errors.push(`Found line ${n + 1}: title is required (max 200).`); if (i.price != null && (Number.isNaN(i.price) || i.price < 0)) errors.push(`Found line ${n + 1}: price must be 0 or more.`); });
    if (form.ctTitle && (!form.ctPrice || Number(form.ctPrice) < 0)) errors.push('Catalogue book needs a price.');
    if (form.ctTitle && form.ctMrp && Number(form.ctPrice) > Number(form.ctMrp)) errors.push("Price can't exceed MRP.");
  }
  const toForm = (h: Hunt): HuntForm => ({ id: h.id, number: h.huntNumber, staffNote: h.staffNote ?? '', found: (h.foundItems ?? []).map((i) => [i.title, i.edition ?? '', i.price ?? '', i.productId ?? ''].join(' | ')).join('\n'), ctTitle: '', ctPrice: '', ctMrp: '', ctShelf: '' });
  const onSave = async () => {
    if (!form) return;
    if (form.ctTitle) {
      await create.mutateAsync({ id: form.id, body: { title: form.ctTitle, price: Number(form.ctPrice), mrp: form.ctMrp ? Number(form.ctMrp) : undefined, shelf: form.ctShelf || undefined } });
      toast.success('Added to the hunt’s found items');
    }
    if (form.found.trim() || form.staffNote !== '') save.mutate({ id: form.id, staffNote: form.staffNote, foundItems: parseFound(form.found) }, { onSuccess: () => setForm(null) }); else setForm(null);
  };
  const cols: ColDef<Hunt>[] = [
    { field: 'huntNumber', headerName: 'Hunt', maxWidth: 140 }, { headerName: 'Customer', valueGetter: (p) => p.data?.customerName ?? '', flex: 1 },
    { headerName: 'Request', valueGetter: (p) => p.data?.title ?? p.data?.listPreview ?? '', flex: 2 }, { field: 'kind', maxWidth: 100 }, { field: 'copies', maxWidth: 90 },
    { field: 'stageLabel', headerName: 'Stage', maxWidth: 160 }, { headerName: 'Created', valueGetter: (p) => (p.data ? new Date(p.data.createdAt).toLocaleDateString('en-IN') : ''), maxWidth: 130 },
  ];
  const actions: RowAction<Hunt>[] = [{ label: 'Notes and found items', icon: Pencil, onClick: (r) => setForm(toForm(r)) }, { label: 'Create catalogue book', icon: PackagePlus, onClick: (r) => setForm({ ...toForm(r), ctTitle: r.title ?? '' }) }];
  const steps: WizardStep[] = form ? [
    { id: 'n', title: 'Note and found items', description: 'Shown to the customer', error: errors.length > 0, complete: errors.length === 0, content: (<>
      <ErrorBar errors={errors} />
      <div className="grid gap-2"><Label htmlFor="h-note">Note to the customer</Label><Textarea id="h-note" rows={4} value={form.staffNote} onChange={(e) => patch({ staffNote: e.target.value })} /></div>
      <div className="grid gap-2"><Label htmlFor="h-found">Found items, one per line: title | edition | price | product id (optional)</Label><Textarea id="h-found" rows={6} value={form.found} onChange={(e) => patch({ found: e.target.value })} /></div>
      <p className="text-sm text-muted-foreground">Move the stage on the Orders board: Hunting, then Found, then Closed. To say we couldn’t source it, cancel the order with the reason “Couldn’t source this title”.</p>
    </>) },
    { id: 'c', title: 'Create catalogue book', description: 'Optional', content: (<>
      <div className="grid gap-2"><Label htmlFor="c-t">Title</Label><Input id="c-t" value={form.ctTitle} onChange={(e) => patch({ ctTitle: e.target.value })} /></div>
      <div className="grid gap-2"><Label htmlFor="c-p">Price (₹)</Label><Input id="c-p" type="number" value={form.ctPrice} onChange={(e) => patch({ ctPrice: e.target.value })} /></div>
      <div className="grid gap-2"><Label htmlFor="c-m">Printed MRP (₹)</Label><Input id="c-m" type="number" value={form.ctMrp} onChange={(e) => patch({ ctMrp: e.target.value })} /></div>
      <div className="grid gap-2"><Label htmlFor="c-s">Shelf slug</Label><Input id="c-s" value={form.ctShelf} onChange={(e) => patch({ ctShelf: e.target.value })} /></div>
    </>) },
  ] : [];
  return (
    <div className="space-y-4">
      <Header title="Book hunts"><BulkUploadDialog title="Bulk upload past requests" columns={['title', 'author', 'edition', 'language', 'phone', 'status']} sampleRow={['Shyamchi Aai', 'Sane Guruji', 'hardbound', 'MARATHI', '9800000000', 'CLOSED']} templateName="hunts-template.csv" onUpload={ksagar.bulkHunts} /></Header>
      {isLoading ? <p className="text-sm text-muted-foreground">Loading…</p> : <AdminDataGrid<Hunt> rowData={data ?? []} columnDefs={cols} actions={actions} emptyMessage="No hunts yet." testId="admin-hunts-grid" />}
      <StepperSheet open={form != null} onOpenChange={(n) => !n && setForm(null)} title={`Hunt ${form?.number ?? ''}`} steps={steps} canSave={errors.length === 0} saving={save.isPending || create.isPending} onSave={onSave} />
    </div>
  );
}

/* ── Suggestions ── */
export function AdminSuggestionsPage() {
  const { data, isLoading } = useAdminSuggestions();
  const save = useAdminMutation('admin-suggestions', (v: { id: number; status: string; publicNote: string; showPublic: boolean }) => ksagar.saveSuggestion(v.id, v), 'Idea updated');
  const remove = useAdminMutation('admin-suggestions', (id: number) => ksagar.deleteSuggestion(id), 'Idea deleted');
  const [form, setForm] = useState<AdminSuggestion | null>(null);
  const [del, setDel] = useState<AdminSuggestion | null>(null);
  const patch = (p: Partial<AdminSuggestion>) => setForm((f) => (f ? { ...f, ...p } : f));
  const errors: string[] = form && (form.publicNote ?? '').length > 500 ? ['Public note can be up to 500 characters.'] : [];
  const cols: ColDef<AdminSuggestion>[] = [{ field: 'text', flex: 3 }, { field: 'category', maxWidth: 120 }, { field: 'status', maxWidth: 120 }, { field: 'showPublic', headerName: 'Public', valueFormatter: (p) => (p.value ? 'Yes' : ''), maxWidth: 100 }, { headerName: 'Received', valueGetter: (p) => (p.data ? new Date(p.data.createdAt).toLocaleDateString('en-IN') : ''), maxWidth: 130 }];
  const actions: RowAction<AdminSuggestion>[] = [{ label: 'Review', icon: Pencil, onClick: (r) => setForm({ ...r, publicNote: r.publicNote ?? '' }) }, { label: 'Delete', icon: Trash2, danger: true, onClick: (r) => setDel(r) }];
  const steps: WizardStep[] = form ? [{ id: 'r', title: 'Review', error: errors.length > 0, complete: true, content: (<>
    <ErrorBar errors={errors} />
    <p className="rounded border p-3 text-sm">{form.text}</p>
    <div className="grid gap-2"><Label htmlFor="g-st">Status</Label><select id="g-st" className="h-10 rounded border bg-background px-2" value={form.status} onChange={(e) => patch({ status: e.target.value as AdminSuggestion['status'] })}><option value="NEW">New</option><option value="PLANNED">Planned</option><option value="DONE">Done</option></select></div>
    <div className="grid gap-2"><Label htmlFor="g-note">Public note</Label><Textarea id="g-note" value={form.publicNote ?? ''} onChange={(e) => patch({ publicNote: e.target.value })} /></div>
    <div className="flex items-center justify-between"><Label htmlFor="g-pub">Show on the public “ideas we acted on” list (when Planned or Done)</Label><Switch id="g-pub" checked={form.showPublic} onCheckedChange={(v) => patch({ showPublic: v })} /></div>
  </>) }] : [];
  return (
    <div className="space-y-4">
      <Header title="Ideas"><BulkUploadDialog title="Bulk upload ideas" columns={['text', 'category', 'status', 'publicNote', 'showPublic']} sampleRow={['Stock NET-SET Paper II in Marathi', 'BOOKS', 'NEW', '', 'false']} templateName="ideas-template.csv" onUpload={ksagar.bulkSuggestions} /></Header>
      {isLoading ? <p className="text-sm text-muted-foreground">Loading…</p> : <AdminDataGrid<AdminSuggestion> rowData={data ?? []} columnDefs={cols} actions={actions} emptyMessage="No ideas yet." testId="admin-suggestions-grid" />}
      <StepperSheet open={form != null} onOpenChange={(n) => !n && setForm(null)} title="Review idea" steps={steps} canSave={errors.length === 0} saving={save.isPending} onSave={() => form && save.mutate({ id: form.id, status: form.status, publicNote: form.publicNote ?? '', showPublic: form.showPublic }, { onSuccess: () => setForm(null) })} />
      <ConfirmDialog open={del != null} onOpenChange={() => setDel(null)} title="Delete idea?" description="This permanently deletes the idea." confirmLabel="Delete" pendingLabel="Deleting…" pending={remove.isPending} destructive onConfirm={() => del && remove.mutate(del.id, { onSuccess: () => setDel(null) })} />
    </div>
  );
}
