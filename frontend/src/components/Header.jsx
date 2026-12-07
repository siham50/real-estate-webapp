import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { getUnreadConversationCount, searchPublicProfiles } from '../services/api';
import AppSidebar from './layout/AppSidebar';
import NotificationDropdown from './layout/NotificationDropdown';
import UserAvatarContent from './UserAvatarContent';
import { useLanguage } from '../context/LanguageContext';

const Icon = ({ name }) => <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
  {name === 'menu' && <><path d="M4 7h16M4 12h16M4 17h16"/></>}
  {name === 'heart' && <path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0l-1 1-1-1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z"/>}
  {name === 'profile' && <><circle cx="12" cy="8" r="4"/><path d="M5 21v-2a7 7 0 0 1 14 0v2"/></>}
  {name === 'search' && <><circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/></>}
</svg>;

export default function Header() {
  const { user, logout } = useAuth();
  const { t } = useLanguage();
  const navigate = useNavigate();
  const location = useLocation();
  const [searchCity, setSearchCity] = useState('');
  const [profileResults, setProfileResults] = useState([]);
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [unreadConversations, setUnreadConversations] = useState(0);
  const role = String(user?.role || '').toUpperCase();
  const isLoggedIn = Boolean(user?.id);
  const isAgency = ['PROFESSIONAL', 'AGENCE', 'AGENCY'].includes(role);
  const isAdmin = role === 'ADMIN';
  const isClient = isLoggedIn && role === 'CLIENT';
  const showSearch = !isAgency && !isAdmin && (!isClient || location.pathname === '/');

  useEffect(() => {
    let active = true;
    if (!showSearch || searchCity.trim().length < 2) { setProfileResults([]); return () => { active = false; }; }
    const timer = setTimeout(() => searchPublicProfiles(searchCity.trim()).then(results => { if (active) setProfileResults(results); }).catch(() => { if (active) setProfileResults([]); }), 350);
    return () => { active = false; clearTimeout(timer); };
  }, [searchCity, showSearch]);

  useEffect(() => {
    let active = true;
    setUnreadConversations(0);
    if (!user?.id) return () => { active = false; };
    const refresh = async () => {
      try { const count = await getUnreadConversationCount(); if (active) setUnreadConversations(Number(count) || 0); }
      catch { /* Le prochain rafraîchissement réessaiera. */ }
    };
    refresh();
    const timer = setInterval(refresh, 10000);
    window.addEventListener('urbanet:messages-read', refresh);
    window.addEventListener('focus', refresh);
    return () => { active = false; clearInterval(timer); window.removeEventListener('urbanet:messages-read', refresh); window.removeEventListener('focus', refresh); };
  }, [user?.id]);

  const handleSearch = event => {
    event.preventDefault();
    const city = searchCity.trim();
    navigate(city ? `/properties?city=${encodeURIComponent(city)}` : '/properties');
  };

  return <>
    <header className={`urbanet-header ${isAgency || isAdmin ? 'urbanet-header--workspace' : ''} ${!isLoggedIn ? 'urbanet-header--guest' : ''} ${isClient && showSearch ? 'urbanet-header--client-home' : ''} ${!showSearch ? 'urbanet-header--no-search' : ''}`}>
      <div className="urbanet-header-container">
        <Link to={isAdmin ? '/admin' : isAgency ? '/agency/dashboard' : '/'} className="urbanet-logo urbanet-header-logo" aria-label={`Urbanet, ${isAgency ? t('dashboard') : t('home')}`}>
          <span className="urbanet-logo-badge"/><span className="urbanet-logo-title">Urbanet</span>
        </Link>
        {showSearch && <form onSubmit={handleSearch} className="urbanet-header-search-wrap">
          <input type="text" placeholder="Ville, agence ou nom..." value={searchCity} onChange={event => setSearchCity(event.target.value)} className="urbanet-header-search-input" aria-label="Rechercher par ville ou par nom"/>
          <button type="submit" className="urbanet-header-search-btn" aria-label={t('search')}><Icon name="search"/></button>
          {profileResults.length > 0 && <div className="header-profile-results">{profileResults.map(profile => <Link key={profile.id} to={`/vendeurs/${profile.id}`} onClick={() => { setProfileResults([]); setSearchCity(''); }}><span>{profile.companyName || `${profile.firstName} ${profile.lastName}`}</span><small>{profile.role === 'PROFESSIONAL' ? 'Agence' : 'Particulier'}{profile.verified ? ' · Vérifié' : ''}</small></Link>)}</div>}
        </form>}
        <div className="urbanet-header-actions">
          {isLoggedIn && !isAdmin ? <div className="header-compact-actions">
            <NotificationDropdown />
            {isClient && <Link to="/client/favorites" className="header-round-action" aria-label={t('favorites')} title={t('favorites')}><Icon name="heart"/></Link>}
            <Link to={isAgency ? '/profile/agency' : '/profile/client'} className="header-round-action header-profile-action" aria-label={t('profile')} title={t('profile')}><UserAvatarContent user={user} fallback={<Icon name="profile"/>}/></Link>
            <button type="button" className="header-round-action" aria-label={t('open')} aria-expanded={sidebarOpen} onClick={() => setSidebarOpen(true)}><Icon name="menu"/></button>
          </div> : isAdmin ? <Link to="/admin" className="urbanet-btn-outline">Administration</Link> : <>
            <button type="button" className="urbanet-btn-outline" onClick={() => navigate('/login')}>{t('login')}</button>
            <button type="button" className="urbanet-btn-primary" onClick={() => navigate('/register')}>{t('register')}</button>
          </>}
        </div>
      </div>
    </header>
    {location.state?.profileImageNotice && <p role="status" className="profile-image-notice">{location.state.profileImageNotice}</p>}
    {sidebarOpen && isLoggedIn && !isAdmin && <AppSidebar user={user} isAgency={isAgency} unreadConversations={unreadConversations} onClose={() => setSidebarOpen(false)} logout={logout}/>}
  </>;
}
