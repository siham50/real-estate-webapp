import React, { createContext, useContext, useEffect, useState } from 'react';

export const LANGUAGES = [
  ['fr', 'Français'], ['en', 'English'], ['ar', 'العربية'],
  ['es', 'Español'], ['it', 'Italiano'], ['de', 'Deutsch'],
];

const words = {
  fr: { home: 'Accueil', dashboard: 'Mon espace', favorites: 'Mes favoris', reservations: 'Mes réservations', messages: 'Messages', notifications: 'Notifications', profile: 'Mon profil', logout: 'Se déconnecter', open: 'Ouvrir le menu', close: 'Fermer le menu', language: 'Langue', login: 'Se connecter', register: "S’inscrire", search: 'Rechercher', city: 'Rechercher par ville', cityPlaceholder: 'Ville (ex: Casablanca)...', favoritesIntro: 'Retrouvez les biens que vous avez enregistrés.', loading: 'Chargement de vos favoris...', retry: 'Réessayer', favoritesEmpty: 'Vous n’avez pas encore de bien favori. Sélectionnez le cœur sur une annonce pour l’ajouter ici.', partial: '' },
  en: { home: 'Home', dashboard: 'My dashboard', favorites: 'My favorites', reservations: 'My bookings', messages: 'Messages', notifications: 'Notifications', profile: 'My profile', logout: 'Sign out', open: 'Open menu', close: 'Close menu', language: 'Language', login: 'Sign in', register: 'Sign up', search: 'Search', city: 'Search by city', cityPlaceholder: 'City (e.g. Casablanca)...', favoritesIntro: 'Find the properties you have saved.', loading: 'Loading your favorites...', retry: 'Try again', favoritesEmpty: 'You have no favorites yet. Select the heart on a listing to save it.', partial: 'Some sections are still available in French.' },
  ar: { home: 'الرئيسية', dashboard: 'مساحتي', favorites: 'المفضلة', reservations: 'حجوزاتي', messages: 'الرسائل', notifications: 'الإشعارات', profile: 'ملفي الشخصي', logout: 'تسجيل الخروج', open: 'فتح القائمة', close: 'إغلاق القائمة', language: 'اللغة', login: 'تسجيل الدخول', register: 'إنشاء حساب', search: 'بحث', city: 'البحث حسب المدينة', cityPlaceholder: 'المدينة (مثال: الدار البيضاء)...', favoritesIntro: 'اعثر على العقارات التي حفظتها.', loading: 'جارٍ تحميل المفضلة...', retry: 'إعادة المحاولة', favoritesEmpty: 'لا توجد عقارات مفضلة بعد. اضغط على القلب في إعلان لإضافته.', partial: 'بعض الأقسام متاحة بالفرنسية فقط حالياً.' },
  es: { home: 'Inicio', dashboard: 'Mi espacio', favorites: 'Mis favoritos', reservations: 'Mis reservas', messages: 'Mensajes', notifications: 'Notificaciones', profile: 'Mi perfil', logout: 'Cerrar sesión', open: 'Abrir menú', close: 'Cerrar menú', language: 'Idioma', login: 'Iniciar sesión', register: 'Registrarse', search: 'Buscar', city: 'Buscar por ciudad', cityPlaceholder: 'Ciudad (p. ej., Casablanca)...', favoritesIntro: 'Encuentra los inmuebles que has guardado.', loading: 'Cargando tus favoritos...', retry: 'Reintentar', favoritesEmpty: 'Aún no tienes favoritos. Selecciona el corazón de un anuncio para guardarlo.', partial: 'Algunas secciones todavía están en francés.' },
  it: { home: 'Home', dashboard: 'La mia area', favorites: 'I miei preferiti', reservations: 'Le mie prenotazioni', messages: 'Messaggi', notifications: 'Notifiche', profile: 'Il mio profilo', logout: 'Esci', open: 'Apri menu', close: 'Chiudi menu', language: 'Lingua', login: 'Accedi', register: 'Registrati', search: 'Cerca', city: 'Cerca per città', cityPlaceholder: 'Città (es. Casablanca)...', favoritesIntro: 'Ritrova gli immobili che hai salvato.', loading: 'Caricamento dei preferiti...', retry: 'Riprova', favoritesEmpty: 'Non hai ancora preferiti. Seleziona il cuore di un annuncio per salvarlo.', partial: 'Alcune sezioni sono ancora disponibili in francese.' },
  de: { home: 'Startseite', dashboard: 'Mein Bereich', favorites: 'Meine Favoriten', reservations: 'Meine Buchungen', messages: 'Nachrichten', notifications: 'Benachrichtigungen', profile: 'Mein Profil', logout: 'Abmelden', open: 'Menü öffnen', close: 'Menü schließen', language: 'Sprache', login: 'Anmelden', register: 'Registrieren', search: 'Suchen', city: 'Nach Stadt suchen', cityPlaceholder: 'Stadt (z. B. Casablanca)...', favoritesIntro: 'Hier finden Sie Ihre gespeicherten Immobilien.', loading: 'Favoriten werden geladen...', retry: 'Erneut versuchen', favoritesEmpty: 'Sie haben noch keine Favoriten. Wählen Sie das Herz einer Anzeige, um sie zu speichern.', partial: 'Einige Bereiche sind weiterhin auf Französisch verfügbar.' },
};
const LanguageContext = createContext(null);
export const useLanguage = () => useContext(LanguageContext);

export function LanguageProvider({ children }) {
  const [language, setLanguage] = useState(() => {
    try { const stored = localStorage.getItem('urbanet_language'); return words[stored] ? stored : 'fr'; } catch { return 'fr'; }
  });
  useEffect(() => {
    try { localStorage.setItem('urbanet_language', language); } catch { /* Le choix reste actif pour cette session. */ }
  }, [language]);
  return <LanguageContext.Provider value={{ language, setLanguage, t: key => words[language][key] || words.fr[key] || key }}>{children}</LanguageContext.Provider>;
}
