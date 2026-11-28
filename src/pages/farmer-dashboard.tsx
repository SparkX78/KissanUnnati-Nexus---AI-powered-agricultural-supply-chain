import { useState, useRef, useEffect } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import {
  TrendingUp, Truck, History, Bell, Mic, ChevronRight,
  ArrowUpRight, ArrowDownRight, CheckCircle2, Clock, AlertCircle,
  Sprout, LogOut, User, IndianRupee, Plus, RefreshCw, PackageCheck, Check, X,
  LineChart
} from 'lucide-react';
import VoiceAssistant from '@/components/VoiceAssistant';
import PriceForecastingEngine from '@/components/PriceForecastingEngine';
import {
  clearSession, getCurrentUser, getMyProduceListings, getAllMarketPrices,
  getAllShipments, getMyNotifications, markNotificationRead, getFarmerIncomingOffers,
  acceptOffer, rejectOffer,
  type ProduceListingRecord, type MarketPriceRecord, type ShipmentRecord, type NotificationItem,
  type SellerOfferRecord
} from '@/lib/api-client';

export default function FarmerDashboard() {
  const currentUser = getCurrentUser();
  const displayName = [currentUser?.firstName, currentUser?.lastName].filter(Boolean).join(' ') || 'Farmer';
  const firstName = currentUser?.firstName || 'Farmer';

  const [activeSection, setActiveSection] = useState<'overview' | 'bids' | 'forecast' | 'prices' | 'tracking' | 'history'>('overview');
  const [voiceOpen, setVoiceOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);

  // Real backend state
  const [listings, setListings] = useState<ProduceListingRecord[]>([]);
  const [marketPrices, setMarketPrices] = useState<MarketPriceRecord[]>([]);
  const [shipments, setShipments] = useState<ShipmentRecord[]>([]);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [offers, setOffers] = useState<SellerOfferRecord[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [actionLoadingId, setActionLoadingId] = useState<number | null>(null);
  const [actionSuccessMsg, setActionSuccessMsg] = useState<string | null>(null);

  const bidsRef = useRef<HTMLDivElement>(null);
  const forecastRef = useRef<HTMLDivElement>(null);
  const pricesRef = useRef<HTMLDivElement>(null);
  const trackingRef = useRef<HTMLDivElement>(null);
  const historyRef = useRef<HTMLDivElement>(null);
  const refs = { bids: bidsRef, forecast: forecastRef, prices: pricesRef, tracking: trackingRef, history: historyRef };

  const loadData = async () => {
    setIsLoading(true);
    try {
      const [listingsRes, pricesRes, shipmentsRes, notifsRes, offersRes] = await Promise.allSettled([
        getMyProduceListings(),
        getAllMarketPrices(),
        getAllShipments(),
        getMyNotifications(),
        getFarmerIncomingOffers(),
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
      if (notifsRes.status === 'fulfilled' && Array.isArray(notifsRes.value)) {
        setNotifications(notifsRes.value);
      }
      if (offersRes.status === 'fulfilled' && offersRes.value?.content) {
        setOffers(offersRes.value.content);
      }
    } catch (e) {
      console.error('Farmer Dashboard data fetch error:', e);
    } finally {
      setIsLoading(false);
    }
  };

  const handleAcceptOffer = async (offerId: number) => {
    setActionLoadingId(offerId);
    setActionSuccessMsg(null);
    try {
      await acceptOffer(offerId);
      setActionSuccessMsg('Procurement offer accepted successfully! A transport freight job has been dispatched to the logistics network.');
      await loadData();
    } catch (e: any) {
      alert(e?.message || 'Failed to accept offer. Please try again.');
    } finally {
      setActionLoadingId(null);
    }
  };

  const handleRejectOffer = async (offerId: number) => {
    setActionLoadingId(offerId);
    setActionSuccessMsg(null);
    try {
      await rejectOffer(offerId);
      setActionSuccessMsg('Offer declined.');
      await loadData();
    } catch (e: any) {
      alert(e?.message || 'Failed to decline offer.');
    } finally {
      setActionLoadingId(null);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const unreadCount = notifications.filter(n => !n.read).length;

  const scrollTo = (section: 'overview' | 'bids' | 'forecast' | 'prices' | 'tracking' | 'history') => {
    setActiveSection(section);
    if (section !== 'overview') {
      setTimeout(() => refs[section as keyof typeof refs]?.current?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 80);
    }
  };

  const navItems = [
    { id: 'overview' as const, label: 'Overview', Icon: Sprout },
    { id: 'forecast' as const, label: 'AI Price Forecasting', Icon: LineChart },
    { id: 'bids' as const, label: 'Incoming Bids', Icon: PackageCheck },
    { id: 'prices' as const, label: 'Market Prices', Icon: TrendingUp },
    { id: 'tracking' as const, label: 'Track Shipments', Icon: Truck },
    { id: 'history' as const, label: 'My Listings', Icon: History },
  ];

  const totalQuantity = listings.reduce((s, l) => s + (l.quantityAvailable || 0), 0);
  const totalAskingValue = listings.reduce((s, l) => s + ((l.quantityAvailable || 0) * (l.askingPrice || 0)), 0);

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col font-sans">
      {/* Header */}
      <header className="sticky top-0 z-40 bg-white border-b border-gray-100 shadow-2xs">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-emerald-600 flex items-center justify-center text-white shadow-sm">
              <Sprout className="w-6 h-6" />
            </div>
            <div>
              <span className="text-lg font-bold text-gray-900 tracking-tight">KisanUnnati Nexus</span>
              <span className="hidden sm:inline-block ml-2 px-2 py-0.5 text-xs font-semibold bg-emerald-50 text-emerald-700 rounded-full border border-emerald-100">
                Farmer Portal
              </span>
            </div>
          </div>

          <div className="flex items-center gap-3">
            {/* AI Assistant Mic Button */}
            <button
              onClick={() => setVoiceOpen(true)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-emerald-50 text-emerald-700 border border-emerald-200 hover:bg-emerald-100 transition-colors"
            >
              <Mic className="w-4 h-4 text-emerald-600 animate-pulse" />
              <span className="hidden sm:inline">Ask AI Assistant</span>
            </button>

            {/* Notifications */}
            <div className="relative">
              <button
                onClick={() => setNotifOpen(!notifOpen)}
                className="p-2 rounded-lg text-gray-600 hover:bg-gray-100 transition-colors relative"
              >
                <Bell className="w-5 h-5" />
                {unreadCount > 0 && (
                  <span className="absolute top-1 right-1 w-2.5 h-2.5 rounded-full bg-red-500 ring-2 ring-white" />
                )}
              </button>

              <AnimatePresence>
                {notifOpen && (
                  <motion.div
                    initial={{ opacity: 0, y: 10 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0, y: 10 }}
                    className="absolute right-0 mt-2 w-80 bg-white rounded-2xl shadow-xl border border-gray-100 p-4 z-50"
                  >
                    <div className="flex items-center justify-between pb-2 mb-2 border-b border-gray-100">
                      <span className="font-semibold text-sm text-gray-900">Notifications</span>
                      <span className="text-xs text-gray-500 font-mono">{unreadCount} unread</span>
                    </div>
                    <div className="max-h-64 overflow-y-auto space-y-2">
                      {notifications.length === 0 ? (
                        <p className="text-xs text-gray-400 py-3 text-center">No new notifications</p>
                      ) : (
                        notifications.map((n) => (
                          <div
                            key={n.id}
                            onClick={async () => {
                              await markNotificationRead(n.id);
                              setNotifications(prev => prev.map(item => item.id === n.id ? { ...item, read: true } : item));
                            }}
                            className={`p-2.5 rounded-xl text-xs transition-colors cursor-pointer ${n.read ? 'bg-gray-50 text-gray-600' : 'bg-emerald-50 text-emerald-900 font-medium'}`}
                          >
                            <p className="font-semibold">{n.title}</p>
                            <p className="text-gray-600 mt-0.5">{n.message}</p>
                          </div>
                        ))
                      )}
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
            </div>

            {/* User Profile & Logout */}
            <div className="flex items-center gap-2 pl-2 border-l border-gray-200">
              <div className="w-8 h-8 rounded-full bg-emerald-100 text-emerald-800 flex items-center justify-center font-bold text-xs">
                {firstName[0].toUpperCase()}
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

        {/* Navigation Bar */}
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex space-x-1 sm:space-x-4 overflow-x-auto">
          {navItems.map((tab) => {
            const Icon = tab.Icon;
            const isActive = activeSection === tab.id;
            return (
              <button
                key={tab.id}
                onClick={() => scrollTo(tab.id)}
                className={`py-3 px-3 text-sm font-medium flex items-center gap-2 border-b-2 whitespace-nowrap transition-colors ${
                  isActive
                    ? 'border-emerald-600 text-emerald-700'
                    : 'border-transparent text-gray-500 hover:text-gray-900'
                }`}
              >
                <Icon className="w-4 h-4" />
                {tab.label}
              </button>
            );
          })}
        </div>
      </header>

      {/* Main Container */}
      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 flex-1 w-full space-y-8">
        {/* Welcome Banner */}
        <div
          className="bg-emerald-950 bg-gradient-to-r from-emerald-950 via-teal-950 to-slate-900 rounded-3xl p-6 sm:p-8 text-white relative overflow-hidden shadow-2xl border border-emerald-900/50"
          style={{ background: 'linear-gradient(135deg, #064e3b 0%, #065f46 50%, #042f2e 100%)' }}
        >
          <div className="relative z-10 max-w-2xl">
            <span className="px-3 py-1 rounded-full text-xs font-semibold bg-white/20 backdrop-blur-xs text-white uppercase tracking-wider">
              Farmer Dashboard • Verified Producer
            </span>
            <h1 className="text-2xl sm:text-3xl font-extrabold mt-3 tracking-tight text-white drop-shadow-sm">
              Welcome back, {firstName}!
            </h1>
            <p className="mt-2 text-emerald-100 text-sm sm:text-base leading-relaxed">
              Manage your harvest listings, track active freight dispatches, and check today's genuine AGMARKNET mandi price indices in real-time.
            </p>

            <div className="mt-6 flex flex-wrap gap-3">
              <a
                href="/post-produce"
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-white text-emerald-900 font-semibold text-sm hover:bg-emerald-50 transition-colors shadow-sm"
              >
                <Plus className="w-4 h-4 text-emerald-700" />
                Post New Harvest
              </a>
              <button
                onClick={loadData}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-emerald-900/40 hover:bg-emerald-900/60 text-white font-medium text-sm transition-colors border border-white/20"
              >
                <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
                Refresh Data
              </button>
            </div>
          </div>
        </div>

        {/* Overview KPI Cards */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Active Produce Listings</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">{listings.length}</p>
              <p className="text-xs text-emerald-600 mt-1 flex items-center gap-1">
                <span>Verified in marketplace</span>
              </p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
              <Sprout className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Available Stock</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">{totalQuantity} <span className="text-sm font-normal text-gray-500">Qtl</span></p>
              <p className="text-xs text-gray-500 mt-1">Across all crops</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-blue-50 text-blue-600 flex items-center justify-center">
              <Clock className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Active Shipments</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">{shipments.filter(s => s.status !== 'DELIVERED').length}</p>
              <p className="text-xs text-blue-600 mt-1">In road transit</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
              <Truck className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Estimated Inventory Value</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">₹{totalAskingValue.toLocaleString('en-IN')}</p>
              <p className="text-xs text-emerald-600 mt-1">At asking prices</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-teal-50 text-teal-600 flex items-center justify-center">
              <IndianRupee className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between sm:col-span-2 lg:col-span-4">
            <div className="flex items-center gap-4">
              <div className="w-12 h-12 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center shrink-0">
                <PackageCheck className="w-6 h-6" />
              </div>
              <div>
                <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Incoming Buyer Procurement Offers</p>
                <div className="flex items-center gap-3 mt-1">
                  <span className="text-2xl font-extrabold text-gray-900">{offers.filter(o => o.status === 'PENDING').length}</span>
                  <span className="text-xs font-bold text-amber-700 bg-amber-100 px-2.5 py-0.5 rounded-full border border-amber-200">
                    Awaiting Your Decision
                  </span>
                  <span className="text-xs text-gray-500">
                    ({offers.filter(o => o.status === 'ACCEPTED').length} Accepted & Logistics Dispatched)
                  </span>
                </div>
              </div>
            </div>
            <button
              onClick={() => scrollTo('bids')}
              className="px-4 py-2 rounded-xl bg-amber-600 hover:bg-amber-700 text-white font-semibold text-xs transition-colors shrink-0 flex items-center gap-1.5 shadow-sm"
            >
              Review Buyer Bids <ChevronRight className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Section: Incoming Buyer Offers & Procurement Bids */}
        <section ref={bidsRef} className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-xl font-bold text-gray-900 tracking-tight flex items-center gap-2">
                <PackageCheck className="w-5 h-5 text-amber-600" />
                Incoming Buyer Procurement Offers
              </h2>
              <p className="text-xs text-gray-500 mt-0.5">
                Offers placed by verified buyers on your harvest listings. Accept to automatically generate a highway freight transport job.
              </p>
            </div>
            {offers.filter(o => o.status === 'PENDING').length > 0 && (
              <span className="px-3 py-1 rounded-full text-xs font-bold bg-amber-100 text-amber-800 border border-amber-200 animate-pulse">
                {offers.filter(o => o.status === 'PENDING').length} Action Required
              </span>
            )}
          </div>

          {actionSuccessMsg && (
            <div className="p-4 bg-emerald-50 border border-emerald-200 rounded-2xl text-emerald-800 text-sm flex items-center justify-between">
              <span className="flex items-center gap-2">
                <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0" />
                {actionSuccessMsg}
              </span>
              <button onClick={() => setActionSuccessMsg(null)} className="text-emerald-600 text-xs font-bold hover:underline">Dismiss</button>
            </div>
          )}

          <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
            {offers.length === 0 ? (
              <div className="p-8 text-center">
                <PackageCheck className="w-10 h-10 text-gray-300 mx-auto mb-2" />
                <p className="text-sm font-semibold text-gray-700">No incoming buyer offers yet</p>
                <p className="text-xs text-gray-500 mt-1 max-w-sm mx-auto">
                  When wholesale buyers and merchants place bids on your produce, they will appear here with full pricing, quantity, and delivery terms.
                </p>
              </div>
            ) : (
              <div className="divide-y divide-gray-100">
                {offers.map((offer) => {
                  const isPending = offer.status === 'PENDING';
                  const isAccepted = offer.status === 'ACCEPTED';
                  const isRejected = offer.status === 'REJECTED';
                  return (
                    <div key={offer.id} className="p-5 flex flex-col md:flex-row md:items-center justify-between gap-4 hover:bg-gray-50/50 transition-colors">
                      <div className="space-y-1.5 flex-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="font-bold text-gray-900 text-base">
                            {offer.crop || 'Produce Listing #' + offer.listingId}
                          </span>
                          <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                            isAccepted ? 'bg-emerald-50 text-emerald-700 border border-emerald-200' :
                            isRejected ? 'bg-red-50 text-red-700 border border-red-200' :
                            'bg-amber-50 text-amber-700 border border-amber-200'
                          }`}>
                            {offer.status}
                          </span>
                        </div>
                        <p className="text-xs text-gray-600">
                          Buyer: <span className="font-semibold text-gray-900">{offer.sellerName || offer.sellerCompany || 'Procurement Buyer'}</span>
                          {offer.deliveryLocation && <> • Destination: <span className="font-medium text-gray-900">{offer.deliveryLocation}</span></>}
                        </p>
                        <div className="flex flex-wrap items-center gap-4 text-xs pt-1">
                          <span className="text-gray-500">
                            Requested: <strong className="text-gray-900">{offer.quantity} Qtl</strong>
                          </span>
                          <span className="text-gray-500">
                            Offered Rate: <strong className="text-emerald-700">₹{offer.offeredPrice.toLocaleString('en-IN')} / Qtl</strong>
                          </span>
                          <span className="text-gray-500">
                            Total Contract Value: <strong className="text-gray-900 font-bold">₹{offer.totalAmount.toLocaleString('en-IN')}</strong>
                          </span>
                        </div>
                        {offer.message && (
                          <p className="text-xs text-gray-600 bg-gray-50 p-2.5 rounded-xl border border-gray-100 mt-2">
                            <span className="font-medium text-gray-500">Buyer note:</span> "{offer.message}"
                          </p>
                        )}
                      </div>

                      <div className="flex items-center gap-2 shrink-0">
                        {isPending && (
                          <>
                            <button
                              disabled={actionLoadingId === offer.id}
                              onClick={() => handleAcceptOffer(offer.id)}
                              className="px-4 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-semibold text-xs transition-colors flex items-center gap-1.5 shadow-sm disabled:opacity-50 cursor-pointer"
                            >
                              <Check className="w-4 h-4" />
                              {actionLoadingId === offer.id ? 'Accepting...' : 'Accept Offer & Dispatch Logistics'}
                            </button>
                            <button
                              disabled={actionLoadingId === offer.id}
                              onClick={() => handleRejectOffer(offer.id)}
                              className="px-3.5 py-2.5 rounded-xl bg-gray-100 hover:bg-gray-200 text-gray-700 font-medium text-xs transition-colors disabled:opacity-50 cursor-pointer"
                            >
                              <X className="w-3.5 h-3.5" />
                              Decline
                            </button>
                          </>
                        )}
                        {isAccepted && (
                          <div className="flex items-center gap-2">
                            <span className="px-3 py-1 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-800 border border-emerald-200 flex items-center gap-1">
                              <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600" />
                              Transport Job Created
                            </span>
                            <a
                              href="/shipment-tracking"
                              className="px-4 py-2 rounded-xl bg-blue-50 hover:bg-blue-100 text-blue-700 border border-blue-200 font-semibold text-xs transition-colors flex items-center gap-1.5"
                            >
                              <Truck className="w-4 h-4 text-blue-600" />
                              Track Logistics Route
                            </a>
                          </div>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </section>

        {/* Section: AI Price Forecasting Engine & Trend Simulator */}
        <section ref={forecastRef} className="space-y-4">
          <PriceForecastingEngine />
        </section>

        {/* Section: Genuine Market Prices */}
        <section ref={pricesRef} className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-xl font-bold text-gray-900 tracking-tight flex items-center gap-2">
                <TrendingUp className="w-5 h-5 text-emerald-600" />
                Live Agricultural Mandi Rates (AGMARKNET)
              </h2>
              <p className="text-xs text-gray-500 mt-0.5">
                Official price bulletins from Ministry of Agriculture & Farmers Welfare mandis.
              </p>
            </div>
          </div>

          <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-sm">
                <thead>
                  <tr className="bg-gray-50/80 border-b border-gray-100 text-xs font-semibold text-gray-600 uppercase">
                    <th className="py-3 px-4">Commodity</th>
                    <th className="py-3 px-4">Variety</th>
                    <th className="py-3 px-4">Mandi & State</th>
                    <th className="py-3 px-4">Modal Price</th>
                    <th className="py-3 px-4">Min - Max Range</th>
                    <th className="py-3 px-4">Day Change</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {marketPrices.slice(0, 8).map((p) => {
                    const isPositive = (p.priceChange || 0) >= 0;
                    return (
                      <tr key={p.id} className="hover:bg-gray-50/50 transition-colors">
                        <td className="py-3.5 px-4 font-semibold text-gray-900">{p.crop}</td>
                        <td className="py-3.5 px-4 text-gray-600">{p.variety || 'Standard'}</td>
                        <td className="py-3.5 px-4 text-gray-600">
                          <span className="font-medium text-gray-900">{p.mandi}</span>, {p.state}
                        </td>
                        <td className="py-3.5 px-4 font-bold text-gray-900">
                          ₹{p.modalPrice || p.price} <span className="text-xs font-normal text-gray-500">/{p.unit || 'quintal'}</span>
                        </td>
                        <td className="py-3.5 px-4 text-xs text-gray-500">
                          {p.minPrice && p.maxPrice ? `₹${p.minPrice} - ₹${p.maxPrice}` : 'Normal range'}
                        </td>
                        <td className="py-3.5 px-4">
                          <span className={`inline-flex items-center gap-0.5 text-xs font-semibold ${isPositive ? 'text-emerald-600' : 'text-red-600'}`}>
                            {isPositive ? <ArrowUpRight className="w-3.5 h-3.5" /> : <ArrowDownRight className="w-3.5 h-3.5" />}
                            {isPositive ? '+' : ''}{p.priceChange || 0}
                          </span>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>
        </section>

        {/* Section: Track Shipments */}
        <section ref={trackingRef} className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-xl font-bold text-gray-900 tracking-tight flex items-center gap-2">
                <Truck className="w-5 h-5 text-blue-600" />
                Active Logistics & Dispatches
              </h2>
              <p className="text-xs text-gray-500 mt-0.5">
                Real status updates across highway transport corridors.
              </p>
            </div>
            <a
              href="/shipment-tracking"
              className="text-xs font-semibold text-blue-600 hover:text-blue-800 flex items-center gap-1"
            >
              Open Interactive Road Map <ChevronRight className="w-4 h-4" />
            </a>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {shipments.slice(0, 4).map((s) => (
              <div key={s.id} className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex flex-col justify-between">
                <div>
                  <div className="flex items-center justify-between mb-2">
                    <span className="text-xs font-mono font-semibold text-gray-500">#{s.referenceNumber}</span>
                    <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-blue-50 text-blue-700 border border-blue-100">
                      {s.status}
                    </span>
                  </div>
                  <h3 className="font-bold text-gray-900 text-base">{s.crop || 'Agricultural Produce'} • {s.quantity} {s.unit || 'Qtl'}</h3>
                  <p className="text-xs text-gray-600 mt-1">
                    Route: <span className="font-medium text-gray-900">{s.origin}</span> → <span className="font-medium text-gray-900">{s.destination}</span>
                  </p>
                </div>
                <div className="mt-4 pt-3 border-t border-gray-100 flex items-center justify-between text-xs text-gray-500">
                  <span>Carrier: {s.logisticsPartner || 'AgriLogistics'}</span>
                  <span>Expected: {s.expectedDelivery}</span>
                </div>
              </div>
            ))}
          </div>
        </section>

        {/* Section: Farmer's Listings */}
        <section ref={historyRef} className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-xl font-bold text-gray-900 tracking-tight flex items-center gap-2">
                <History className="w-5 h-5 text-teal-600" />
                My Produce Inventory
              </h2>
              <p className="text-xs text-gray-500 mt-0.5">Listings currently visible to buyers on KisanUnnati Nexus.</p>
            </div>
            <a
              href="/post-produce"
              className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:text-emerald-700"
            >
              <Plus className="w-3.5 h-3.5" /> Add Listing
            </a>
          </div>

          <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
            {listings.length === 0 ? (
              <div className="p-8 text-center">
                <Sprout className="w-10 h-10 text-gray-300 mx-auto mb-2" />
                <p className="text-sm font-semibold text-gray-700">No produce listings yet</p>
                <p className="text-xs text-gray-500 mt-1 max-w-sm mx-auto">
                  Post your crop details, quantity, and asking price to begin receiving procurement bids from verified buyers.
                </p>
                <a
                  href="/post-produce"
                  className="mt-4 inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-emerald-600 text-white text-xs font-semibold hover:bg-emerald-700"
                >
                  <Plus className="w-4 h-4" /> Create First Listing
                </a>
              </div>
            ) : (
              <div className="divide-y divide-gray-100">
                {listings.map((item) => (
                  <div key={item.id} className="p-4 sm:p-5 flex flex-wrap items-center justify-between gap-4 hover:bg-gray-50/50 transition-colors">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-bold text-gray-900 text-base">{item.crop}</span>
                        {item.variety && <span className="text-xs text-gray-500 font-medium">({item.variety})</span>}
                        {item.certifiedOrganic && (
                          <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-green-100 text-green-800">
                            ORGANIC
                          </span>
                        )}
                        <span className="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-gray-100 text-gray-700">
                          {item.quality}
                        </span>
                      </div>
                      <p className="text-xs text-gray-600 mt-1">
                        Stock: <span className="font-semibold text-gray-900">{item.quantityAvailable} {item.unit}</span> • Asking: <span className="font-semibold text-emerald-700">₹{item.askingPrice} / {item.unit}</span> • Location: {item.location}
                      </p>
                    </div>

                    <div className="flex items-center gap-3">
                      <span className="px-3 py-1 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700 border border-emerald-100">
                        {item.status}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </section>
      </main>

      {/* Voice / AI Assistant Modal */}
      <VoiceAssistant
        open={voiceOpen}
        onClose={() => setVoiceOpen(false)}
        onNavigate={scrollTo}
      />
    </div>
  );
}
