import React from 'react';
import Header from '../components/Header';
import Footer from '../components/Footer';
import PropertyCard from '../components/PropertyCard';
import { useFavorites } from '../context/FavoritesContext';
import { useLanguage } from '../context/LanguageContext';

export default function FavoritesPage() {
  const { favorites, loading, error, refresh } = useFavorites();
  const { language, t } = useLanguage();
  return <div className="urbanet-app-root">
    <Header />
    <main className="profile-page-main"><div className="urbanet-container">
      <section className="profile-card favorites-page" lang={language} dir={language === 'ar' ? 'rtl' : 'ltr'}>
        <h1 className="card-section-title">{t('favorites')}</h1>
        <p className="card-section-desc">{t('favoritesIntro')}</p>
        {error && <div className="agency-alert-error" role="alert">{error} <button type="button" onClick={refresh}>{t('retry')}</button></div>}
        {loading ? <p>{t('loading')}</p> : favorites.length
          ? <div className="urbanet-properties-grid" style={{ marginTop: 20 }}>{favorites.map(property => <PropertyCard key={property.id} property={property} />)}</div>
          : !error && <p>{t('favoritesEmpty')}</p>}
      </section>
    </div></main>
    <Footer />
  </div>;
}
