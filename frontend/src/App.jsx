import React from 'react';
import { Routes, Route } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { FavoritesProvider } from './context/FavoritesContext';
import { LanguageProvider } from './context/LanguageContext';
import HomePage from './pages/HomePage';
import SearchResultsPage from './pages/SearchResultsPage';
import PropertyDetailsPage from './pages/PropertyDetailsPage';
import LoginPage from './pages/LoginPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import RegisterPage from './pages/RegisterPage';
import MessagesPage from './pages/MessagesPage';
import ClientProfilePage from './pages/ClientProfilePage';
import FavoritesPage from './pages/FavoritesPage';
import ClientReservationsPage from './pages/ClientReservationsPage';
import ClientReviewsPage from './pages/ClientReviewsPage';
import AgencyProfilePage from './pages/AgencyProfilePage';
import AgencyDashboard from './pages/AgencyDashboard';
import ClientDashboard from './pages/ClientDashboard';
import AdminDashboard from './pages/AdminDashboard';
import AdminStats from './components/admin/AdminStats';
import AdminUsers from './components/admin/AdminUsers';
import AdminProperties from './components/admin/AdminProperties';
import AdminPendingListings from './components/admin/AdminPendingListings';
import AdminReports from './components/admin/AdminReports';
import AdminSupport from './components/admin/AdminSupport';
import PublicProfilePage from './pages/PublicProfilePage';
import { HelpPage, ContactPage, TermsPage, AboutPage } from './pages/SupportPages';
import ProtectedRoute from './components/ProtectedRoute';
import ScrollToTop from './components/utils/ScrollToTop';

function App() {
  return (
    <LanguageProvider><AuthProvider>
      <FavoritesProvider>
      <ScrollToTop />
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/aide" element={<HelpPage />} />
        <Route path="/contact" element={<ContactPage />} />
        <Route path="/conditions" element={<TermsPage />} />
        <Route path="/a-propos" element={<AboutPage />} />
        <Route path="/properties" element={<SearchResultsPage />} />
        <Route path="/properties/:id" element={<PropertyDetailsPage />} />
        <Route path="/vendeurs/:id" element={<PublicProfilePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/client/favorites" element={<ProtectedRoute requiredRole="CLIENT"><FavoritesPage /></ProtectedRoute>} />
        <Route path="/client/reservations" element={<ProtectedRoute requiredRole="CLIENT"><ClientReservationsPage /></ProtectedRoute>} />
        <Route path="/client/reviews" element={<ProtectedRoute requiredRole="CLIENT"><ClientReviewsPage /></ProtectedRoute>} />
        <Route
          path="/messages"
          element={
            <ProtectedRoute>
              <MessagesPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/profile/client"
          element={
            <ProtectedRoute requiredRole="CLIENT">
              <ClientProfilePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/client/dashboard"
          element={
            <ProtectedRoute requiredRole="CLIENT">
              <ClientDashboard />
            </ProtectedRoute>
          }
        />
        <Route
          path="/profile/agency"
          element={
            <ProtectedRoute requiredRole="PROFESSIONAL">
              <AgencyProfilePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/agency/dashboard"
          element={
            <ProtectedRoute requiredRole="PROFESSIONAL">
              <AgencyDashboard />
            </ProtectedRoute>
          }
        />

        {/* Routes Espace Administrateur */}
        <Route
          path="/admin"
          element={
            <ProtectedRoute requiredRole="ADMIN">
              <AdminDashboard />
            </ProtectedRoute>
          }
        >
          <Route index element={<AdminStats />} />
          <Route path="users" element={<AdminUsers />} />
          <Route path="properties" element={<AdminProperties />} />
          <Route path="pending-listings" element={<AdminPendingListings />} />
          <Route path="reports" element={<AdminReports />} />
          <Route path="support" element={<AdminSupport />} />
        </Route>
      </Routes>
      </FavoritesProvider>
    </AuthProvider></LanguageProvider>
  );
}

export default App;

