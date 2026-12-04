import React from 'react';
import Header from '../components/Header';
import Footer from '../components/Footer';
import ClientBookings from '../components/client/ClientBookings';

export default function ClientReservationsPage() {
  return <div className="urbanet-app-root">
    <Header />
    <main className="profile-page-main"><div className="urbanet-container">
      <section className="client-reservations-section"><ClientBookings /></section>
    </div></main>
    <Footer />
  </div>;
}
