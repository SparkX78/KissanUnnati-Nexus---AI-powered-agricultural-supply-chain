import { RouteObject } from 'react-router-dom';
import { lazy } from 'react';
import HomePage from './pages/index';
import ProtectedRoute from './components/ProtectedRoute';

// Lazy load components for code splitting (except HomePage for instant loading)
const NotFoundPage       = lazy(() => import('./pages/_404'));
const LoginPage          = lazy(() => import('./pages/login'));
const FarmerDashboard    = lazy(() => import('./pages/farmer-dashboard'));
const OwnerDashboard     = lazy(() => import('./pages/owner-dashboard'));
const ShipmentTracking   = lazy(() => import('./pages/shipment-tracking'));
const AboutPage          = lazy(() => import('./pages/about'));
const ContactPage        = lazy(() => import('./pages/contact'));
const PostProduce        = lazy(() => import('./pages/post-produce'));
const SellerMarketplace  = lazy(() => import('./pages/seller-marketplace'));
const TransportJobs      = lazy(() => import('./pages/transport-jobs'));
const AdminDashboard     = lazy(() => import('./pages/admin-dashboard'));

export const routes: RouteObject[] = [
  { path: '/',                    element: <HomePage /> },
  { path: '/login',               element: <LoginPage /> },
  { path: '/farmer-dashboard',    element: <ProtectedRoute><FarmerDashboard /></ProtectedRoute> },
  { path: '/owner-dashboard',     element: <ProtectedRoute><OwnerDashboard /></ProtectedRoute> },
  { path: '/admin-dashboard',     element: <ProtectedRoute><AdminDashboard /></ProtectedRoute> },
  { path: '/shipment-tracking',   element: <ProtectedRoute><ShipmentTracking /></ProtectedRoute> },
  { path: '/about',               element: <AboutPage /> },
  { path: '/contact',             element: <ContactPage /> },
  { path: '/post-produce',        element: <ProtectedRoute><PostProduce /></ProtectedRoute> },
  { path: '/seller-marketplace',  element: <ProtectedRoute><SellerMarketplace /></ProtectedRoute> },
  { path: '/transport-jobs',      element: <ProtectedRoute><TransportJobs /></ProtectedRoute> },
  { path: '*',                    element: <NotFoundPage /> },
];

// Types for type-safe navigation
export type Path =
  | '/'
  | '/login'
  | '/farmer-dashboard'
  | '/owner-dashboard'
  | '/admin-dashboard'
  | '/shipment-tracking'
  | '/about'
  | '/contact'
  | '/post-produce'
  | '/seller-marketplace'
  | '/transport-jobs';

export type Params = Record<string, string | undefined>;
