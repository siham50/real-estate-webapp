import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { useAuth } from './AuthContext';
import { getFavorites, addFavorite, removeFavorite } from '../services/api';

const FavoritesContext = createContext(null);
export const useFavorites = () => useContext(FavoritesContext);

export function FavoritesProvider({ children }) {
  const { user, isAuthenticated } = useAuth();
  const isClient = isAuthenticated && user?.role === 'CLIENT';
  const [favorites, setFavorites] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [pending, setPending] = useState([]);
  const refresh = useCallback(async () => {
    if (!isClient) { setFavorites([]); setError(''); return; }
    setLoading(true); setError('');
    try { setFavorites(await getFavorites()); }
    catch { setError('Impossible de charger vos favoris.'); }
    finally { setLoading(false); }
  }, [isClient, user?.id]);
  useEffect(() => { refresh(); }, [refresh]);

  const toggle = async (property) => {
    if (!isClient || pending.includes(property.id)) return;
    setPending(previous => [...previous, property.id]); setError('');
    try {
      if (favorites.some(item => item.id === property.id)) {
        await removeFavorite(property.id);
        setFavorites(previous => previous.filter(item => item.id !== property.id));
      } else {
        await addFavorite(property.id);
        setFavorites(previous => [property, ...previous.filter(item => item.id !== property.id)]);
      }
    } catch (err) { setError(err.response?.data?.message || 'Impossible de modifier vos favoris.'); }
    finally { setPending(previous => previous.filter(id => id !== property.id)); }
  };
  return <FavoritesContext.Provider value={{ favorites, isClient, loading, error, pending, toggle, refresh }}>{children}</FavoritesContext.Provider>;
}
