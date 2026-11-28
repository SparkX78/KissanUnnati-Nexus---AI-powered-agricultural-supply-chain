function resolveApiBase(): string {
  if (typeof window !== 'undefined' && window.location?.hostname) {
    if (window.location.hostname !== 'localhost' && window.location.hostname !== '127.0.0.1') {
      return `${window.location.protocol}//${window.location.hostname}:8085`;
    }
  }
  if (import.meta.env.VITE_API_BASE_URL) {
    return import.meta.env.VITE_API_BASE_URL.replace(/\/$/, '');
  }
  return 'http://localhost:8085';
}

const API_BASE = resolveApiBase();
const API_PREFIX = '/api/v1';

export type ApiAuthResponse = {
  token?: string;
  refreshToken?: string;
  expiresIn?: number;
  user?: { id?: number; email: string; firstName: string; lastName: string; role: string; location?: string; state?: string; companyName?: string };
  message?: string;
};
export type AuthenticatedResponse = ApiAuthResponse & {
  token: string;
  refreshToken: string;
  user: NonNullable<ApiAuthResponse['user']>;
};

const ACCESS_TOKEN_KEY = 'kisanunnati.access-token';
const REFRESH_TOKEN_KEY = 'kisanunnati.refresh-token';
const USER_KEY = 'kisanunnati.user';
const SESSION_VERSION_KEY = 'kisanunnati.session-version';
const SESSION_VERSION = '4';

export function getAccessToken() {
  return sessionStorage.getItem(SESSION_VERSION_KEY) === SESSION_VERSION ? sessionStorage.getItem(ACCESS_TOKEN_KEY) : null;
}
export function getCurrentUser(): ApiAuthResponse['user'] | null {
  if (sessionStorage.getItem(SESSION_VERSION_KEY) !== SESSION_VERSION) return null;
  const value = sessionStorage.getItem(USER_KEY);
  if (!value) return null;
  try { return JSON.parse(value) as ApiAuthResponse['user']; } catch { return null; }
}
export function saveSession(auth: AuthenticatedResponse) {
  sessionStorage.setItem(ACCESS_TOKEN_KEY, auth.token);
  sessionStorage.setItem(REFRESH_TOKEN_KEY, auth.refreshToken);
  sessionStorage.setItem(USER_KEY, JSON.stringify(auth.user));
  sessionStorage.setItem(SESSION_VERSION_KEY, SESSION_VERSION);
}
export function clearSession() {
  sessionStorage.removeItem(ACCESS_TOKEN_KEY);
  sessionStorage.removeItem(REFRESH_TOKEN_KEY);
  sessionStorage.removeItem(USER_KEY);
  sessionStorage.removeItem(SESSION_VERSION_KEY);
}

export async function apiRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const token = getAccessToken();
  const headers = new Headers(init.headers);
  if (init.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json');
  if (token) headers.set('Authorization', `Bearer ${token}`);
  const response = await fetch(`${API_BASE}${API_PREFIX}${path}`, { ...init, headers });
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const body = await response.json();
      message = body.message || body.error || message;
    } catch { /* keep status based message */ }
    throw new Error(message);
  }
  if (response.status === 204 || response.status === 205) return undefined as T;
  const body = await response.text();
  return body.trim() ? JSON.parse(body) as T : undefined as T;
}

// ── Authentication ────────────────────────────────────────────────────────────

export async function login(email: string, password: string) {
  return apiRequest<AuthenticatedResponse>('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) });
}

export async function register(input: {
  email: string; password: string; phone: string; firstName: string; lastName: string;
  companyName?: string; location: string; state: string; role: string;
}) {
  return apiRequest<ApiAuthResponse>('/auth/register', { method: 'POST', body: JSON.stringify(input) });
}

export async function verifyEmail(email: string, otp: string) {
  return apiRequest<ApiAuthResponse>('/auth/verify-email', { method: 'POST', body: JSON.stringify({ email, otp }) });
}

export async function resendEmailVerification(email: string) {
  return apiRequest<ApiAuthResponse>(`/auth/resend-verification?email=${encodeURIComponent(email)}`, { method: 'POST' });
}

// ── Produce Listings ─────────────────────────────────────────────────────────

export type ProduceListingRecord = {
  id: number; farmerId: number; farmerName: string; farmerLocation?: string; crop: string;
  variety?: string; category: string; quantityAvailable: number; unit: string; askingPrice: number;
  description?: string; certifiedOrganic?: boolean; quality: string; harvestDate: string; availableFrom: string; location?: string;
  status: string; offersCount?: number; createdAt?: string;
};

export async function getMyProduceListings() {
  return apiRequest<{ content: ProduceListingRecord[] }>('/produce-listings/my-listings?size=100&sort=createdAt,desc');
}
export async function getAvailableProduceListings() {
  return apiRequest<{ content: ProduceListingRecord[] }>('/produce-listings?size=100&sort=createdAt,desc');
}
export async function createProduceListing(input: Omit<ProduceListingRecord, 'id' | 'farmerId' | 'farmerName' | 'farmerLocation' | 'offersCount' | 'createdAt' | 'status'>) {
  return apiRequest<ProduceListingRecord>('/produce-listings', { method: 'POST', body: JSON.stringify(input) });
}
export async function deleteProduceListing(id: string | number) {
  return apiRequest<void>(`/produce-listings/${encodeURIComponent(id)}`, { method: 'DELETE' });
}

// ── Genuine Market Prices (AGMARKNET) ──────────────────────────────────────────

export type MarketPriceRecord = {
  id: number;
  crop: string;
  variety?: string;
  price: number;
  unit?: string;
  priceChange?: number;
  mandi?: string;
  district?: string;
  state?: string;
  minPrice?: number;
  maxPrice?: number;
  modalPrice?: number;
  source?: string;
  arrivalDate?: string;
  lastUpdated?: string;
};

export async function getAllMarketPrices() {
  return apiRequest<MarketPriceRecord[]>('/market-prices');
}
export async function getMarketPricesByCrop(crop: string) {
  return apiRequest<MarketPriceRecord[]>(`/market-prices/crop/${encodeURIComponent(crop)}`);
}
export async function getMarketPriceHistory(crop: string) {
  return apiRequest<MarketPriceRecord[]>(`/market-prices/history/${encodeURIComponent(crop)}`);
}
export async function getDistinctCrops() {
  return apiRequest<string[]>('/market-prices/crops');
}

export type PriceForecastPoint = {
  date: string;
  price: number;
  lowerBound?: number;
  upperBound?: number;
  isProjected?: boolean;
};

export type PriceForecastResponse = {
  crop: string;
  variety?: string;
  mandi?: string;
  state?: string;
  currentPrice: number;
  predictedPrice: number;
  priceChangePercent: number;
  momentumIndex: number;
  riskIndex: number;
  confidenceScore: number;
  strategyRecommendation: 'HOLD' | 'SELL NOW' | 'MONITOR' | string;
  recommendationReason: string;
  historicalSeries: PriceForecastPoint[];
  forecastSeries: PriceForecastPoint[];
  featureImportance: Record<string, number>;
  forecastNarrative: string;
  bulletPoints: string[];
};

export async function getPriceForecast(params: {
  crop?: string;
  mandi?: string;
  state?: string;
  horizonDays?: number;
  temperatureAdjustment?: number;
  rainfallProjection?: number;
  transportDifficulty?: number;
}) {
  return apiRequest<PriceForecastResponse>('/market-prices/forecast', {
    method: 'POST',
    body: JSON.stringify(params),
  });
}

// ── Seller Offers (Procurement Requests) ──────────────────────────────────────

export type SellerOfferRecord = {
  id: number;
  listingId: number;
  crop?: string;
  sellerId: number;
  sellerName?: string;
  sellerCompany?: string;
  quantity: number;
  offeredPrice: number;
  totalAmount: number;
  deliveryLocation?: string;
  message?: string;
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED';
  createdAt?: string;
};

export async function getMyOffers() {
  return apiRequest<{ content: SellerOfferRecord[] }>('/seller-offers/my-offers?size=100&sort=createdAt,desc');
}
export async function getFarmerIncomingOffers() {
  return apiRequest<{ content: SellerOfferRecord[] }>('/seller-offers/incoming?size=100&sort=createdAt,desc');
}
export async function createSellerOffer(input: {
  listingId: number;
  quantity: number;
  offeredPrice: number;
  deliveryLocation?: string;
  message?: string;
}) {
  return apiRequest<SellerOfferRecord>('/seller-offers', { method: 'POST', body: JSON.stringify(input) });
}
export async function acceptOffer(offerId: number) {
  return apiRequest<SellerOfferRecord>(`/seller-offers/${offerId}/accept`, { method: 'POST' });
}
export async function rejectOffer(offerId: number) {
  return apiRequest<SellerOfferRecord>(`/seller-offers/${offerId}/reject`, { method: 'POST' });
}

// ── Shipments & Real Tracking ────────────────────────────────────────────────

export type ShipmentRecord = {
  id: number;
  transportJobId?: number;
  referenceNumber: string;
  crop?: string;
  quantity: number;
  unit?: string;
  origin: string;
  destination: string;
  status: string;
  logisticsPartner?: string;
  vehicleNumber?: string;
  dispatchDate: string;
  expectedDelivery: string;
  actualDelivery?: string;
  buyerName?: string;
  amount?: number;
  currentLat?: number;
  currentLng?: number;
  estimatedHoursRemaining?: number;
  routeSummary?: string;
  events?: Array<{
    id: number;
    status: string;
    location: string;
    latitude?: number;
    longitude?: number;
    description: string;
    eventTime: string;
  }>;
};

export async function getAllShipments() {
  return apiRequest<ShipmentRecord[]>('/shipments/all');
}
export async function getShipmentByRef(ref: string) {
  return apiRequest<ShipmentRecord>(`/shipments/reference/${encodeURIComponent(ref)}`);
}
export async function updateShipmentStatus(id: number, status: string) {
  return apiRequest<ShipmentRecord>(`/shipments/${id}/status?status=${encodeURIComponent(status)}`, { method: 'PUT' });
}

// ── Transport Jobs ────────────────────────────────────────────────────────────

export type TransportJobRecord = {
  id: number;
  listingId: number;
  crop?: string;
  quantity: number;
  pickupLocation: string;
  dropLocation: string;
  scheduledDate: string;
  paymentAmount: number;
  status: 'OPEN' | 'ASSIGNED' | 'PICKED_UP' | 'DELIVERED';
  assignedTo?: number;
  assignedPartnerName?: string;
  vehicleType?: string;
  vehicleNumber?: string;
  distance?: string;
};

export async function getOpenTransportJobs() {
  return apiRequest<{ content: TransportJobRecord[] }>('/transport-jobs/open?size=100');
}
export async function getMyTransportJobs() {
  return apiRequest<{ content: TransportJobRecord[] }>('/transport-jobs/my-jobs?size=100');
}
export async function acceptTransportJob(id: number) {
  return apiRequest<TransportJobRecord>(`/transport-jobs/${id}/assign`, { method: 'POST' });
}
export async function markJobPickedUp(id: number) {
  return apiRequest<TransportJobRecord>(`/transport-jobs/${id}/pickup`, { method: 'POST' });
}
export async function markJobDelivered(id: number) {
  return apiRequest<TransportJobRecord>(`/transport-jobs/${id}/deliver`, { method: 'POST' });
}

// ── Route Optimization ────────────────────────────────────────────────────────

export type RouteOptimizationResult = {
  source: string;
  destination: string;
  totalDistanceKm: number;
  estimatedDurationHours: number;
  estimatedFuelCostInr: number;
  path: string[];
  waypoints: Array<{ name: string; latitude: number; longitude: number; cumulativeDistanceKm: number }>;
  geometry?: Array<[number, number]>;
  algorithm: string;
  reachable: boolean;
  notes: string;
  trafficProvider?: string;
  liveTrafficApplied?: boolean;
  congestionLevel?: string;
  trafficDelayMinutes?: number;
  alternativeRoutes?: Array<{
    name: string;
    distanceKm: number;
    durationHours: number;
    fuelCostInr: number;
    congestionLevel: string;
  }>;
};

export async function optimizeRoute(input: {
  source: string;
  destination: string;
  sourceLat?: number;
  sourceLng?: number;
  destLat?: number;
  destLng?: number;
  routingPreference?: string;
}) {
  return apiRequest<RouteOptimizationResult>('/logistics/routes/optimize', {
    method: 'POST',
    body: JSON.stringify(input),
  });
}
export async function getAvailableHubs() {
  return apiRequest<string[]>('/logistics/routes/hubs');
}

export type TrafficShortestPathResult = {
  reachable: boolean;
  source: number;
  destination: number;
  sourceName: string;
  destinationName: string;
  path: number[];
  hubPath: string[];
  totalTravelTimeMinutes: number;
  totalTravelTimeHours: number;
  routeDescription: string;
  algorithm: string;
  geometry?: Array<[number, number]>;
};

export async function getTrafficShortestPath(input: {
  source?: number;
  destination?: number;
  sourceName?: string;
  destinationName?: string;
}) {
  return apiRequest<TrafficShortestPathResult>('/logistics/routes/traffic-shortest-path', {
    method: 'POST',
    body: JSON.stringify(input),
  });
}

// ── AI Supplier Matching & Assistant ──────────────────────────────────────────

export type SemanticSupplierMatch = {
  listingId: number; farmerName: string; crop: string; variety?: string; quality?: string;
  askingPrice: number; quantityAvailable: number; unit: string; location?: string;
  description?: string; certifiedOrganic: boolean; harvestDate?: string; availableFrom?: string;
  matchScore: number; semanticSimilarity: number; reasons: string[];
};

export async function semanticSupplierSearch(input: {
  query: string; commodity?: string; requiredQuantity?: number; unit?: string; maxBudgetPrice?: number;
  qualityGrade?: string; preferredLocation?: string;
}) {
  return apiRequest<{
    requirements: any;
    embeddingModel: string;
    results: SemanticSupplierMatch[];
  }>('/procurement/semantic-search', {
    method: 'POST',
    body: JSON.stringify(input),
  });
}

export async function askAiAssistant(query: string) {
  return apiRequest<{ answer: string; data?: any; source?: string }>('/ai/assistant', {
    method: 'POST',
    body: JSON.stringify({ query }),
  });
}

// ── Admin Analytics ───────────────────────────────────────────────────────────

export type AdminStats = {
  totalUsers: number;
  totalFarmers: number;
  totalBuyers: number;
  totalLogisticsPartners: number;
  totalListings: number;
  totalOffers: number;
  totalShipments: number;
  activeShipments: number;
  deliveredShipments: number;
  totalGrossMerchandiseValue: number;
  usersByState: Record<string, number>;
  recentUsers: Array<{
    id: number;
    email: string;
    firstName: string;
    lastName: string;
    role: string;
    location: string;
    state: string;
    isActive: boolean;
    createdAt: string;
  }>;
};

export async function getAdminStats() {
  return apiRequest<AdminStats>('/admin/stats');
}
export async function getAllUsers() {
  return apiRequest<AdminStats['recentUsers']>('/admin/users');
}
export async function toggleUserStatus(userId: number, active: boolean) {
  return apiRequest<void>(`/admin/users/${userId}/status?active=${active}`, { method: 'PUT' });
}

// ── Notifications ─────────────────────────────────────────────────────────────

export type NotificationItem = {
  id: string;
  type: string;
  title: string;
  message: string;
  read: boolean;
  timestamp: string;
};

export async function getMyNotifications() {
  return apiRequest<NotificationItem[]>('/notifications');
}
export async function markNotificationRead(id: string) {
  return apiRequest<void>(`/notifications/${encodeURIComponent(id)}/read`, { method: 'PUT' });
}

export async function checkHealth() {
  const response = await fetch(`${API_BASE}/health`);
  if (!response.ok) throw new Error('Health check failed');
  return response.json();
}
