import React from 'react';
import Header from '../components/Header';
import Footer from '../components/Footer';
import ClientReviewsList from '../components/client/ClientReviewsList';
import { useAuth } from '../context/AuthContext';

export default function ClientReviewsPage() {
  const { user } = useAuth();
  return <div className="urbanet-app-root">
    <Header />
    <main className="profile-page-main"><div className="urbanet-container">
      <section className="client-reviews-section"><ClientReviewsList clientId={user?.id} /></section>
    </div></main>
    <Footer />
  </div>;
}
