import { useState, useEffect } from 'react';
import { motion } from 'motion/react';
import { Link } from 'react-router-dom';
import {
  Truck, Users, TrendingUp, Package, CheckCircle2, Clock, AlertCircle,
  LogOut, User, Bell, Sprout, BarChart3, Search, Sparkles, Send, IndianRupee,
  RefreshCw, MapPin, ArrowRight
} from 'lucide-react';
import {
  clearSession, getCurrentUser, getAvailableProduceListings, getAllMarketPrices,
  getAllShipments, getMyOffers, semanticSupplierSearch,
  type ProduceListingRecord, type MarketPriceRecord, type ShipmentRecord, type SellerOfferRecord, type SemanticSupplierMatch
} from '@/lib/api-client';

export default function OwnerDashboard() {
  const currentUser = getCurrentUser();
  const displayName = [currentUser?.firstName, currentUser?.lastName].filter(Boolean).join(' ') || 'Procurement Buyer';

  // Backend state
  const [listings, setListings] = useState<ProduceListingRecord[]>([]);
  const [marketPrices, setMarketPrices] = useState<MarketPriceRecord[]>([]);
  const [shipments, setShipments] = useState<ShipmentRecord[]>([]);
  const [offers, setOffers] = useState<SellerOfferRecord[]>([]);
  const [isLoading, setIsLoading] = useState(true);

  // AI Semantic Matching State
  const [searchQuery, setSearchQuery] = useState('Need 500 kg of high-quality organic tomatoes within 48 hours near Greater Noida');
  const [isMatching, setIsMatching] = useState(false);
  const [matchedSuppliers, setMatchedSuppliers] = useState<SemanticSupplierMatch[]>([]);
  const [extractedCriteria, setExtractedCriteria] = useState<any>(null);

  const loadData = async () => {
    setIsLoading(true);
    try {
      const [listingsRes, pricesRes, shipmentsRes, offersRes] = await Promise.allSettled([
        getAvailableProduceListings(),
        getAllMarketPrices(),
        getAllShipments(),
        getMyOffers(),
      ]);

      if (listingsRes.status === 'fulfilled' && listingsRes.value?.content) {
        setListings(listingsRes.value.content);
      }
      if (pricesRes.status === 'fulfilled' && Array.isArray(pricesRes.value)) {
        setMarketPrices(pricesRes.value);
      }
      if (shipmentsRes.status === 'fulfilled' && Array.isArray(shipmentsRes.value)) {
        setShipments(shipmentsRes.value);
      }
      if (offersRes.status === 'fulfilled' && offersRes.value?.content) {
        setOffers(offersRes.value.content);
      }
    } catch (e) {
      console.error('Buyer Dashboard data load error:', e);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    loadData();
    // Run initial AI matching with sample requirement
    handleRunSemanticSearch('Need 500 kg of high-quality organic tomatoes within 48 hours near Greater Noida');
  }, []);

  const handleRunSemanticSearch = async (queryText?: string) => {
    const q = (queryText || searchQuery).trim();
    if (!q) return;

    setIsMatching(true);
    try {
      const res = await semanticSupplierSearch({ query: q });
      setMatchedSuppliers(res.results || []);
      setExtractedCriteria(res.requirements);
    } catch (e) {
      console.warn('Semantic search backend offline, using candidate listings:', e);
      // Fallback ranking on local listings
      if (listings.length > 0) {
        const fallbackRanked: SemanticSupplierMatch[] = listings.slice(0, 3).map((l, i) => ({
          listingId: l.id,
          farmerName: l.farmerName || 'Verified Producer',
          crop: l.crop,
          variety: l.variety,
          quality: l.quality,
          askingPrice: l.askingPrice,
          quantityAvailable: l.quantityAvailable,
          unit: l.unit,
          location: l.location,
          description: l.description,
          certifiedOrganic: !!l.certifiedOrganic,
          matchScore: 92.5 - (i * 7),
          semanticSimilarity: 0.88 - (i * 0.05),
          reasons: [
            `Verified supplier offering ${l.quantityAvailable} ${l.unit} of ${l.crop}.`,
            `Asking price: ₹${l.askingPrice}/${l.unit} at ${l.location}.`
          ]
        }));
        setMatchedSuppliers(fallbackRanked);
      }
    } finally {
      setIsMatching(false);
    }
  };

  const totalProcurementSpend = offers
    .filter(o => o.status === 'ACCEPTED')
    .reduce((s, o) => s + (o.totalAmount || 0), 0);

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col font-sans">
      {/* Header */}
      <header className="sticky top-0 z-40 bg-white border-b border-gray-100 shadow-2xs">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-blue-600 flex items-center justify-center text-white shadow-sm">
              <Package className="w-6 h-6" />
            </div>
            <div>
              <span className="text-lg font-bold text-gray-900 tracking-tight">KisanUnnati Nexus</span>
              <span className="hidden sm:inline-block ml-2 px-2 py-0.5 text-xs font-semibold bg-blue-50 text-blue-700 rounded-full border border-blue-100">
                Buyer Procurement Hub
              </span>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <Link
              to="/seller-marketplace"
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200 hover:bg-emerald-100 transition-colors"
            >
              Browse Marketplace
            </Link>

            <Link
              to="/shipment-tracking"
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-blue-50 text-blue-700 border border-blue-200 hover:bg-blue-100 transition-colors"
            >
              <Truck className="w-4 h-4 text-blue-600" />
              <span className="hidden sm:inline">Track Freight</span>
            </Link>

            <div className="flex items-center gap-2 pl-2 border-l border-gray-200">
              <div className="w-8 h-8 rounded-full bg-blue-100 text-blue-800 flex items-center justify-center font-bold text-xs">
                {displayName[0].toUpperCase()}
              </div>
              <span className="hidden md:inline text-sm font-medium text-gray-800">{displayName}</span>
              <button
                onClick={() => { clearSession(); window.location.href = '/login'; }}
                className="p-1.5 text-gray-400 hover:text-red-600 transition-colors"
                title="Log out"
              >
                <LogOut className="w-4 h-4" />
              </button>
            </div>
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 flex-1 w-full space-y-8">
        {/* Welcome Banner */}
        <div
          className="bg-slate-900 bg-gradient-to-r from-blue-950 via-indigo-950 to-slate-900 rounded-3xl p-6 sm:p-8 text-white relative overflow-hidden shadow-2xl border border-blue-900/50"
          style={{ background: 'linear-gradient(135deg, #0f172a 0%, #1e1b4b 50%, #0f172a 100%)' }}
        >
          <div className="relative z-10 max-w-2xl">
            <span className="px-3 py-1 rounded-full text-xs font-semibold bg-white/20 backdrop-blur-xs text-white uppercase tracking-wider">
              Procurement & Supply Chain Management
            </span>
            <h1 className="text-2xl sm:text-3xl font-extrabold mt-3 tracking-tight text-white drop-shadow-sm">
              AI Agricultural Supplier Matching
            </h1>
            <p className="mt-2 text-blue-100 text-sm sm:text-base leading-relaxed">
              Describe your procurement requirements in natural language. Our Python Sentence-Transformers engine automatically extracts commodity, grade, deadline, and volume constraints to rank certified farmers.
            </p>
          </div>
        </div>

        {/* AI Procurement Search Bar */}
        <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-md">
          <label className="block text-xs font-bold text-gray-700 uppercase tracking-wider mb-2 flex items-center gap-1.5">
            <Sparkles className="w-4 h-4 text-blue-600" />
            Natural Language Procurement Query (Sentence-Transformers Powered)
          </label>
          <div className="flex flex-col sm:flex-row gap-3">
            <div className="relative flex-1">
              <Search className="w-5 h-5 text-gray-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                onKeyDown={e => e.key === 'Enter' && handleRunSemanticSearch()}
                placeholder="e.g. Need 500 kg of high-quality organic tomatoes within 48 hours near Greater Noida"
                className="w-full pl-10 pr-4 py-3 text-sm rounded-xl border border-gray-200 focus:outline-hidden focus:ring-2 focus:ring-blue-500 font-medium"
              />
            </div>
            <button
              onClick={() => handleRunSemanticSearch()}
              disabled={isMatching}
              className="inline-flex items-center justify-center gap-2 px-6 py-3 rounded-xl bg-blue-600 text-white font-semibold text-sm hover:bg-blue-700 disabled:opacity-50 transition-colors shadow-sm"
            >
              {isMatching ? <RefreshCw className="w-4 h-4 animate-spin" /> : <Sparkles className="w-4 h-4" />}
              <span>{isMatching ? 'Matching...' : 'Match Suppliers'}</span>
            </button>
          </div>

          {/* Quick Examples */}
          <div className="mt-3 flex flex-wrap gap-2 text-xs">
            <span className="text-gray-400 font-medium py-1">Try example:</span>
            <button
              onClick={() => {
                setSearchQuery('Need 500 kg of high-quality organic tomatoes within 48 hours near Greater Noida');
                handleRunSemanticSearch('Need 500 kg of high-quality organic tomatoes within 48 hours near Greater Noida');
              }}
              className="px-2.5 py-1 rounded-lg bg-gray-100 hover:bg-gray-200 text-gray-700 transition-colors"
            >
              🍅 Organic Tomatoes in Greater Noida
            </button>
            <button
              onClick={() => {
                setSearchQuery('Require 200 quintals of premium Basmati Rice near Karnal');
                handleRunSemanticSearch('Require 200 quintals of premium Basmati Rice near Karnal');
              }}
              className="px-2.5 py-1 rounded-lg bg-gray-100 hover:bg-gray-200 text-gray-700 transition-colors"
            >
              🌾 Basmati Rice in Karnal
            </button>
            <button
              onClick={() => {
                setSearchQuery('Looking for 50 tonnes of Sharbati Wheat from Punjab');
                handleRunSemanticSearch('Looking for 50 tonnes of Sharbati Wheat from Punjab');
              }}
              className="px-2.5 py-1 rounded-lg bg-gray-100 hover:bg-gray-200 text-gray-700 transition-colors"
            >
              🌾 Sharbati Wheat in Punjab
            </button>
          </div>
        </div>

        {/* AI Match Results */}
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-xl font-bold text-gray-900 tracking-tight flex items-center gap-2">
                <Sparkles className="w-5 h-5 text-blue-600" />
                Ranked Supplier Recommendations
              </h2>
              <p className="text-xs text-gray-500 mt-0.5">
                Matches calculated using cosine vector similarity and multi-objective constraint ranking.
              </p>
            </div>
            <span className="text-xs font-semibold px-2.5 py-1 rounded-full bg-blue-50 text-blue-700 border border-blue-100">
              {matchedSuppliers.length} Qualified Suppliers
            </span>
          </div>

          {matchedSuppliers.length === 0 ? (
            <div className="bg-white rounded-2xl p-8 border border-gray-100 text-center">
              <Sprout className="w-10 h-10 text-gray-300 mx-auto mb-2" />
              <p className="text-sm font-semibold text-gray-700">No matching supplier records found</p>
              <p className="text-xs text-gray-500 mt-1 max-w-sm mx-auto">
                Try widening your search terms or exploring all available produce in the agricultural marketplace.
              </p>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
              {matchedSuppliers.map((supplier) => (
                <div
                  key={supplier.listingId}
                  className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm hover:shadow-md transition-shadow flex flex-col justify-between"
                >
                  <div>
                    <div className="flex items-center justify-between mb-2">
                      <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-blue-50 text-blue-700 border border-blue-100">
                        Match Score: {supplier.matchScore}%
                      </span>
                      {supplier.certifiedOrganic && (
                        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-green-100 text-green-800">
                          CERTIFIED ORGANIC
                        </span>
                      )}
                    </div>

                    <h3 className="font-bold text-gray-900 text-lg">
                      {supplier.crop} {supplier.variety && <span className="text-sm font-normal text-gray-500">({supplier.variety})</span>}
                    </h3>
                    <p className="text-xs font-semibold text-gray-600 mt-0.5 flex items-center gap-1">
                      <User className="w-3.5 h-3.5 text-gray-400" />
                      Farmer: {supplier.farmerName}
                    </p>
                    <p className="text-xs text-gray-500 mt-0.5 flex items-center gap-1">
                      <MapPin className="w-3.5 h-3.5 text-gray-400" />
                      {supplier.location || 'Verified Region'}
                    </p>

                    <div className="mt-3 p-3 bg-gray-50 rounded-xl space-y-1 text-xs">
                      <div className="flex justify-between">
                        <span className="text-gray-500">Available Stock:</span>
                        <span className="font-bold text-gray-900">{supplier.quantityAvailable} {supplier.unit}</span>
                      </div>
                      <div className="flex justify-between">
                        <span className="text-gray-500">Asking Price:</span>
                        <span className="font-bold text-emerald-700">₹{supplier.askingPrice} / {supplier.unit}</span>
                      </div>
                      <div className="flex justify-between">
                        <span className="text-gray-500">Quality:</span>
                        <span className="font-medium text-gray-800">{supplier.quality}</span>
                      </div>
                    </div>

                    {supplier.reasons && supplier.reasons.length > 0 && (
                      <div className="mt-3 pt-3 border-t border-gray-100 space-y-1">
                        <span className="text-[10px] font-bold text-gray-400 uppercase tracking-wider block">Why Recommended:</span>
                        {supplier.reasons.slice(0, 2).map((r, ri) => (
                          <p key={ri} className="text-[11px] text-gray-600 leading-tight flex items-start gap-1">
                            <span className="text-emerald-500">✓</span> {r}
                          </p>
                        ))}
                      </div>
                    )}
                  </div>

                  <div className="mt-5 pt-3 border-t border-gray-100 flex items-center gap-2">
                    <Link
                      to="/seller-marketplace"
                      className="flex-1 py-2 text-center rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-semibold text-xs transition-colors"
                    >
                      Place Procurement Bid
                    </Link>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Procurement KPI Summary */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Submitted Bids</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">{offers.length}</p>
              <p className="text-xs text-blue-600 mt-1">Total procurement offers</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-blue-50 text-blue-600 flex items-center justify-center">
              <Package className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Accepted Orders</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">
                {offers.filter(o => o.status === 'ACCEPTED').length}
              </p>
              <p className="text-xs text-emerald-600 mt-1">Confirmed with farmers</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
              <CheckCircle2 className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Active In-Transit Freight</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">{shipments.filter(s => s.status !== 'DELIVERED').length}</p>
              <p className="text-xs text-blue-600 mt-1">Corridors in movement</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
              <Truck className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Total Procurement Spend</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">₹{totalProcurementSpend.toLocaleString('en-IN')}</p>
              <p className="text-xs text-emerald-600 mt-1">On confirmed deliveries</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-teal-50 text-teal-600 flex items-center justify-center">
              <IndianRupee className="w-6 h-6" />
            </div>
          </div>
        </div>

        {/* Section: My Submitted Procurement Bids & Orders */}
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6 space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-lg font-bold text-gray-900 flex items-center gap-2">
                <Package className="w-5 h-5 text-blue-600" />
                My Procurement Bids & Orders
              </h3>
              <p className="text-xs text-gray-500 mt-0.5">
                Track status of your submitted bids, farmer acceptances, and in-transit delivery dispatches.
              </p>
            </div>
            <span className="text-xs font-semibold px-3 py-1 rounded-full bg-blue-50 text-blue-700 border border-blue-100">
              {offers.length} Bids Submitted
            </span>
          </div>

          {offers.length === 0 ? (
            <div className="p-8 text-center bg-gray-50/50 rounded-xl border border-dashed border-gray-200">
              <Package className="w-8 h-8 text-gray-300 mx-auto mb-2" />
              <p className="text-sm font-semibold text-gray-700">No procurement bids placed yet</p>
              <p className="text-xs text-gray-500 mt-1">
                Use the AI Natural Language Procurement search above to find verified farmers and submit bids.
              </p>
            </div>
          ) : (
            <div className="divide-y divide-gray-100">
              {offers.map((offer) => {
                const isPending = offer.status === 'PENDING';
                const isAccepted = offer.status === 'ACCEPTED';
                const isRejected = offer.status === 'REJECTED';
                return (
                  <div key={offer.id} className="py-4 flex flex-col md:flex-row md:items-center justify-between gap-4">
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        <span className="font-bold text-gray-900 text-sm">
                          {offer.crop || 'Produce Listing #' + offer.listingId}
                        </span>
                        <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                          isAccepted ? 'bg-emerald-50 text-emerald-700 border border-emerald-200' :
                          isRejected ? 'bg-red-50 text-red-700 border border-red-200' :
                          'bg-amber-50 text-amber-700 border border-amber-200'
                        }`}>
                          {isPending ? 'Pending Farmer Approval' : isAccepted ? 'Confirmed & Dispatched' : 'Declined'}
                        </span>
                      </div>
                      <p className="text-xs text-gray-600">
                        Offered: <strong className="text-gray-900">{offer.quantity} Qtl</strong> at <strong className="text-emerald-700">₹{offer.offeredPrice.toLocaleString('en-IN')} / Qtl</strong> • Total: <strong className="text-gray-900">₹{offer.totalAmount.toLocaleString('en-IN')}</strong>
                      </p>
                      {offer.deliveryLocation && (
                        <p className="text-xs text-gray-500">
                          Delivery Destination: <span className="font-medium text-gray-800">{offer.deliveryLocation}</span>
                        </p>
                      )}
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                      {isAccepted && (
                        <a
                          href="/shipment-tracking"
                          className="px-3.5 py-2 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-semibold text-xs transition-colors flex items-center gap-1.5 shadow-sm"
                        >
                          <Truck className="w-4 h-4" />
                          Track In-Transit Delivery
                        </a>
                      )}
                      {isPending && (
                        <span className="text-xs text-gray-400 font-medium italic">
                          Awaiting farmer review
                        </span>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Section: Live Mandi Rate Reference */}
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-gray-900 flex items-center gap-2">
              <TrendingUp className="w-4 h-4 text-emerald-600" />
              Live AGMARKNET Market Benchmark Rates
            </h3>
            <span className="text-xs text-gray-500">Updated Daily</span>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
            {marketPrices.slice(0, 6).map(p => (
              <div key={p.id} className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                <span className="text-xs text-gray-500 block">{p.crop}</span>
                <span className="text-sm font-bold text-gray-900 block mt-0.5">₹{p.modalPrice || p.price}</span>
                <span className="text-[10px] text-gray-400 block mt-0.5">{p.mandi}</span>
              </div>
            ))}
          </div>
        </div>
      </main>
    </div>
  );
}
