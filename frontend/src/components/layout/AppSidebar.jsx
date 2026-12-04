import React, { useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import NotificationDropdown from './NotificationDropdown';
import { useLanguage } from '../../context/LanguageContext';

const icons = {
  home: <><path d="M3 10 12 3l9 7v10H3z"/><path d="M9 20v-6h6v6"/></>,
  dashboard: <><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/></>,
  heart: <path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0l-1 1-1-1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8z"/>,
  calendar: <><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M8 3v4M16 3v4M3 10h18"/></>,
  reviews: <><path d="m12 3 2.8 5.7 6.2.9-4.5 4.4 1.1 6.2-5.6-3-5.6 3 1.1-6.2L3 9.6l6.2-.9z"/></>,
  messages: <><path d="M21 15a4 4 0 0 1-4 4H8l-5 3V7a4 4 0 0 1 4-4h10a4 4 0 0 1 4 4z"/><path d="M8 9h8M8 13h5"/></>,
  profile: <><circle cx="12" cy="8" r="4"/><path d="M5 21v-2a7 7 0 0 1 14 0v2"/></>,
  logout: <><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5M21 12H9"/></>,
};

function Icon({ name }) {
  return <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{icons[name]}</svg>;
}

export default function AppSidebar({ user, isAgency, unreadConversations, onClose, logout }) {
  const dialog = useRef(null);
  const { language, t } = useLanguage();
  const navigate = useNavigate();
  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => { if (element.open) element.close(); };
  }, []);
  const link = (to, icon, label, badge) => <Link className="app-sidebar-link" to={to} onClick={onClose}>
    <Icon name={icon}/><span>{label}</span>{badge > 0 && <span className="app-sidebar-count">{badge > 9 ? '9+' : badge}</span>}
  </Link>;
  return <dialog ref={dialog} className="app-sidebar" aria-label={t('open')} lang={language} dir={language === 'ar' ? 'rtl' : 'ltr'}
    onCancel={event => { event.preventDefault(); onClose(); }} onClick={event => { if (event.target === dialog.current) onClose(); }}>
    <div className="app-sidebar-inner">
      <div className="app-sidebar-top">
        <Link to={isAgency ? '/agency/dashboard' : '/'} className="urbanet-logo" onClick={onClose}><span className="urbanet-logo-badge"/><span className="urbanet-logo-title">Urbanet</span></Link>
        <button type="button" className="app-sidebar-close" onClick={onClose} aria-label={t('close')} autoFocus>×</button>
      </div>
      <div className="app-sidebar-account"><strong>{user.firstName || 'Mon compte'} {user.lastName || ''}</strong><span>{isAgency ? 'Agence' : 'Client'}</span></div>
      <nav className="app-sidebar-nav" aria-label="Navigation du compte">
        {!isAgency && link('/', 'home', t('home'))}
        {link(isAgency ? '/agency/dashboard' : '/client/dashboard', 'dashboard', t('dashboard'))}
        {!isAgency && link('/client/favorites', 'heart', t('favorites'))}
        {!isAgency && link('/client/reservations', 'calendar', t('reservations'))}
        {!isAgency && link('/client/reviews', 'reviews', t('reviews'))}
        {link('/messages', 'messages', t('messages'), unreadConversations)}
        <NotificationDropdown sidebar label={t('notifications')} onNavigate={onClose}/>
        {link(isAgency ? '/profile/agency' : '/profile/client', 'profile', t('profile'))}
      </nav>
      <button type="button" className="app-sidebar-logout" onClick={() => { logout(); onClose(); navigate('/'); }}><Icon name="logout"/><span>{t('logout')}</span></button>
    </div>
  </dialog>;
}
