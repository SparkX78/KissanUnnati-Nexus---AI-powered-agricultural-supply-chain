import { useEffect, useRef, useState } from 'react';
import { motion } from 'motion/react';
import { Truck, Navigation, MapPin, Layers, Zap, Info } from 'lucide-react';
import type { RouteOptimizationResult } from '@/lib/api-client';

// Fallback coordinate dictionary for Indian agricultural hubs (WGS84 Lat, Lng)
export const CITY_COORDINATES: Record<string, [number, number]> = {
  'Ludhiana': [30.9010, 75.8573],
  'Jalandhar': [31.3260, 75.5762],
  'Ambala': [30.3782, 76.7767],
  'Karnal': [29.6857, 76.9905],
  'Delhi': [28.7041, 77.1025],
  'Azadpur': [28.7161, 77.1729],
  'Agra': [27.1767, 78.0081],
  'Mathura': [27.4924, 77.6737],
  'Jaipur': [26.9124, 75.7873],
  'Kota': [25.2138, 75.8648],
  'Indore': [22.7196, 75.8577],
  'Ahmedabad': [23.0225, 72.5714],
  'Rajkot': [22.3039, 70.8022],
  'Lasalgaon': [20.1437, 74.2272],
  'Nashik': [19.9975, 73.7898],
  'Mumbai': [19.0760, 72.8777],
  'Vashi': [19.0771, 72.9986],
  'Pune': [18.5204, 73.8567],
  'Nagpur': [21.1458, 79.0882],
  'Latur': [18.4088, 76.5604],
  'Hyderabad': [17.3850, 78.4867],
  'Kolar': [13.1367, 78.1292],
  'Bengaluru': [12.9716, 77.5946],
  'Chennai': [13.0827, 80.2707],
};

export const resolveCoords = (place: string): [number, number] => {
  if (!place) return [28.7041, 77.1025];
  for (const [city, coord] of Object.entries(CITY_COORDINATES)) {
    if (place.toLowerCase().includes(city.toLowerCase()) || city.toLowerCase().includes(place.toLowerCase())) {
      return coord;
    }
  }
  return [28.7041, 77.1025]; // Default Delhi
};

interface RouteMapProps {
  origin: string;
  destination: string;
  status?: string;
  vehicleNo?: string;
  logisticsPartner?: string;
  routeData?: RouteOptimizationResult | null;
  currentLat?: number;
  currentLng?: number;
  dijkstraPathText?: string;
  dijkstraTimeMinutes?: number;
}

export function RouteMap({
  origin,
  destination,
  status = 'In Transit',
  vehicleNo = 'DL-01-AG-8822',
  logisticsPartner = 'Kisan Freight Corridors',
  routeData,
  currentLat,
  currentLng,
  dijkstraPathText,
  dijkstraTimeMinutes,
}: RouteMapProps) {
  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapInstanceRef = useRef<any>(null);
  const truckMarkerRef = useRef<any>(null);
  const [viewMode, setViewMode] = useState<'osm' | 'schematic'>('osm');
  const [leafletAvailable, setLeafletAvailable] = useState<boolean>(false);

  const startCoord = CITY_COORDINATES[origin] || resolveCoords(origin);
  const endCoord = CITY_COORDINATES[destination] || resolveCoords(destination);

  // Initialize or update Leaflet Map
  useEffect(() => {
    const L = (window as any).L;
    if (!L || !mapContainerRef.current) {
      return;
    }

    setLeafletAvailable(true);

    if (mapInstanceRef.current) {
      mapInstanceRef.current.remove();
      mapInstanceRef.current = null;
      truckMarkerRef.current = null;
    }

    try {
      const map = L.map(mapContainerRef.current).setView([22.5, 78.5], 5);
      mapInstanceRef.current = map;

      // Real OpenStreetMap Tile Layer
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
        maxZoom: 18,
      }).addTo(map);

      // Determine Polyline Coordinates
      let polyCoords: [number, number][] = [];
      if (routeData?.geometry && routeData.geometry.length > 0) {
        polyCoords = routeData.geometry.map(g => [g[0], g[1]]);
      } else if (routeData?.waypoints && routeData.waypoints.length > 0) {
        polyCoords = routeData.waypoints.map(w => [w.latitude, w.longitude]);
      } else {
        polyCoords = [startCoord, endCoord];
      }

      // Draw Main Route Polyline
      L.polyline(polyCoords, {
        color: '#16a34a',
        weight: 5,
        opacity: 0.85,
        dashArray: status === 'DELIVERED' || status === 'Delivered' ? undefined : '8, 8',
      }).addTo(map);

      // Draw Origin Marker
      L.circleMarker(startCoord, {
        radius: 8,
        fillColor: '#22c55e',
        color: '#ffffff',
        weight: 2,
        fillOpacity: 1,
      }).addTo(map).bindPopup(`<b>Origin Hub:</b><br/>${origin}`);

      // Draw Destination Marker
      L.circleMarker(endCoord, {
        radius: 8,
        fillColor: '#ef4444',
        color: '#ffffff',
        weight: 2,
        fillOpacity: 1,
      }).addTo(map).bindPopup(`<b>Destination Mandi:</b><br/>${destination}`);

      // Create animated truck marker
      const initialLat = currentLat || startCoord[0];
      const initialLng = currentLng || startCoord[1];

      const truckIcon = L.divIcon({
        className: 'truck-marker-icon',
        html: `<div style="background-color:#0284c7; color:#fff; padding:6px; border-radius:50%; box-shadow:0 0 12px rgba(2,132,199,0.9); display:flex; align-items:center; justify-content:center; transform:scale(1.1);">
                 <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2"/><path d="M15 18H9"/><path d="M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.62l-3.48-4.35A1 1 0 0 0 17.52 8H14"/><circle cx="17" cy="18" r="2"/><circle cx="7" cy="18" r="2"/></svg>
               </div>`,
        iconSize: [32, 32],
        iconAnchor: [16, 16],
      });

      truckMarkerRef.current = L.marker([initialLat, initialLng], { icon: truckIcon })
        .addTo(map)
        .bindPopup(`<b>Transit Unit:</b> ${vehicleNo}<br/><b>Carrier:</b> ${logisticsPartner}<br/><b>Status:</b> ${status}`);

      // Fit map view to bounds
      const bounds = L.latLngBounds(polyCoords);
      map.fitBounds(bounds, { padding: [50, 50] });

    } catch (e) {
      console.warn('Leaflet map initialization fallback:', e);
    }

    return () => {
      if (mapInstanceRef.current) {
        mapInstanceRef.current.remove();
        mapInstanceRef.current = null;
        truckMarkerRef.current = null;
      }
    };
  }, [origin, destination, routeData]);

  // Smooth position updates for animated truck without recreating map
  useEffect(() => {
    if (truckMarkerRef.current && currentLat && currentLng) {
      truckMarkerRef.current.setLatLng([currentLat, currentLng]);
    }
  }, [currentLat, currentLng]);

  return (
    <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
      {/* Header Controls */}
      <div className="px-5 py-4 border-b border-gray-100 flex flex-wrap items-center justify-between gap-3 bg-gray-50/50">
        <div>
          <div className="flex items-center gap-2">
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800">
              <span className="w-1.5 h-1.5 rounded-full bg-emerald-500 animate-pulse" />
              {status.toUpperCase()}
            </span>
            <span className="text-xs text-gray-400 font-mono">{vehicleNo}</span>
          </div>
          <h3 className="text-base font-semibold text-gray-900 mt-0.5">
            {origin} <span className="text-gray-400">→</span> {destination}
          </h3>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {dijkstraPathText && (
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-lg text-xs font-semibold bg-emerald-50 text-emerald-800 border border-emerald-200">
              <Zap className="w-3.5 h-3.5 text-emerald-600" />
              Fastest Dijkstra Route: <span className="font-mono text-emerald-900">{dijkstraPathText}</span>
              {dijkstraTimeMinutes ? ` (${dijkstraTimeMinutes} mins)` : ''}
            </span>
          )}
          {routeData && !dijkstraPathText && (
            <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-medium bg-blue-50 text-blue-700 border border-blue-100">
              <Zap className="w-3.5 h-3.5 text-blue-500" />
              {routeData.totalDistanceKm} km • ~{routeData.estimatedDurationHours} hrs
            </span>
          )}
          <button
            onClick={() => setViewMode(viewMode === 'osm' ? 'schematic' : 'osm')}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-medium rounded-lg border border-gray-200 bg-white hover:bg-gray-50 text-gray-700 transition-colors shadow-2xs"
          >
            <Layers className="w-3.5 h-3.5 text-gray-500" />
            {viewMode === 'osm' ? 'Schematic View' : 'OpenStreetMap'}
          </button>
        </div>
      </div>

      {/* Map Display Viewport */}
      <div className="relative">
        {viewMode === 'osm' ? (
          <div
            ref={mapContainerRef}
            className="w-full h-[400px] bg-gray-100 z-0"
            style={{ minHeight: '380px' }}
          />
        ) : (
          /* Schematic Diagram View */
          <div className="w-full h-[400px] bg-slate-900 p-6 flex flex-col justify-between relative overflow-hidden">
            <div className="absolute inset-0 opacity-10 bg-[radial-gradient(#22c55e_1px,transparent_1px)] [background-size:16px_16px]" />
            <div className="relative z-10 flex justify-between items-center text-xs text-slate-400 font-mono">
              <span>ALGORITHM: {routeData?.algorithm || 'DIJKSTRA_HIGHWAY_CORRIDOR'}</span>
              <span>PROVIDER: {routeData?.trafficProvider || 'OSRM_HIGHWAY_PROFILE'}</span>
            </div>

            <div className="relative z-10 flex items-center justify-between px-8 py-12">
              <div className="flex flex-col items-center">
                <div className="w-12 h-12 rounded-full bg-emerald-500/20 border-2 border-emerald-500 flex items-center justify-center text-emerald-400 font-bold text-sm shadow-[0_0_15px_rgba(34,197,94,0.3)]">
                  SRC
                </div>
                <span className="text-sm font-semibold text-white mt-2">{origin}</span>
                <span className="text-xs text-slate-400 font-mono">{startCoord[0]}°N, {startCoord[1]}°E</span>
              </div>

              <div className="flex-1 mx-6 relative">
                <div className="h-1 bg-slate-800 rounded-full overflow-hidden">
                  <div className="h-full bg-gradient-to-r from-emerald-500 via-sky-500 to-emerald-400 w-3/4 animate-pulse" />
                </div>
                <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 px-3 py-1 rounded-full bg-slate-800 border border-slate-700 text-xs text-sky-400 font-mono shadow-md">
                  {routeData?.totalDistanceKm || '450'} km
                </div>
              </div>

              <div className="flex flex-col items-center">
                <div className="w-12 h-12 rounded-full bg-red-500/20 border-2 border-red-500 flex items-center justify-center text-red-400 font-bold text-sm shadow-[0_0_15px_rgba(239,68,68,0.3)]">
                  DEST
                </div>
                <span className="text-sm font-semibold text-white mt-2">{destination}</span>
                <span className="text-xs text-slate-400 font-mono">{endCoord[0]}°N, {endCoord[1]}°E</span>
              </div>
            </div>

            <div className="relative z-10 flex flex-wrap gap-2 items-center justify-between text-xs text-slate-400 border-t border-slate-800 pt-3">
              <span className="text-slate-300">Carrier: {logisticsPartner}</span>
              <span className="text-slate-300">Est. Fuel Cost: ₹{routeData?.estimatedFuelCostInr || '9,200'}</span>
            </div>
          </div>
        )}

        {/* Floating Congestion & Quality Pill */}
        <div className="absolute bottom-3 left-3 z-10 bg-white/95 backdrop-blur-md px-3 py-1.5 rounded-lg border border-gray-200/80 shadow-md flex items-center gap-2 text-xs">
          <Info className="w-3.5 h-3.5 text-emerald-600" />
          <span className="text-gray-600">
            {routeData?.notes || 'Live OpenStreetMap highway corridor with verified WGS84 coordinates.'}
          </span>
        </div>
      </div>
    </div>
  );
}

export default RouteMap;
