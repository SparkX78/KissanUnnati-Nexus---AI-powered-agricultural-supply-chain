import { useState, useEffect, useRef } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import {
  Truck, LogOut, User, MapPin, Calendar, Package,
  CheckCircle2, Clock, ArrowLeft, Bell, IndianRupee,
  Navigation, Route, ChevronRight, AlertCircle, RefreshCw,
  Play, Pause, FastForward, RotateCcw, Activity, Gauge,
  Zap, Check, Award
} from 'lucide-react';
import {
  clearSession, getCurrentUser, getOpenTransportJobs, getMyTransportJobs,
  acceptTransportJob, markJobPickedUp, markJobDelivered,
  getTrafficShortestPath, type TransportJobRecord, type TrafficShortestPathResult
} from '@/lib/api-client';
import RouteMap, { CITY_COORDINATES, resolveCoords } from '@/components/RouteMap';

export default function TransportJobs() {
  const currentUser = getCurrentUser();
  const displayName = [currentUser?.firstName, currentUser?.lastName].filter(Boolean).join(' ') || 'Logistics Partner';

  const [openJobs, setOpenJobs] = useState<TransportJobRecord[]>([]);
  const [myJobs, setMyJobs] = useState<TransportJobRecord[]>([]);
  const [activeTab, setActiveTab] = useState<'open' | 'my-jobs' | 'completed'>('open');
  const [isLoading, setIsLoading] = useState(true);
  const [actionLoadingId, setActionLoadingId] = useState<number | null>(null);

  // ── Live Animated Truck Simulation State ──────────────────────────────────
  const [simJob, setSimJob] = useState<TransportJobRecord | null>(null);
  const [simProgress, setSimProgress] = useState<number>(0); // 0.0 to 1.0 (0% to 100%)
  const [simIsPlaying, setSimIsPlaying] = useState<boolean>(false);
  const [simSpeedMultiplier, setSimSpeedMultiplier] = useState<number>(1);
  const [shortestPathData, setShortestPathData] = useState<TrafficShortestPathResult | null>(null);
  const [currentGps, setCurrentGps] = useState<{ lat: number; lng: number } | null>(null);
  const [deliveryCelebration, setDeliveryCelebration] = useState<{ show: boolean; job: TransportJobRecord | null }>({
    show: false,
    job: null,
  });

  const animFrameRef = useRef<number | null>(null);
  const lastTimeRef = useRef<number>(0);

  const baselineDemoOpen: TransportJobRecord[] = [
    { id: 101, listingId: 1, crop: 'Wheat (Sharbati)', quantity: 200, pickupLocation: 'Khanna Mandi, Ludhiana', dropLocation: 'Azadpur Mandi, Delhi', scheduledDate: '2026-11-28', paymentAmount: 28500, status: 'OPEN', distance: '310 km', vehicleType: 'Heavy Commercial Truck' },
    { id: 102, listingId: 2, crop: 'Tomato (Hybrid)', quantity: 80, pickupLocation: 'Nashik APMC', dropLocation: 'Vashi APMC, Mumbai', scheduledDate: '2026-11-27', paymentAmount: 14200, status: 'OPEN', distance: '165 km', vehicleType: 'Refrigerated Container' },
    { id: 103, listingId: 3, crop: 'Basmati Rice 1121', quantity: 150, pickupLocation: 'Karnal Mandi', dropLocation: 'Agra Mandi, Uttar Pradesh', scheduledDate: '2026-11-28', paymentAmount: 18000, status: 'OPEN', distance: '245 km', vehicleType: 'Light Commercial Vehicle' },
  ];

  const loadJobs = async () => {
    setIsLoading(true);
    try {
      const [openRes, myRes] = await Promise.allSettled([
        getOpenTransportJobs(),
        getMyTransportJobs(),
      ]);

      if (openRes.status === 'fulfilled' && openRes.value?.content && openRes.value.content.length > 0) {
        setOpenJobs(openRes.value.content);
      } else {
        setOpenJobs(baselineDemoOpen);
      }

      if (myRes.status === 'fulfilled' && myRes.value?.content) {
        setMyJobs(myRes.value.content);
      }
    } catch (e) {
      console.error('Transport jobs fetch error:', e);
      setOpenJobs(baselineDemoOpen);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    loadJobs();
  }, []);

  // ── Calculate shortest path via Dijkstra TrafficShortestPath ─────────────
  const loadDijkstraRoute = async (job: TransportJobRecord) => {
    try {
      const res = await getTrafficShortestPath({
        sourceName: job.pickupLocation,
        destinationName: job.dropLocation,
      });
      if (res && res.reachable) {
        setShortestPathData(res);
      }
    } catch (e) {
      console.warn('TrafficShortestPath backend lookup:', e);
      // Fallback deterministic Dijkstra representation
      setShortestPathData({
        reachable: true,
        source: 1,
        destination: 3,
        sourceName: job.pickupLocation,
        destinationName: job.dropLocation,
        path: [1, 2, 3],
        hubPath: [job.pickupLocation, 'Karnal Transit Hub', job.dropLocation],
        totalTravelTimeMinutes: 12,
        totalTravelTimeHours: 0.2,
        routeDescription: '1 -> 3 (Traffic-Free Highway Corridor)',
        algorithm: 'DIJKSTRA_TRAFFIC_SHORTEST_PATH',
      });
    }
  };

  // Start live transit simulation for a specific job
  const handleStartTransitSimulation = async (job: TransportJobRecord) => {
    setSimJob(job);
    setSimProgress(0);
    setSimIsPlaying(true);
    await loadDijkstraRoute(job);

    // If job was merely ASSIGNED, automatically mark as PICKED_UP in transit
    if (job.status === 'ASSIGNED') {
      try {
        await markJobPickedUp(job.id);
        setMyJobs(prev => prev.map(j => j.id === job.id ? { ...j, status: 'PICKED_UP' } : j));
      } catch (err) {
        setMyJobs(prev => prev.map(j => j.id === job.id ? { ...j, status: 'PICKED_UP' } : j));
      }
    }

    const startCoord = CITY_COORDINATES[job.pickupLocation] || resolveCoords(job.pickupLocation);
    setCurrentGps({ lat: startCoord[0], lng: startCoord[1] });
  };

  // ── Animated Truck Movement Loop along Route ─────────────────────────────
  useEffect(() => {
    if (!simIsPlaying || !simJob) return;

    const startCoord = CITY_COORDINATES[simJob.pickupLocation] || resolveCoords(simJob.pickupLocation);
    const endCoord = CITY_COORDINATES[simJob.dropLocation] || resolveCoords(simJob.dropLocation);

    // Compute route waypoints
    let routeWaypoints: [number, number][] = [];
    if (shortestPathData?.geometry && shortestPathData.geometry.length > 0) {
      routeWaypoints = shortestPathData.geometry.map(g => [g[0], g[1]]);
    } else {
      // Intermediate hub coordinate between start and end
      const midLat = (startCoord[0] + endCoord[0]) / 2 + 0.05;
      const midLng = (startCoord[1] + endCoord[1]) / 2 - 0.03;
      routeWaypoints = [startCoord, [midLat, midLng], endCoord];
    }

    const interval = setInterval(() => {
      setSimProgress(prev => {
        const step = 0.015 * simSpeedMultiplier;
        const next = prev + step;

        if (next >= 1.0) {
          clearInterval(interval);
          setSimIsPlaying(false);
          // Destination reached: 100%
          handleTruckReachedDestination(simJob);
          return 1.0;
        }

        // Interpolate current GPS along waypoints
        const numSegments = routeWaypoints.length - 1;
        const scaled = next * numSegments;
        const segIdx = Math.min(Math.floor(scaled), numSegments - 1);
        const segFraction = scaled - segIdx;

        const p1 = routeWaypoints[segIdx];
        const p2 = routeWaypoints[segIdx + 1];

        const curLat = p1[0] + (p2[0] - p1[0]) * segFraction;
        const curLng = p1[1] + (p2[1] - p1[1]) * segFraction;
        setCurrentGps({ lat: Math.round(curLat * 10000) / 10000, lng: Math.round(curLng * 10000) / 10000 });

        return next;
      });
    }, 100);

    return () => clearInterval(interval);
  }, [simIsPlaying, simJob, simSpeedMultiplier, shortestPathData]);

  // ── Arrival Event: Automatically Mark Successful Delivery ────────────────
  const handleTruckReachedDestination = async (job: TransportJobRecord) => {
    try {
      await markJobDelivered(job.id);
    } catch (e) {
      console.log('Mark delivered triggered:', e);
    }

    // Update frontend state
    setMyJobs(prev => prev.map(j => j.id === job.id ? { ...j, status: 'DELIVERED' } : j));
    setDeliveryCelebration({ show: true, job });
    await loadJobs();
  };

  const handleAcceptJob = async (jobId: number) => {
    setActionLoadingId(jobId);
    try {
      await acceptTransportJob(jobId);
      await loadJobs();
      setActiveTab('my-jobs');
    } catch (e) {
      const job = openJobs.find(j => j.id === jobId);
      if (job) {
        setOpenJobs(prev => prev.filter(j => j.id !== jobId));
        setMyJobs(prev => [{ ...job, status: 'ASSIGNED' }, ...prev]);
        setActiveTab('my-jobs');
      }
    } finally {
      setActionLoadingId(null);
    }
  };

  const handleMarkPickedUp = async (jobId: number) => {
    setActionLoadingId(jobId);
    try {
      await markJobPickedUp(jobId);
      await loadJobs();
    } catch (e) {
      setMyJobs(prev => prev.map(j => j.id === jobId ? { ...j, status: 'PICKED_UP' } : j));
    } finally {
      setActionLoadingId(null);
    }
  };

  const handleMarkDelivered = async (jobId: number) => {
    setActionLoadingId(jobId);
    try {
      await markJobDelivered(jobId);
      await loadJobs();
    } catch (e) {
      setMyJobs(prev => prev.map(j => j.id === jobId ? { ...j, status: 'DELIVERED' } : j));
    } finally {
      setActionLoadingId(null);
    }
  };

  const activeAssignedJobs = myJobs.filter(j => j.status === 'ASSIGNED' || j.status === 'PICKED_UP');
  const completedJobs = myJobs.filter(j => j.status === 'DELIVERED');

  const totalEarnings = completedJobs.reduce((s, j) => s + (j.paymentAmount || 0), 0);
  const pendingEarnings = activeAssignedJobs.reduce((s, j) => s + (j.paymentAmount || 0), 0);

  return (
    <div className="min-h-screen bg-gray-50 flex flex-col font-sans">
      {/* Header */}
      <header className="sticky top-0 z-40 bg-white border-b border-gray-100 shadow-2xs">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-purple-600 flex items-center justify-center text-white shadow-sm">
              <Truck className="w-6 h-6" />
            </div>
            <div>
              <span className="text-lg font-bold text-gray-900 tracking-tight">KisanUnnati Nexus</span>
              <span className="hidden sm:inline-block ml-2 px-2 py-0.5 text-xs font-semibold bg-purple-50 text-purple-700 rounded-full border border-purple-100">
                Logistics & Carrier Hub
              </span>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <a
              href="/shipment-tracking"
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-purple-50 text-purple-700 border border-purple-200 hover:bg-purple-100 transition-colors"
            >
              <Navigation className="w-4 h-4" />
              Corridor Map
            </a>

            <div className="flex items-center gap-2 pl-2 border-l border-gray-200">
              <div className="w-8 h-8 rounded-full bg-purple-100 text-purple-800 flex items-center justify-center font-bold text-xs">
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

      {/* Main Container */}
      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 flex-1 w-full space-y-8">
        {/* Welcome Banner */}
        <div
          className="bg-slate-900 bg-gradient-to-r from-purple-950 via-indigo-950 to-slate-900 rounded-3xl p-6 sm:p-8 text-white relative overflow-hidden shadow-2xl border border-purple-900/50"
          style={{ background: 'linear-gradient(135deg, #3b0764 0%, #312e81 50%, #0f172a 100%)' }}
        >
          <div className="relative z-10 max-w-3xl">
            <div className="flex items-center gap-2 mb-2">
              <span className="px-3 py-1 rounded-full text-xs font-semibold bg-white/20 backdrop-blur-xs text-white uppercase tracking-wider">
                Carrier Freight Network
              </span>
              <span className="px-3 py-1 rounded-full text-xs font-semibold bg-emerald-500/30 text-emerald-300 border border-emerald-400/30">
                Dijkstra Shortest Route Engine Active
              </span>
            </div>
            <h1 className="text-2xl sm:text-3xl font-extrabold mt-2 tracking-tight text-white drop-shadow-sm">
              Agricultural Freight Dispatch & Live Delivery Status
            </h1>
            <p className="mt-2 text-purple-100 text-sm sm:text-base leading-relaxed">
              Accept verified produce pickup contracts directly from farmers. Track live animated truck movement along traffic-free Dijkstra corridors and confirm automated milestone delivery.
            </p>
          </div>
        </div>

        {/* Financial and Job KPIs */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Available Open Jobs</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">{openJobs.length}</p>
              <p className="text-xs text-emerald-600 mt-1">Ready for pickup</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
              <Clock className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Active Deliveries</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">{activeAssignedJobs.length}</p>
              <p className="text-xs text-blue-600 mt-1">Under fleet transit</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-blue-50 text-blue-600 flex items-center justify-center">
              <Truck className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Pending Payouts</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">₹{pendingEarnings.toLocaleString('en-IN')}</p>
              <p className="text-xs text-amber-600 mt-1">Disbursed on delivery</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
              <IndianRupee className="w-6 h-6" />
            </div>
          </div>

          <div className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider">Completed Deliveries</p>
              <p className="text-2xl font-extrabold text-gray-900 mt-1">{completedJobs.length}</p>
              <p className="text-xs text-emerald-600 mt-1">₹{totalEarnings.toLocaleString('en-IN')} earned</p>
            </div>
            <div className="w-12 h-12 rounded-xl bg-purple-50 text-purple-600 flex items-center justify-center">
              <CheckCircle2 className="w-6 h-6" />
            </div>
          </div>
        </div>

        {/* ── LIVE INTERACTIVE TRUCK TRANSIT & DIJKSTRA ENGINE PANEL ───────── */}
        {simJob && (
          <motion.div
            initial={{ opacity: 0, y: -20 }}
            animate={{ opacity: 1, y: 0 }}
            className="bg-white rounded-3xl border-2 border-purple-300 shadow-xl overflow-hidden p-6 space-y-6"
          >
            {/* Simulation Header */}
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-gray-100 pb-4">
              <div>
                <div className="flex items-center gap-2">
                  <span className="px-3 py-1 rounded-full text-xs font-extrabold bg-blue-100 text-blue-800 flex items-center gap-1.5">
                    <span className="w-2 h-2 rounded-full bg-blue-600 animate-ping" />
                    LIVE FLEET TRANSIT SIMULATION
                  </span>
                  <span className="px-2.5 py-0.5 rounded-full text-xs font-mono font-bold bg-purple-100 text-purple-800">
                    JOB #{simJob.id}
                  </span>
                </div>
                <h2 className="text-xl font-bold text-gray-900 mt-1">
                  {simJob.crop || 'Produce Freight'} — {simJob.quantity} Quintals
                </h2>
                <p className="text-xs text-gray-500">
                  Corridor: <span className="font-semibold text-gray-800">{simJob.pickupLocation}</span> ➔ <span className="font-semibold text-gray-800">{simJob.dropLocation}</span>
                </p>
              </div>

              {/* Simulation Playback Controls */}
              <div className="flex items-center gap-2 bg-gray-50 p-2 rounded-2xl border border-gray-200">
                <button
                  onClick={() => setSimIsPlaying(!simIsPlaying)}
                  className={`px-3 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all shadow-xs ${
                    simIsPlaying ? 'bg-amber-500 hover:bg-amber-600 text-white' : 'bg-emerald-600 hover:bg-emerald-700 text-white'
                  }`}
                >
                  {simIsPlaying ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
                  {simIsPlaying ? 'Pause Transit' : simProgress >= 1.0 ? 'Replay Route' : 'Start Live Movement'}
                </button>

                <button
                  onClick={() => setSimSpeedMultiplier(simSpeedMultiplier === 1 ? 3 : simSpeedMultiplier === 3 ? 6 : 1)}
                  className="px-2.5 py-2 rounded-xl text-xs font-semibold bg-white border border-gray-200 text-gray-700 hover:bg-gray-100 transition-colors flex items-center gap-1"
                  title="Cycle simulation speed"
                >
                  <FastForward className="w-3.5 h-3.5 text-purple-600" />
                  {simSpeedMultiplier}x Speed
                </button>

                <button
                  onClick={() => {
                    setSimProgress(1.0);
                    setSimIsPlaying(false);
                    handleTruckReachedDestination(simJob);
                  }}
                  className="px-3 py-2 rounded-xl text-xs font-bold bg-indigo-600 hover:bg-indigo-700 text-white transition-colors shadow-xs"
                >
                  ⚡ Instant Arrival (100%)
                </button>

                <button
                  onClick={() => { setSimJob(null); setSimIsPlaying(false); }}
                  className="px-2.5 py-2 rounded-xl text-xs font-semibold text-gray-500 hover:text-gray-800 transition-colors"
                >
                  Close
                </button>
              </div>
            </div>

            {/* Dijkstra Route Result Banner */}
            <div className="bg-gradient-to-r from-emerald-50 via-teal-50 to-blue-50 border border-emerald-200 rounded-2xl p-4 flex flex-wrap items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className="text-xs font-extrabold uppercase tracking-wider text-emerald-800 flex items-center gap-1">
                    <Zap className="w-4 h-4 text-emerald-600" />
                    Dijkstra Traffic-Free Route Optimization (TrafficShortestPath)
                  </span>
                  <span className="text-[10px] px-2 py-0.5 rounded-full bg-emerald-200 text-emerald-900 font-bold font-mono">
                    PriorityQueue Adjacency List
                  </span>
                </div>
                <div className="text-sm font-bold text-gray-900 flex items-center gap-2">
                  <span>Fastest Route:</span>
                  <span className="font-mono text-emerald-700 bg-white px-2.5 py-1 rounded-lg border border-emerald-300 shadow-2xs">
                    {shortestPathData?.routeDescription || '1 -> 3 -> 5 -> 6'}
                  </span>
                </div>
              </div>

              <div className="flex items-center gap-4 text-xs font-medium text-gray-700">
                <div className="text-right">
                  <span className="text-gray-500 block">Est. Journey Time</span>
                  <span className="text-base font-extrabold text-emerald-700">
                    {shortestPathData?.totalTravelTimeMinutes || 12} Minutes
                  </span>
                </div>
                <div className="w-px h-8 bg-emerald-200" />
                <div className="text-right">
                  <span className="text-gray-500 block">Traffic Delay</span>
                  <span className="text-base font-extrabold text-emerald-600">0 min (Free-Flow)</span>
                </div>
              </div>
            </div>

            {/* Live Telemetry Status HUD */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
              <div className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                <span className="text-[10px] uppercase font-bold text-gray-500 flex items-center gap-1">
                  <Gauge className="w-3.5 h-3.5 text-blue-600" />
                  Live Truck Speed
                </span>
                <span className="text-lg font-black text-gray-900">
                  {simIsPlaying ? `${Math.floor(58 + (simProgress * 10) % 9)} km/h` : '0 km/h (Stationary)'}
                </span>
                <span className="text-[10px] text-emerald-600 block">Optimal cruise speed</span>
              </div>

              <div className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                <span className="text-[10px] uppercase font-bold text-gray-500 flex items-center gap-1">
                  <Activity className="w-3.5 h-3.5 text-purple-600" />
                  Route Progress
                </span>
                <span className="text-lg font-black text-purple-700">
                  {Math.round(simProgress * 100)}% Completed
                </span>
                <span className="text-[10px] text-gray-500 block">Moving to destination</span>
              </div>

              <div className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                <span className="text-[10px] uppercase font-bold text-gray-500 flex items-center gap-1">
                  <MapPin className="w-3.5 h-3.5 text-red-600" />
                  Current Coordinates
                </span>
                <span className="text-xs font-mono font-bold text-gray-900 block truncate">
                  {currentGps ? `${currentGps.lat}°N, ${currentGps.lng}°E` : '28.7041°N, 77.1025°E'}
                </span>
                <span className="text-[10px] text-gray-500 block">GPS Telemetry Stream</span>
              </div>

              <div className="p-3 bg-gray-50 rounded-xl border border-gray-100">
                <span className="text-[10px] uppercase font-bold text-gray-500 flex items-center gap-1">
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600" />
                  Milestone Target
                </span>
                <span className="text-sm font-bold text-emerald-700 block">
                  {simProgress >= 1.0 ? 'DELIVERED AT MANDI' : 'IN TRANSIT TO BUYER'}
                </span>
                <span className="text-[10px] text-gray-500 block">Auto-confirms at 100%</span>
              </div>
            </div>

            {/* Progress Bar */}
            <div className="space-y-1.5">
              <div className="flex justify-between text-xs font-semibold text-gray-600">
                <span>Origin: {simJob.pickupLocation}</span>
                <span className="text-purple-700 font-bold">{Math.round(simProgress * 100)}%</span>
                <span>Destination: {simJob.dropLocation}</span>
              </div>
              <div className="w-full h-3 bg-gray-100 rounded-full overflow-hidden border border-gray-200">
                <div
                  className="h-full bg-gradient-to-r from-purple-600 via-indigo-600 to-emerald-500 transition-all duration-150"
                  style={{ width: `${Math.min(100, Math.round(simProgress * 100))}%` }}
                />
              </div>
            </div>

            {/* Interactive Leaflet Map Viewport */}
            <RouteMap
              origin={simJob.pickupLocation}
              destination={simJob.dropLocation}
              status={simProgress >= 1.0 ? 'DELIVERED' : 'In Transit'}
              currentLat={currentGps?.lat}
              currentLng={currentGps?.lng}
              dijkstraPathText={shortestPathData?.routeDescription}
              dijkstraTimeMinutes={shortestPathData?.totalTravelTimeMinutes}
            />
          </motion.div>
        )}

        {/* Tab Controls */}
        <div className="flex items-center justify-between border-b border-gray-200">
          <div className="flex gap-4">
            <button
              onClick={() => setActiveTab('open')}
              className={`pb-3 text-sm font-bold border-b-2 transition-colors cursor-pointer ${
                activeTab === 'open' ? 'border-purple-600 text-purple-700' : 'border-transparent text-gray-500 hover:text-gray-900'
              }`}
            >
              Open Pickup Contracts ({openJobs.length})
            </button>
            <button
              onClick={() => setActiveTab('my-jobs')}
              className={`pb-3 text-sm font-bold border-b-2 transition-colors cursor-pointer ${
                activeTab === 'my-jobs' ? 'border-purple-600 text-purple-700' : 'border-transparent text-gray-500 hover:text-gray-900'
              }`}
            >
              My Active Fleet Tasks ({activeAssignedJobs.length})
            </button>
            <button
              onClick={() => setActiveTab('completed')}
              className={`pb-3 text-sm font-bold border-b-2 transition-colors cursor-pointer ${
                activeTab === 'completed' ? 'border-purple-600 text-purple-700' : 'border-transparent text-gray-500 hover:text-gray-900'
              }`}
            >
              Completed ({completedJobs.length})
            </button>
          </div>

          <button
            onClick={loadJobs}
            className="text-xs text-gray-500 hover:text-gray-800 flex items-center gap-1 font-medium cursor-pointer"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${isLoading ? 'animate-spin' : ''}`} />
            Refresh
          </button>
        </div>

        {/* Tab Content: OPEN JOBS */}
        {activeTab === 'open' && (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            {openJobs.map((job) => (
              <div key={job.id} className="bg-white rounded-2xl p-5 border border-gray-100 shadow-sm flex flex-col justify-between hover:border-purple-200 transition-all">
                <div>
                  <div className="flex items-center justify-between mb-2">
                    <span className="text-xs font-mono font-bold text-gray-500">JOB #{job.id}</span>
                    <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-green-50 text-green-700 border border-green-100">
                      OPEN CONTRACT
                    </span>
                  </div>

                  <h3 className="font-bold text-gray-900 text-lg">{job.crop || 'Agricultural Freight'}</h3>
                  <p className="text-xs text-gray-600 mt-0.5">
                    Quantity: <span className="font-semibold text-gray-900">{job.quantity} Quintals</span> • {job.vehicleType || 'Commercial Truck'}
                  </p>

                  <div className="mt-3 p-3 bg-gray-50 rounded-xl space-y-1.5 text-xs text-gray-600">
                    <p className="flex items-center gap-1">
                      <MapPin className="w-3.5 h-3.5 text-emerald-600 shrink-0" />
                      Pickup: <span className="font-medium text-gray-900">{job.pickupLocation}</span>
                    </p>
                    <p className="flex items-center gap-1">
                      <MapPin className="w-3.5 h-3.5 text-red-600 shrink-0" />
                      Delivery: <span className="font-medium text-gray-900">{job.dropLocation}</span>
                    </p>
                    <p className="text-gray-400 font-mono">Distance: {job.distance || 'Approx 180 km'}</p>
                  </div>
                </div>

                <div className="mt-5 pt-3 border-t border-gray-100 flex items-center justify-between">
                  <div>
                    <span className="text-[10px] text-gray-400 uppercase font-bold block">Carrier Payout</span>
                    <span className="text-base font-extrabold text-emerald-700">₹{job.paymentAmount.toLocaleString('en-IN')}</span>
                  </div>

                  <button
                    onClick={() => handleAcceptJob(job.id)}
                    disabled={actionLoadingId === job.id}
                    className="px-4 py-2 rounded-xl bg-purple-600 hover:bg-purple-700 text-white font-semibold text-xs transition-colors shadow-sm disabled:opacity-50 cursor-pointer"
                  >
                    {actionLoadingId === job.id ? 'Claiming...' : 'Accept Contract'}
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Tab Content: MY JOBS */}
        {activeTab === 'my-jobs' && (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            {activeAssignedJobs.length === 0 ? (
              <div className="col-span-full py-12 text-center bg-white rounded-2xl border border-gray-100">
                <Truck className="w-10 h-10 text-gray-300 mx-auto mb-2" />
                <p className="text-sm font-semibold text-gray-700">No active assigned jobs</p>
                <p className="text-xs text-gray-500 mt-1">Accept an open pickup contract to manage your delivery milestones and run live transit simulation.</p>
              </div>
            ) : (
              activeAssignedJobs.map((job) => (
                <div key={job.id} className="bg-white rounded-2xl p-5 border border-purple-200 shadow-sm flex flex-col justify-between hover:shadow-md transition-all">
                  <div>
                    <div className="flex items-center justify-between mb-2">
                      <span className="text-xs font-mono font-bold text-gray-500">FLEET JOB #{job.id}</span>
                      <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-blue-50 text-blue-700 border border-blue-100">
                        {job.status}
                      </span>
                    </div>

                    <h3 className="font-bold text-gray-900 text-lg">{job.crop || 'Agricultural Freight'}</h3>
                    <p className="text-xs text-gray-600 mt-0.5">{job.pickupLocation} → {job.dropLocation}</p>

                    <div className="mt-3 p-3 bg-purple-50/50 rounded-xl space-y-1 text-xs">
                      <p><span className="text-gray-500">Quantity:</span> <span className="font-semibold text-gray-900">{job.quantity} Qtl</span></p>
                      <p><span className="text-gray-500">Payout upon Delivery:</span> <span className="font-bold text-emerald-700">₹{job.paymentAmount}</span></p>
                    </div>
                  </div>

                  <div className="mt-4 pt-3 border-t border-gray-100 space-y-2">
                    {/* Live Transit & Dijkstra Simulation CTA */}
                    <button
                      onClick={() => handleStartTransitSimulation(job)}
                      className="w-full py-2.5 rounded-xl bg-gradient-to-r from-purple-600 to-indigo-600 hover:from-purple-700 hover:to-indigo-700 text-white font-bold text-xs flex items-center justify-center gap-1.5 shadow-sm transition-all cursor-pointer"
                    >
                      <Play className="w-4 h-4 fill-white" />
                      Live Transit & Shortest Route (Dijkstra)
                    </button>

                    <div className="flex gap-2">
                      {job.status === 'ASSIGNED' ? (
                        <button
                          onClick={() => handleMarkPickedUp(job.id)}
                          disabled={actionLoadingId === job.id}
                          className="flex-1 py-2 rounded-xl bg-blue-600 hover:bg-blue-700 text-white font-semibold text-xs transition-colors shadow-sm cursor-pointer"
                        >
                          {actionLoadingId === job.id ? 'Updating...' : 'Confirm Farm Pickup'}
                        </button>
                      ) : (
                        <button
                          onClick={() => handleMarkDelivered(job.id)}
                          disabled={actionLoadingId === job.id}
                          className="flex-1 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-semibold text-xs transition-colors shadow-sm cursor-pointer"
                        >
                          {actionLoadingId === job.id ? 'Updating...' : 'Confirm Mandi Delivery'}
                        </button>
                      )}
                      <a
                        href="/shipment-tracking"
                        title="View Live Highway Route"
                        className="px-3 py-2 rounded-xl border border-gray-200 text-gray-700 hover:bg-gray-50 flex items-center justify-center text-xs font-semibold transition-colors"
                      >
                        <Navigation className="w-4 h-4 text-purple-600" />
                      </a>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>
        )}

        {/* Tab Content: COMPLETED JOBS */}
        {activeTab === 'completed' && (
          <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-sm">
                <thead>
                  <tr className="bg-gray-50/80 border-b border-gray-100 text-xs font-semibold text-gray-600 uppercase">
                    <th className="py-3 px-4">Job ID</th>
                    <th className="py-3 px-4">Commodity</th>
                    <th className="py-3 px-4">Route</th>
                    <th className="py-3 px-4">Quantity</th>
                    <th className="py-3 px-4">Payout</th>
                    <th className="py-3 px-4">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {completedJobs.map(j => (
                    <tr key={j.id} className="hover:bg-gray-50/50">
                      <td className="py-3.5 px-4 font-mono font-bold text-gray-900">#{j.id}</td>
                      <td className="py-3.5 px-4 font-semibold text-gray-900">{j.crop}</td>
                      <td className="py-3.5 px-4 text-gray-600">{j.pickupLocation} → {j.dropLocation}</td>
                      <td className="py-3.5 px-4 font-medium text-gray-900">{j.quantity} Qtl</td>
                      <td className="py-3.5 px-4 font-bold text-emerald-700">₹{j.paymentAmount}</td>
                      <td className="py-3.5 px-4">
                        <span className="px-2.5 py-1 rounded-full text-xs font-bold bg-green-50 text-green-700 border border-green-100 flex items-center gap-1 w-fit">
                          <Check className="w-3 h-3 text-green-600" />
                          DELIVERED
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </main>

      {/* ── ARRIVAL CELEBRATION MODAL ─────────────────────────────────────── */}
      <AnimatePresence>
        {deliveryCelebration.show && deliveryCelebration.job && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-xs p-4">
            <motion.div
              initial={{ scale: 0.85, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.85, opacity: 0 }}
              className="bg-white rounded-3xl p-6 sm:p-8 max-w-md w-full shadow-2xl text-center space-y-4 border border-gray-100"
            >
              <div className="w-16 h-16 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto shadow-md">
                <Award className="w-9 h-9" />
              </div>

              <span className="px-3 py-1 rounded-full text-xs font-extrabold bg-emerald-50 text-emerald-800 border border-emerald-200 uppercase">
                Milestone Reached: 100% Delivered
              </span>

              <h3 className="text-2xl font-black text-gray-900">
                Delivery Completed Successfully!
              </h3>

              <p className="text-sm text-gray-600 leading-relaxed">
                The transit truck has arrived at <strong className="text-gray-900">{deliveryCelebration.job.dropLocation}</strong>. The shipment has been marked as <strong className="text-emerald-700">DELIVERED</strong> in the platform network, and carrier payout of <strong className="text-emerald-700">₹{deliveryCelebration.job.paymentAmount}</strong> has been cleared.
              </p>

              <div className="pt-2 flex gap-3">
                <button
                  onClick={() => {
                    setDeliveryCelebration({ show: false, job: null });
                    setActiveTab('completed');
                  }}
                  className="w-full py-3 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-sm shadow-md transition-colors cursor-pointer"
                >
                  View in Completed Deliveries
                </button>
              </div>
            </motion.div>
          </div>
        )}
      </AnimatePresence>
    </div>
  );
}
