import React, { useState } from 'react';
import { Outlet, useNavigate } from 'react-router-dom';
import AdminSidebar from '../components/admin/AdminSidebar';
import { useAuth } from '../context/AuthContext';
import NotificationDropdown from '../components/layout/NotificationDropdown';
import UserAvatarContent from '../components/UserAvatarContent';

const AdminDashboard = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(true);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="admin-layout">
      {/* Sidebar gauche fixe */}
      <AdminSidebar open={sidebarOpen} />

      {/* Contenu principal droite */}
      <div className="admin-content">
        {/* Header avec titre, notifications, retour au site et déconnexion */}
        <header className="admin-header">
          <button type="button" className="admin-sidebar-toggle" aria-controls="admin-sidebar" aria-expanded={sidebarOpen} aria-label={sidebarOpen ? 'Masquer le menu administrateur' : 'Afficher le menu administrateur'} title={sidebarOpen ? 'Masquer le menu' : 'Afficher le menu'} onClick={() => setSidebarOpen(open => !open)}>
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true"><path d="M4 6h16M4 12h16M4 18h16"/></svg>
          </button>
          <div>
            <h1 className="admin-header-title">Espace Administrateur</h1>
            <p className="admin-header-subtitle">Supervision globale et gestion de la plateforme Urbanet</p>
          </div>

          <div className="admin-header-right">
            {/* Cloche de notifications pour l'Admin */}
            <NotificationDropdown />

            {/* Bouton Se déconnecter */}
            <button
              type="button"
              onClick={handleLogout}
              className="admin-btn-logout"
              title="Se déconnecter"
            >
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
                <polyline points="16 17 21 12 16 7" />
                <line x1="21" y1="12" x2="9" y2="12" />
              </svg>
              <span>Se déconnecter</span>
            </button>

            {/* Profil Administrateur */}
            <div className="admin-header-user">
              <div className="admin-avatar-badge">
                <UserAvatarContent user={user} fallback={<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                  <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
                  <circle cx="12" cy="7" r="4" />
                </svg>} />
              </div>
              <div className="admin-header-user-meta">
                <span className="admin-badge-label">Administrateur</span>
                <span className="admin-user-email">{user?.email || 'admin@urbanet.ma'}</span>
              </div>
            </div>
          </div>
        </header>

        {/* Sous-pages injectées via Outlet */}
        <main className="admin-body">
          <Outlet />
        </main>
      </div>
    </div>
  );
};

export default AdminDashboard;
