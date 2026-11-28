/**
 * Seller Marketplace — Sellers browse farmer produce listings and send offers
 * Route: /seller-marketplace
 * Standalone layout (no site header/footer)
 */

import { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import {
  ShoppingBag, LogOut, User, Search, Filter, MapPin, Calendar,
  CheckCircle2, ArrowLeft, Bell,
  Package, Send, X, Star, Sparkles, Loader2,
} from 'lucide-react';
import { sellerOffers } from '@/lib/mockData';
import type { ProduceListing, SellerOffer, ProduceCategory } from '@/lib/mockData';
import { clearSession, getAvailableProduceListings, getCurrentUser, createSellerOffer, getMyOffers } from '@/lib/api-client';
import type { ProduceListingRecord } from '@/lib/api-client';
import { semanticSupplierSearch } from '@/lib/api-client';
import type { SemanticSearchResponse } from '@/lib/api-client';

// ── Constants ─────────────────────────────────────────────────────────────────

const STATUS_CFG: Record<ProduceListing['status'], { label: string; color: string; bg: string; border: string }> = {
  Available:       { label: 'Available',       color: 'text-green-700',  bg: 'bg-green-50',  border: 'border-green-200' },
  'Offer Received':{ label: 'Offer Received',  color: 'text-blue-700',   bg: 'bg-blue-50',   border: 'border-blue-200' },
  Sold:            { label: 'Sold',            color: 'text-gray-500',   bg: 'bg-gray-100',  border: 'border-gray-200' },
  Expired:         { label: 'Expired',         color: 'text-red-600',    bg: 'bg-red-50',    border: 'border-red-200' },
};

const OFFER_STATUS_CFG: Record<SellerOffer['status'], { label: string; color: string; bg: string }> = {
  Pending:  { label: 'Pending',  color: 'text-amber-700', bg: 'bg-amber-50' },
  Accepted: { label: 'Accepted', color: 'text-green-700', bg: 'bg-green-50' },
  Rejected: { label: 'Rejected', color: 'text-red-600',   bg: 'bg-red-50'   },
};

const CATEGORIES: ProduceCategory[] = ['Grain', 'Vegetable', 'Fruit', 'Pulse', 'Oilseed', 'Spice'];

// ── Offer form ────────────────────────────────────────────────────────────────

interface OfferForm {
  quantity: string;
  offeredPrice: string;
  deliveryLocation: string;
  message: string;
}

const EMPTY_OFFER: OfferForm = { quantity: '', offeredPrice: '', deliveryLocation: '', message: '' };

// ── Component ─────────────────────────────────────────────────────────────────

export default function SellerMarketplace() {
  const currentUser = getCurrentUser();
  const currentUserName = [currentUser?.firstName, currentUser?.lastName].filter(Boolean).join(' ') || currentUser?.email || 'Account';
  const [listings, setListings] = useState<ProduceListing[]>([]);
  const [listingsLoading, setListingsLoading] = useState(true);
  const [listingsError, setListingsError] = useState('');
  const [myOffers, setMyOffers]       = useState<SellerOffer[]>(sellerOffers);
  const [search, setSearch]           = useState('');
  const [catFilter, setCatFilter]     = useState<ProduceCategory | 'All'>('All');
  const [tab, setTab]                 = useState<'browse' | 'my-offers'>('browse');
  const [selectedListing, setSelectedListing] = useState<ProduceListing | null>(null);
  const [offerForm, setOfferForm]     = useState<OfferForm>(EMPTY_OFFER);
  const [offerErrors, setOfferErrors] = useState<Partial<OfferForm>>({});
  const [offerSent, setOfferSent]     = useState(false);
  const [semanticQuery, setSemanticQuery] = useState('');
  const [semanticCommodity, setSemanticCommodity] = useState('');
  const [semanticQuantity, setSemanticQuantity] = useState('');
  const [semanticUnit, setSemanticUnit] = useState('quintal');
  const [semanticBudget, setSemanticBudget] = useState('');
  const [semanticLocation, setSemanticLocation] = useState('');
  const [semanticGrade, setSemanticGrade] = useState('');
  const [semanticResults, setSemanticResults] = useState<SemanticSearchResponse | null>(null);
  const [semanticLoading, setSemanticLoading] = useState(false);
  const [semanticError, setSemanticError] = useState('');

  useEffect(() => {
    let active = true;
    getAvailableProduceListings()
      .then(({ content }) => {
        if (!active) return;
        setListings(content.map((item: ProduceListingRecord) => ({
          id: String(item.id),
          farmerId: String(item.farmerId),
          farmerName: item.farmerName,
          farmerLocation: item.location || item.farmerLocation || '',
          crop: item.crop,
          variety: item.variety || '',
          category: (item.category?.charAt(0) + item.category?.slice(1).toLowerCase()) as ProduceCategory,
          emoji: item.crop.toLowerCase().includes('maize') || item.crop.toLowerCase().includes('corn') ? '🌽'
            : item.category === 'GRAIN' ? '🌾' : item.category === 'VEGETABLE' ? '🥬'
            : item.category === 'FRUIT' ? '🍎' : item.category === 'PULSE' ? '🫘' : '🌱',
          quantityAvailable: item.quantityAvailable,
          unit: item.unit,
          askingPrice: item.askingPrice,
          harvestDate: item.harvestDate || '',
          availableFrom: item.availableFrom || '',
          description: item.description || '',
          quality: (item.quality?.replace('_', ' ').replace('GRADE', 'Grade') || 'Grade A') as ProduceListing['quality'],
          status: item.status === 'OFFER_RECEIVED' ? 'Offer Received' : item.status === 'SOLD' ? 'Sold' : item.status === 'EXPIRED' ? 'Expired' : 'Available',
          postedDate: item.createdAt || '',
          offersCount: item.offersCount || 0,
        })));
      })
      .catch((error) => {
        if (active) setListingsError(error instanceof Error ? error.message : 'Could not load live produce listings.');
      })
      .finally(() => { if (active) setListingsLoading(false); });

    getMyOffers().then(res => {
      if (res?.content && res.content.length > 0) {
        setMyOffers(res.content.map(o => ({
          id: `OFR-${o.id}`,
          listingId: String(o.listingId),
          crop: o.crop || 'Produce',
          farmerName: 'Verified Producer',
          farmerLocation: o.deliveryLocation || 'India',
          quantity: o.quantity,
          offeredPrice: o.offeredPrice,
          totalAmount: o.totalAmount,
          sellerName: currentUserName,
          sellerCompany: o.sellerCompany || currentUserName,
          deliveryLocation: o.deliveryLocation || '',
          message: o.message || '',
          status: o.status === 'ACCEPTED' ? 'Accepted' : o.status === 'REJECTED' ? 'Rejected' : 'Pending',
          offerDate: o.createdAt ? new Date(o.createdAt).toLocaleDateString() : 'Today',
        })));
      }
    }).catch(() => {});

    return () => { active = false; };
  }, []);

  const runSemanticSearch = async (event?: React.FormEvent) => {
    event?.preventDefault();
    if (!semanticQuery.trim()) { setSemanticError('Describe what produce you need.'); return; }
    setSemanticLoading(true); setSemanticError('');
    try {
      const queryMentionsOrganic = /\borganic\b/i.test(semanticQuery);
      const queryMentionsDeadline = /\b(by|before|asap|immediately|today|tomorrow|this week|next week)\b|\b20\d{2}-\d{2}-\d{2}\b/i.test(semanticQuery);
      const explicitRequirements = [
        semanticCommodity && `Commodity: ${semanticCommodity.trim()}.`,
        semanticQuantity && `Minimum quantity: ${semanticQuantity} ${semanticUnit}.`,
        semanticBudget && `Maximum price: ${semanticBudget} rupees per ${semanticUnit}.`,
        semanticLocation && `Preferred location: ${semanticLocation.trim()}.`,
        semanticGrade && `Required quality grade: ${semanticGrade.replace('_', ' ')}.`,
        !queryMentionsOrganic && 'Organic certification is not required.',
        !queryMentionsDeadline && 'No required-by date was specified.',
      ].filter(Boolean).join(' ');
      const result = await semanticSupplierSearch({
        // Include the form's explicit constraints for the local query interpreter.
        // Small local models can otherwise hallucinate filters from terse queries like "Maize".
        query: `${semanticQuery.trim()} ${explicitRequirements}`.trim(),
        ...(semanticCommodity && { commodity: semanticCommodity.trim() }),
        ...(semanticQuantity && { requiredQuantity: Number(semanticQuantity) }),
        ...(semanticQuantity && { unit: semanticUnit }),
        ...(semanticBudget && { maxBudgetPrice: Number(semanticBudget) }),
        ...(semanticLocation && { preferredLocation: semanticLocation.trim() }),
        ...(semanticGrade && { qualityGrade: semanticGrade }),
      });
      setSemanticResults(result);
    } catch (error) {
      setSemanticResults(null);
      setSemanticError(error instanceof Error ? error.message : 'Semantic search failed. Please try again.');
    } finally { setSemanticLoading(false); }
  };

  // ── Filter listings ─────────────────────────────────────────────────────────
  const filtered = listings.filter((l) => {
    const matchSearch = l.crop.toLowerCase().includes(search.toLowerCase())
      || l.farmerName.toLowerCase().includes(search.toLowerCase())
      || l.farmerLocation.toLowerCase().includes(search.toLowerCase());
    const matchCat = catFilter === 'All' || l.category === catFilter;
    return matchSearch && matchCat;
  });

  // ── Offer validation ────────────────────────────────────────────────────────
  const validateOffer = (): boolean => {
    const e: Partial<OfferForm> = {};
    if (!offerForm.quantity || isNaN(Number(offerForm.quantity)) || Number(offerForm.quantity) <= 0)
      e.quantity = 'Enter valid quantity';
    if (!offerForm.offeredPrice || isNaN(Number(offerForm.offeredPrice)) || Number(offerForm.offeredPrice) <= 0)
      e.offeredPrice = 'Enter valid price';
    if (!offerForm.deliveryLocation.trim())
      e.deliveryLocation = 'Enter delivery location';
    setOfferErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSendOffer = (e: React.FormEvent) => {
    e.preventDefault();
    if (!validateOffer() || !selectedListing) return;

    const newOffer: SellerOffer = {
      id: `OFR-2026-${String(Date.now()).slice(-4)}`,
      listingId: selectedListing.id,
      crop: `${selectedListing.crop} (${selectedListing.variety})`,
      farmerName: selectedListing.farmerName,
      farmerLocation: selectedListing.farmerLocation,
      quantity: Number(offerForm.quantity),
      offeredPrice: Number(offerForm.offeredPrice),
      totalAmount: Number(offerForm.quantity) * Number(offerForm.offeredPrice),
      sellerName: currentUserName,
      sellerCompany: currentUserName,
      deliveryLocation: offerForm.deliveryLocation,
      message: offerForm.message,
      status: 'Pending',
      offerDate: '06 Apr 2026',
    };

    createSellerOffer({
      listingId: Number(selectedListing.id),
      quantity: Number(offerForm.quantity),
      offeredPrice: Number(offerForm.offeredPrice),
      deliveryLocation: offerForm.deliveryLocation,
      message: offerForm.message,
    }).catch(err => console.warn('Offer backend call fallback:', err));

    setMyOffers((prev) => [newOffer, ...prev]);
    setOfferSent(true);
    setTimeout(() => {
      setOfferSent(false);
      setSelectedListing(null);
      setOfferForm(EMPTY_OFFER);
      setOfferErrors({});
      setTab('my-offers');
    }, 2000);
  };

  const offerField = (key: keyof OfferForm, value: string) =>
    setOfferForm((p) => ({ ...p, [key]: value }));

  const myPendingOffers  = myOffers.filter((o) => o.status === 'Pending').length;
  const myAcceptedOffers = myOffers.filter((o) => o.status === 'Accepted').length;

  return (
    <>
      <title>Seller Marketplace – KisanUnnati Nexus</title>
      <meta name="description" content="Browse farmer produce listings and send purchase offers on KisanUnnati Nexus." />

      <div className="min-h-screen bg-background">
        {/* ── Top Bar ── */}
        <header className="bg-card border-b border-border sticky top-0 z-40 shadow-sm">
          <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
            <div className="flex items-center gap-3">
              <a href="/" className="p-2 rounded-lg hover:bg-muted transition-colors" aria-label="Back">
                <ArrowLeft size={17} className="text-muted-foreground" />
              </a>
              <a href="/" className="flex items-center gap-1">
                <ShoppingBag size={20} style={{ color: '#1a5c2a' }} />
                <span className="font-bold text-base" style={{ color: '#1a5c2a' }}>KisanUnnati</span>
                <span className="font-bold text-base" style={{ color: '#c9a227' }}>Nexus</span>
              </a>
              <span className="hidden sm:block text-xs text-muted-foreground border-l border-border pl-3">Seller Marketplace</span>
            </div>
            <div className="flex items-center gap-2">
              <div className="relative">
                <button className="p-2 rounded-lg hover:bg-muted transition-colors" aria-label="Notifications">
                  <Bell size={18} className="text-muted-foreground" />
                  {myPendingOffers > 0 && (
                    <span className="absolute top-1 right-1 w-3.5 h-3.5 bg-blue-500 text-white text-[8px] font-bold rounded-full flex items-center justify-center">
                      {myPendingOffers}
                    </span>
                  )}
                </button>
              </div>
              <div className="flex items-center gap-2 pl-2 border-l border-border">
                <div className="w-8 h-8 rounded-full bg-amber-100 flex items-center justify-center">
                  <User size={15} style={{ color: '#c9a227' }} />
                </div>
                <span className="hidden sm:block text-sm font-medium">{currentUserName}</span>
              </div>
              <button type="button" onClick={() => { clearSession(); window.location.assign('/'); }} className="p-2 rounded-lg hover:bg-muted transition-colors" aria-label="Sign out">
                <LogOut size={17} className="text-muted-foreground" />
              </button>
            </div>
          </div>
        </header>

        <main className="max-w-6xl mx-auto px-4 sm:px-6 py-6">
          {/* ── Page Header ── */}
          <div className="mb-5">
            <h1 className="text-2xl font-bold text-foreground">Produce Marketplace</h1>
            <p className="text-sm text-muted-foreground mt-0.5">Browse fresh listings from farmers across India — send offers directly.</p>
          </div>

          {/* ── Stats ── */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 mb-5">
            {[
              { label: 'Total Listings',    value: listings.length,                                        Icon: Package,      color: '#1a5c2a', bg: '#dcfce7' },
              { label: 'Available Now',     value: listings.filter(l=>l.status==='Available').length,       Icon: CheckCircle2, color: '#1a5c2a', bg: '#dcfce7' },
              { label: 'My Offers Sent',    value: myOffers.length,                                        Icon: Send,         color: '#2563eb', bg: '#dbeafe' },
              { label: 'Offers Accepted',   value: myAcceptedOffers,                                       Icon: Star,         color: '#c9a227', bg: '#fef9c3' },
            ].map((s) => (
              <div key={s.label} className="bg-card rounded-xl p-4 border border-border">
                <div className="w-9 h-9 rounded-lg flex items-center justify-center mb-2" style={{ background: s.bg }}>
                  <s.Icon size={16} style={{ color: s.color }} />
                </div>
                <p className="text-xl font-bold text-foreground">{s.value}</p>
                <p className="text-xs text-muted-foreground">{s.label}</p>
              </div>
            ))}
          </div>

          {/* ── Tabs ── */}
          <div className="flex gap-1 bg-card rounded-xl p-1 border border-border mb-5 w-fit">
            {([['browse', 'Browse Listings'], ['my-offers', 'My Offers']] as const).map(([id, label]) => (
              <button
                key={id}
                onClick={() => setTab(id)}
                className={`px-4 py-2 rounded-lg text-sm font-semibold transition-all ${
                  tab === id ? 'bg-primary text-white shadow-sm' : 'text-muted-foreground hover:text-foreground hover:bg-muted/60'
                }`}
              >
                {label}
                {id === 'my-offers' && myOffers.length > 0 && (
                  <span className="ml-1.5 text-xs bg-white/20 px-1.5 py-0.5 rounded-full">{myOffers.length}</span>
                )}
              </button>
            ))}
          </div>

          {/* ── Browse Tab ── */}
          {tab === 'browse' && (
            <>
              {/* Search + Filter */}
              <div className="flex flex-col sm:flex-row gap-3 mb-5">
                <div className="relative flex-1">
                  <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground" />
                  <input
                    type="text"
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    placeholder="Search crop, farmer, location..."
                    className="w-full pl-9 pr-4 py-2.5 text-sm rounded-xl border border-border bg-card focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-colors"
                  />
                </div>
                <div className="flex items-center gap-2 overflow-x-auto pb-1">
                  <Filter size={14} className="text-muted-foreground shrink-0" />
                  {(['All', ...CATEGORIES] as const).map((c) => (
                    <button
                      key={c}
                      onClick={() => setCatFilter(c as ProduceCategory | 'All')}
                      className={`px-3 py-1.5 rounded-lg text-xs font-semibold whitespace-nowrap border transition-all ${
                        catFilter === c
                          ? 'border-primary bg-green-50 text-primary'
                          : 'border-border text-muted-foreground hover:border-primary/40'
                      }`}
                    >
                      {c}
                    </button>
                  ))}
                </div>
              </div>

              <form onSubmit={runSemanticSearch} className="mb-6 rounded-2xl border border-green-200 bg-green-50/60 p-4 sm:p-5">
                <div className="flex items-start gap-3 mb-3">
                  <span className="mt-0.5 rounded-lg bg-green-100 p-2 text-green-800"><Sparkles size={18} /></span>
                  <div><h2 className="font-semibold text-foreground">AI supplier discovery</h2>
                    <p className="text-xs text-muted-foreground">Describe your procurement need in plain language. Results use configured embeddings and pgvector.</p></div>
                </div>
                <textarea value={semanticQuery} onChange={(e) => setSemanticQuery(e.target.value)} rows={2}
                  placeholder="e.g. Need affordable organic rice, freshly harvested, in bulk near Delhi"
                  className="w-full rounded-xl border border-border bg-card px-3 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-primary/30" />
                <div className="mt-3 grid grid-cols-2 md:grid-cols-6 gap-2">
                  <input value={semanticCommodity} onChange={(e) => setSemanticCommodity(e.target.value)} placeholder="Commodity (optional)" aria-label="Commodity filter" className="rounded-lg border border-border bg-card px-3 py-2 text-sm" />
                  <input type="number" min="0.01" step="any" value={semanticQuantity} onChange={(e) => setSemanticQuantity(e.target.value)} placeholder="Minimum quantity" aria-label="Minimum quantity" className="rounded-lg border border-border bg-card px-3 py-2 text-sm" />
                  <select value={semanticUnit} onChange={(e) => setSemanticUnit(e.target.value)} aria-label="Quantity unit" className="rounded-lg border border-border bg-card px-3 py-2 text-sm"><option value="quintal">Quintals</option><option value="kg">Kilograms</option><option value="tonne">Tonnes</option></select>
                  <input type="number" min="0.01" step="any" value={semanticBudget} onChange={(e) => setSemanticBudget(e.target.value)} placeholder="Max ₹ per quintal" aria-label="Maximum price per quintal" className="rounded-lg border border-border bg-card px-3 py-2 text-sm" />
                  <select value={semanticGrade} onChange={(e) => setSemanticGrade(e.target.value)} aria-label="Minimum quality grade" className="rounded-lg border border-border bg-card px-3 py-2 text-sm">
                    <option value="">Any quality</option><option value="GRADE_A">Grade A</option><option value="GRADE_B">Grade B</option><option value="GRADE_C">Grade C</option>
                  </select>
                  <input value={semanticLocation} onChange={(e) => setSemanticLocation(e.target.value)} placeholder="Preferred location" aria-label="Preferred location" className="rounded-lg border border-border bg-card px-3 py-2 text-sm" />
                </div>
                <div className="mt-3 flex flex-wrap items-center gap-3">
                  <button type="submit" disabled={semanticLoading} className="inline-flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-semibold text-white disabled:opacity-60">
                    {semanticLoading ? <><Loader2 size={15} className="animate-spin" /> Finding suppliers…</> : <><Sparkles size={15} /> Find matching suppliers</>}
                  </button>
                  {semanticError && <p role="alert" className="text-sm text-red-700">{semanticError}</p>}
                </div>
                {semanticResults && <section aria-live="polite" className="mt-5 border-t border-green-200 pt-4">
                  <div className="mb-3 flex flex-wrap items-baseline justify-between gap-2">
                    <div><h3 className="font-semibold">{semanticResults.results.length ? `Recommended ${semanticResults.requirements.commodity} suppliers` : 'No eligible suppliers found'}</h3>
                      <p className="text-xs text-muted-foreground">{semanticResults.embeddingModel} · {semanticResults.embeddingDimensions} dimensions · {semanticResults.similarityMetric}</p></div>
                    <p className="text-xs text-muted-foreground">Scores rank fit; they are not success probabilities.</p>
                  </div>
                  <div className="grid gap-3 md:grid-cols-2">
                    {semanticResults.results.map((match, index) => <article key={match.listingId} className="rounded-xl border border-border bg-card p-4">
                      <div className="flex items-start justify-between gap-3"><div><p className="text-xs font-semibold text-green-800">#{index + 1} recommendation</p><h4 className="font-bold">{match.crop}{match.variety ? ` · ${match.variety}` : ''}</h4><p className="text-xs text-muted-foreground">{match.farmerName} · {match.location || 'Location not listed'}</p></div>
                        <span className="rounded-lg bg-green-100 px-2 py-1 text-sm font-bold text-green-900">{match.matchScore.toFixed(1)} fit</span></div>
                      <div className="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-sm"><span>₹{match.askingPrice}/{match.unit}</span><span>{match.quantityAvailable} {match.unit} available</span><span>{match.quality?.replace('_', ' ')}</span><span>{(match.semanticSimilarity * 100).toFixed(1)}% cosine similarity</span>{match.certifiedOrganic && <span className="font-semibold text-green-800">Certified organic</span>}</div>
                      {match.description && <p className="mt-2 text-xs text-muted-foreground">{match.description}</p>}
                      <ul className="mt-3 space-y-1 text-xs text-muted-foreground">{match.reasons.map((reason) => <li key={reason}>• {reason}</li>)}</ul>
                    </article>)}
                  </div>
                </section>}
              </form>

              {/* Listings grid */}
              {listingsLoading ? (
                <div className="text-center py-16 bg-card rounded-2xl border border-border"><Loader2 size={28} className="mx-auto animate-spin text-primary mb-3" /><p className="text-sm text-muted-foreground">Loading live farmer listings…</p></div>
              ) : listingsError ? (
                <div role="alert" className="text-center py-10 bg-card rounded-2xl border border-red-200 text-sm text-red-700">Could not load live listings: {listingsError}</div>
              ) : filtered.length === 0 ? (
                <div className="text-center py-16 bg-card rounded-2xl border border-dashed border-border">
                  <Package size={36} className="mx-auto text-muted-foreground opacity-30 mb-3" />
                  <p className="text-sm font-semibold text-muted-foreground">No live listings found</p>
                  <p className="mt-1 text-xs text-muted-foreground">Marketplace cards now show farmer listings saved in the database. Post an available maize listing from a Farmer account; semantic search can only match published, in-date listings with an embedding.</p>
                </div>
              ) : (
                <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
                  {filtered.map((listing, i) => {
                    const cfg = STATUS_CFG[listing.status];
                    const isSold = listing.status === 'Sold';
                    return (
                      <motion.div
                        key={listing.id}
                        initial={{ opacity: 0, y: 14 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: i * 0.04, duration: 0.25 }}
                        className={`bg-card rounded-2xl border border-border overflow-hidden transition-shadow ${isSold ? 'opacity-60' : 'hover:shadow-md'}`}
                      >
                        <div className="p-4 pb-3">
                          <div className="flex items-start justify-between mb-3">
                            <div className="flex items-center gap-2">
                              <span className="text-3xl" role="img" aria-label={listing.crop}>{listing.emoji}</span>
                              <div>
                                <p className="text-sm font-bold text-foreground">{listing.crop}</p>
                                <p className="text-xs text-muted-foreground">{listing.variety}</p>
                              </div>
                            </div>
                            <span className={`text-xs font-semibold px-2 py-0.5 rounded-full border ${cfg.bg} ${cfg.color} ${cfg.border}`}>
                              {cfg.label}
                            </span>
                          </div>

                          <div className="flex items-end justify-between mb-3">
                            <div>
                              <p className="text-2xl font-bold" style={{ color: '#1a5c2a' }}>₹{listing.askingPrice.toLocaleString('en-IN')}</p>
                              <p className="text-xs text-muted-foreground">per {listing.unit}</p>
                            </div>
                            <div className="text-right">
                              <p className="text-lg font-bold text-foreground">{listing.quantityAvailable}</p>
                              <p className="text-xs text-muted-foreground">{listing.unit}s</p>
                            </div>
                          </div>

                          <div className="flex items-center gap-2 flex-wrap mb-3">
                            <span className="text-xs font-semibold px-2 py-0.5 rounded-full bg-amber-50 text-amber-700 border border-amber-200">
                              {listing.quality}
                            </span>
                            <span className="text-xs font-semibold px-2 py-0.5 rounded-full bg-muted text-muted-foreground">
                              {listing.category}
                            </span>
                          </div>

                          <p className="text-xs text-muted-foreground line-clamp-2 mb-3">{listing.description}</p>
                        </div>

                        <div className="px-4 py-2 border-t border-border bg-muted/30 space-y-1">
                          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
                            <User size={11} />
                            <span className="font-medium text-foreground">{listing.farmerName}</span>
                          </div>
                          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
                            <MapPin size={11} />
                            <span>{listing.farmerLocation}</span>
                          </div>
                          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
                            <Calendar size={11} />
                            <span>Available from {listing.availableFrom}</span>
                          </div>
                        </div>

                        <div className="px-4 py-3">
                          <motion.button
                            whileHover={!isSold ? { scale: 1.02 } : {}}
                            whileTap={!isSold ? { scale: 0.98 } : {}}
                            onClick={() => !isSold && setSelectedListing(listing)}
                            disabled={isSold}
                            className={`w-full py-2 rounded-xl text-sm font-bold transition-all flex items-center justify-center gap-2 ${
                              isSold
                                ? 'bg-muted text-muted-foreground cursor-not-allowed'
                                : 'text-white shadow-sm hover:shadow-md'
                            }`}
                            style={!isSold ? { background: 'linear-gradient(135deg,#1a5c2a,#2d7a3e)' } : {}}
                          >
                            <Send size={13} />
                            {isSold ? 'Already Sold' : 'Send Offer'}
                          </motion.button>
                        </div>
                      </motion.div>
                    );
                  })}
                </div>
              )}
            </>
          )}

          {/* ── My Offers Tab ── */}
          {tab === 'my-offers' && (
            <div className="space-y-3">
              {myOffers.length === 0 ? (
                <div className="text-center py-16 bg-card rounded-2xl border border-dashed border-border">
                  <Send size={36} className="mx-auto text-muted-foreground opacity-30 mb-3" />
                  <p className="text-sm font-semibold text-muted-foreground">No offers sent yet</p>
                  <p className="text-xs text-muted-foreground mt-1">Browse listings and send your first offer.</p>
                </div>
              ) : (
                myOffers.map((offer, i) => {
                  const cfg = OFFER_STATUS_CFG[offer.status];
                  return (
                    <motion.div
                      key={offer.id}
                      initial={{ opacity: 0, x: -12 }}
                      animate={{ opacity: 1, x: 0 }}
                      transition={{ delay: i * 0.05 }}
                      className="bg-card rounded-2xl border border-border p-4 hover:shadow-sm transition-shadow"
                    >
                      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                        <div className="flex items-start gap-3">
                          <div className="w-10 h-10 rounded-xl bg-green-50 flex items-center justify-center shrink-0">
                            <ShoppingBag size={17} style={{ color: '#1a5c2a' }} />
                          </div>
                          <div>
                            <div className="flex items-center gap-2 flex-wrap">
                              <span className="text-sm font-bold text-foreground">{offer.crop}</span>
                              <span className={`text-xs font-semibold px-2 py-0.5 rounded-full ${cfg.bg} ${cfg.color}`}>
                                {cfg.label}
                              </span>
                            </div>
                            <p className="text-xs text-muted-foreground mt-0.5">
                              From: {offer.farmerName} · {offer.farmerLocation}
                            </p>
                            <p className="text-xs text-muted-foreground">
                              Deliver to: {offer.deliveryLocation}
                            </p>
                          </div>
                        </div>
                        <div className="text-right shrink-0">
                          <p className="text-base font-bold" style={{ color: '#1a5c2a' }}>
                            ₹{offer.totalAmount.toLocaleString('en-IN')}
                          </p>
                          <p className="text-xs text-muted-foreground">
                            {offer.quantity} qtl × ₹{offer.offeredPrice}/qtl
                          </p>
                          <p className="text-xs text-muted-foreground">{offer.offerDate}</p>
                        </div>
                      </div>
                      {offer.message && (
                        <div className="mt-3 p-2.5 rounded-lg bg-muted/50 border border-border">
                          <p className="text-xs text-muted-foreground italic">"{offer.message}"</p>
                        </div>
                      )}
                    </motion.div>
                  );
                })
              )}
            </div>
          )}
        </main>

        {/* ── Send Offer Modal ── */}
        <AnimatePresence>
          {selectedListing && (
            <>
              <motion.div
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                exit={{ opacity: 0 }}
                className="fixed inset-0 bg-black/60 backdrop-blur-sm z-50"
                onClick={() => !offerSent && setSelectedListing(null)}
              />
              <motion.div
                initial={{ opacity: 0, y: 60, scale: 0.97 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{ opacity: 0, y: 60, scale: 0.97 }}
                transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
                className="fixed inset-x-0 bottom-0 sm:inset-auto sm:top-1/2 sm:left-1/2 sm:-translate-x-1/2 sm:-translate-y-1/2 sm:max-w-lg w-full z-50 max-h-[90vh] overflow-y-auto"
              >
                <div className="bg-card rounded-t-3xl sm:rounded-2xl shadow-2xl border border-border">
                  <div className="h-1 w-full rounded-t-3xl sm:rounded-t-2xl" style={{ background: 'linear-gradient(90deg,#1a5c2a,#c9a227,#1a5c2a)' }} />

                  <div className="p-6">
                    {/* Header */}
                    <div className="flex items-start justify-between mb-4">
                      <div>
                        <h2 className="text-lg font-bold text-foreground">Send Purchase Offer</h2>
                        <p className="text-xs text-muted-foreground">Your offer goes directly to the farmer</p>
                      </div>
                      <button
                        onClick={() => setSelectedListing(null)}
                        className="p-2 rounded-xl hover:bg-muted transition-colors"
                        aria-label="Close"
                      >
                        <X size={16} className="text-muted-foreground" />
                      </button>
                    </div>

                    {/* Listing summary */}
                    <div className="flex items-center gap-3 p-3 rounded-xl bg-muted/50 border border-border mb-4">
                      <span className="text-2xl">{selectedListing.emoji}</span>
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-bold text-foreground">{selectedListing.crop} — {selectedListing.variety}</p>
                        <p className="text-xs text-muted-foreground">{selectedListing.farmerName} · {selectedListing.farmerLocation}</p>
                      </div>
                      <div className="text-right shrink-0">
                        <p className="text-sm font-bold" style={{ color: '#1a5c2a' }}>₹{selectedListing.askingPrice.toLocaleString('en-IN')}</p>
                        <p className="text-xs text-muted-foreground">asking/qtl</p>
                      </div>
                    </div>

                    {/* Success */}
                    <AnimatePresence>
                      {offerSent && (
                        <motion.div
                          initial={{ opacity: 0, scale: 0.9 }}
                          animate={{ opacity: 1, scale: 1 }}
                          className="flex flex-col items-center py-8 gap-3"
                        >
                          <div className="w-16 h-16 rounded-full bg-green-100 flex items-center justify-center">
                            <CheckCircle2 size={32} className="text-green-600" />
                          </div>
                          <p className="text-base font-bold text-green-700">Offer Sent!</p>
                          <p className="text-sm text-muted-foreground text-center">
                            The farmer will review your offer and respond shortly.
                          </p>
                        </motion.div>
                      )}
                    </AnimatePresence>

                    {!offerSent && (
                      <form onSubmit={handleSendOffer} className="space-y-4" noValidate>
                        {/* Qty + Price */}
                        <div className="grid grid-cols-2 gap-3">
                          <div>
                            <label className="block text-xs font-semibold text-foreground mb-1">Quantity (Quintals) *</label>
                            <input
                              type="number"
                              min="1"
                              max={selectedListing.quantityAvailable}
                              value={offerForm.quantity}
                              onChange={(e) => offerField('quantity', e.target.value)}
                              placeholder={`Max ${selectedListing.quantityAvailable}`}
                              className="w-full px-3 py-2 text-sm rounded-lg border border-border bg-background focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-colors"
                            />
                            {offerErrors.quantity && <p className="text-xs text-red-500 mt-0.5">{offerErrors.quantity}</p>}
                          </div>
                          <div>
                            <label className="block text-xs font-semibold text-foreground mb-1">Your Price (₹/Quintal) *</label>
                            <input
                              type="number"
                              min="1"
                              value={offerForm.offeredPrice}
                              onChange={(e) => offerField('offeredPrice', e.target.value)}
                              placeholder={`Asking: ₹${selectedListing.askingPrice}`}
                              className="w-full px-3 py-2 text-sm rounded-lg border border-border bg-background focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-colors"
                            />
                            {offerErrors.offeredPrice && <p className="text-xs text-red-500 mt-0.5">{offerErrors.offeredPrice}</p>}
                          </div>
                        </div>

                        {/* Total */}
                        {offerForm.quantity && offerForm.offeredPrice && (
                          <div className="flex items-center justify-between p-3 rounded-xl bg-green-50 border border-green-200">
                            <span className="text-xs font-semibold text-green-700">Total Offer Value</span>
                            <span className="text-base font-bold" style={{ color: '#1a5c2a' }}>
                              ₹{(Number(offerForm.quantity) * Number(offerForm.offeredPrice)).toLocaleString('en-IN')}
                            </span>
                          </div>
                        )}

                        {/* Delivery location */}
                        <div>
                          <label className="block text-xs font-semibold text-foreground mb-1">
                            <MapPin size={11} className="inline mr-1" />Delivery Location *
                          </label>
                          <input
                            type="text"
                            value={offerForm.deliveryLocation}
                            onChange={(e) => offerField('deliveryLocation', e.target.value)}
                            placeholder="e.g. Azadpur Mandi, Delhi"
                            className="w-full px-3 py-2 text-sm rounded-lg border border-border bg-background focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-colors"
                          />
                          {offerErrors.deliveryLocation && <p className="text-xs text-red-500 mt-0.5">{offerErrors.deliveryLocation}</p>}
                        </div>

                        {/* Message */}
                        <div>
                          <label className="block text-xs font-semibold text-foreground mb-1">Message to Farmer (optional)</label>
                          <textarea
                            rows={3}
                            value={offerForm.message}
                            onChange={(e) => offerField('message', e.target.value)}
                            placeholder="Introduce yourself, payment terms, special requirements..."
                            className="w-full px-3 py-2 text-sm rounded-lg border border-border bg-background focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-colors resize-none"
                          />
                        </div>

                        <div className="flex gap-3 pt-1">
                          <button
                            type="button"
                            onClick={() => setSelectedListing(null)}
                            className="flex-1 py-2.5 rounded-xl border border-border text-sm font-semibold text-muted-foreground hover:bg-muted transition-colors"
                          >
                            Cancel
                          </button>
                          <motion.button
                            type="submit"
                            whileHover={{ scale: 1.02 }}
                            whileTap={{ scale: 0.98 }}
                            className="flex-1 py-2.5 rounded-xl text-sm font-bold text-white shadow-md flex items-center justify-center gap-2"
                            style={{ background: 'linear-gradient(135deg,#1a5c2a,#2d7a3e)' }}
                          >
                            <Send size={14} />
                            Send Offer
                          </motion.button>
                        </div>
                      </form>
                    )}
                  </div>
                </div>
              </motion.div>
            </>
          )}
        </AnimatePresence>
      </div>
    </>
  );
}
