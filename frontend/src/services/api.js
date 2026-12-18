import axios from 'axios';

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

export const getFavorites = async () => (await api.get('/favorites')).data;
export const getMyDocuments = async () => (await api.get('/owner/documents')).data;
export const getMyDocument = async (type, listingId, index) => (await api.get(`/owner/documents/${encodeURIComponent(type)}/${listingId}/${index}`, { responseType: 'blob' })).data;
export const getPublicProfile = async id => (await api.get(`/public/profiles/${id}`)).data;
export const searchPublicProfiles = async query => (await api.get('/public/profiles', { params: { query } })).data;
export const reportPublicProfile = async (userId, reason) => (await api.post('/reports/user', { userId, reason })).data;
export const uploadProfileImage = async (kind, file, token) => { const body = new FormData(); body.append('file', file); return (await api.post(`/public/profiles/me/images/${kind}`, body, { headers: { 'Content-Type': 'multipart/form-data', ...(token && { Authorization: `Bearer ${token}` }) } })).data; };
export const updateProfileBio = async bio => { await api.put('/public/profiles/me/bio', { bio }); };
export const sendSupportMessage = async (subject, message) => api.post('/support/messages', { subject, message });
export const getSupportMessages = async () => (await api.get('/admin/support/messages')).data;
export const addFavorite = async (id) => { await api.put(`/favorites/${id}`); };
export const removeFavorite = async (id) => { await api.delete(`/favorites/${id}`); };
export const deactivateAccount = async () => { await api.post('/users/me/deactivate'); };
export const reactivateAccount = async () => (await api.post('/users/me/reactivate')).data;
export const deleteOwnAccount = async () => { await api.post('/users/me/delete-account'); };

// Intercepteur de requête : injecter automatiquement le token JWT
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token') || localStorage.getItem('urbanet_token');
    if (token && !config.headers?.Authorization) {
      config.headers = config.headers || {};
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Intercepteur de réponse : gérer la déconnexion automatique en cas de 401 Unauthorized
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      const url = error.config?.url || '';
      // Ne déconnecter QUE pour les routes de session/dashboard protégées
      // Ne JAMAIS déconnecter lors d'actions utilisateur (réservations, consultations de listes/profils)
      const isActionOrConsultationRoute =
        url.startsWith('/auth/') ||
        url.includes('/bookings') ||
        url.includes('/notifications') ||
        url.includes('/availabilities') ||
        url.includes('/properties') ||
        url.includes('/reviews') ||
        url.includes('/users/');

      if (!isActionOrConsultationRoute || error.response.data?.code === 'SESSION_REVOKED') {
        // Déconnecte l'utilisateur en supprimant les données du localStorage
        localStorage.removeItem('token');
        localStorage.removeItem('urbanet_token');
        localStorage.removeItem('user');
        localStorage.removeItem('urbanet_user');

        // Redirige vers /login
        if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
      }
    }
    return Promise.reject(error);
  }
);

// Authentification - Inscription
export const getGoogleConfig = async () => (await api.get('/auth/google/config')).data;

async function googleRequest(path, body) {
  try {
    return (await api.post(`/auth/google/${path}`, body)).data;
  } catch (error) {
    throw new Error(error.response?.data?.message || 'Impossible de joindre le service de connexion Google.');
  }
}

export const completeGoogleLogin = (ticket) => googleRequest('login/complete', { ticket });
export const startPasswordReset = (email) => googleRequest('reset/start', { email });
export const completePasswordReset = (ticket, password, confirmation) => googleRequest('reset/complete', { ticket, password, confirmation });
export const passwordNonce = () => googleRequest('password/nonce', {});
export const confirmEmailOwner = (data) => googleRequest('email/confirm-owner', data);
export const startGoogleEmailOwner = (credential) => googleRequest('email/google-owner/start', { credential });
export const completeGoogleEmailOwner = (ticket) => googleRequest('email/google-owner/complete', { ticket });
export const startEmailChange = (data) => googleRequest('email/start', data);
export const completeEmailChange = (data) => googleRequest('email/complete', data);
export const startLocalPassword = (currentPassword) => googleRequest('password/local/start', { currentPassword });
export async function completeLocalRegistration(ticket, profile) {
  try {
    return (await api.post('/auth/register/complete', { ticket, profile })).data;
  } catch (error) {
    throw new Error(error.response?.data?.message || 'Impossible de finaliser l’inscription.');
  }
}
export const startGooglePassword = (credential) => googleRequest('password/start', { credential });
export const saveGooglePassword = (data) => googleRequest('password/complete', data);
export const googleLogin = (credential) => googleRequest('login', { credential });
export const startGoogleRegistration = (credential) => googleRequest('registration/start', { credential });
export const verifyGoogleCode = (challengeId, code) => googleRequest('verify', { challengeId, code });
export const completeGoogleRegistration = (ticket, profile) => googleRequest('registration/complete', { ticket, profile });

export const register = async (data) => {
  try {
    const response = await api.post('/auth/register/start', data);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      "Une erreur est survenue lors de l'inscription.";
    throw new Error(errorMessage);
  }
};

// Authentification - Connexion
export const login = async (data) => {
  try {
    // Accepte soit login({ email, password }) soit login(email, password)
    const payload =
      typeof data === 'object' && data !== null && 'email' in data
        ? data
        : { email: arguments[0], password: arguments[1] };
    const response = await api.post('/auth/login', payload);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Identifiants incorrects ou serveur indisponible.';
    throw new Error(errorMessage);
  }
};

// Utilisateurs / Profils
export const getUserProfile = async (userId) => {
  try {
    const response = await api.get(`/users/${userId}`);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message;
    throw new Error(errorMessage);
  }
};

export const updateUserProfile = async (userId, data) => {
  try {
    const response = await api.put(`/users/${userId}`, data);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message;
    throw new Error(errorMessage);
  }
};

export const updateProfile = async (userId, data) => {
  try {
    const response = await api.put(`/users/${userId}/profile`, data);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Erreur lors de la mise à jour du profil.';
    throw new Error(errorMessage);
  }
};

export const verifyIdentity = async (userId, documentUrl) => {
  try {
    const response = await api.patch(`/users/${userId}/verify-identity`, { documentUrl });
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message;
    throw new Error(errorMessage);
  }
};

export const uploadCin = async (userId, cinUrl) => {
  try {
    const response = await api.patch(`/users/${userId}/upload-cin`, { cinUrl });
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      "Une erreur est survenue lors de l'envoi de la CIN.";
    throw new Error(errorMessage);
  }
};

export const updateIdentityDocuments = async (userId, urls) => {
  try {
    return (await api.put(`/users/${userId}/identity-documents`, { urls })).data;
  } catch (error) {
    throw new Error(error.response?.data?.message || "Impossible d'enregistrer les documents.");
  }
};

// ─── Upload de Fichiers ──────────────────────────────────────────────────────

export const uploadFile = async (file) => {
  try {
    const formData = new FormData();
    formData.append('file', file);
    const response = await api.post('/files/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
    // Retourne l'URL propre (ex: /uploads/image.png)
    const resData = response.data;
    if (typeof resData === 'string') {
      return resData.trim();
    }
    return resData?.url || resData?.fileUrl || resData?.imageUrl || resData;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      (typeof error.response?.data === 'string' ? error.response.data : null) ||
      error.message ||
      "Une erreur est survenue lors de l'upload du fichier.";
    throw new Error(errorMessage);
  }
};

// ─── Résidences ──────────────────────────────────────────────────────────────

export const getAllResidences = async () => {
  try {
    const response = await api.get('/residences');
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const getAllResidencesAdmin = async () => {
  const response = await api.get('/residences/all');
  return response.data;
};

export const toggleResidenceAvailabilityAdmin = async (id) => {
  try { return (await api.patch(`/admin/residences/${id}/toggle-availability`)).data; }
  catch (error) { throw new Error(error.response?.data?.message || 'Impossible de modifier la visibilité de la résidence.'); }
};

export const hardDeleteResidenceAdmin = async (id) => {
  try { await api.delete(`/admin/residences/${id}`); }
  catch (error) { throw new Error(error.response?.data?.message || 'Impossible de supprimer la résidence.'); }
};

export const setListingArchived = async (type, id, archived) => {
  try { return (await api.put(`/owner/${type}/${id}/archive`, null, { params: { archived } })).data; }
  catch (error) { throw new Error(error.response?.data?.message || 'Impossible de modifier l’archivage.'); }
};

export const uploadPanorama = async (type, id, file, slot = 0) => {
  const form = new FormData();
  form.append('file', file);
  try { return (await api.post(`/owner/${type}/${id}/panorama`, form, { params: { slot }, headers: { 'Content-Type': 'multipart/form-data' } })).data; }
  catch (error) { throw new Error(error.response?.data?.message || "Impossible d'enregistrer la photo 360°."); }
};

export const removePanorama = async (type, id, slot = 0) => {
  try { return (await api.delete(`/owner/${type}/${id}/panorama`, { params: { slot } })).data; }
  catch (error) { throw new Error(error.response?.data?.message || 'Impossible de retirer la photo 360°.'); }
};

export const moderateListing = async (type, id, action, reason) => {
  try { await api.post(`/admin/listings/${type}/${id}/${action}`, { reason }); }
  catch (error) { throw new Error(error.response?.data?.message || 'Impossible de traiter cette annonce.'); }
};

export const showPropertyAdmin = async (id) => {
  try { return (await api.patch(`/admin/properties/${id}/show`)).data; }
  catch (error) { throw new Error(error.response?.data?.message || 'Impossible de rendre ce bien visible.'); }
};

export const getResidencesByOwner = async (ownerId) => {
  return await api.get(`/residences/owner/${ownerId}`);
};

export const createResidence = async (data) => {
  try {
    const response = await api.post('/residences', data);
    return response.data;
  } catch (error) {
    const errorMsg =
      error.response?.data?.message ||
      error.response?.data?.error ||
      (typeof error.response?.data === 'string' ? error.response.data : null) ||
      error.message ||
      'Erreur lors de la création de la résidence.';
    throw new Error(errorMsg);
  }
};

export const updateResidence = async (id, data) => {
  try {
    const response = await api.put(`/residences/${id}`, data);
    return response.data;
  } catch (error) {
    const errorMsg =
      error.response?.data?.message ||
      error.response?.data?.error ||
      (typeof error.response?.data === 'string' ? error.response.data : null) ||
      error.message ||
      'Erreur lors de la modification de la résidence.';
    throw new Error(errorMsg);
  }
};

export const deleteResidence = async (id) => {
  try {
    await api.delete(`/residences/${id}`);
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

// ─── Biens Immobiliers ───────────────────────────────────────────────────────

export const getAllProperties = async () => {
  try {
    const response = await api.get('/properties');
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const searchProperties = async (filters = {}) => {
  try {
    const params = {};
    if (filters.city && filters.city.trim() !== '') {
      params.city = filters.city.trim();
    }
    if (filters.type && filters.type.trim() !== '') {
      params.type = filters.type.trim();
    }
    if (filters.purpose && filters.purpose.trim() !== '') {
      params.purpose = filters.purpose.trim();
    }
    if (filters.minPrice !== undefined && filters.minPrice !== null && filters.minPrice !== '') {
      params.minPrice = filters.minPrice;
    }
    if (filters.maxPrice !== undefined && filters.maxPrice !== null && filters.maxPrice !== '') {
      params.maxPrice = filters.maxPrice;
    }
    if (filters.sort) params.sort = filters.sort;

    const response = await api.get('/properties/search', { params });
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const getPropertyById = async (id) => {
  try {
    const response = await api.get(`/properties/${id}`);
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const incrementPropertyViews = async (id) => {
  try {
    const response = await api.patch(`/properties/${id}/view`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      "Impossible d'incrémenter le nombre de vues."
    );
  }
};

export const incrementResidenceViews = async (id) => {
  try {
    const response = await api.patch(`/residences/${id}/view`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      "Impossible d'incrémenter le nombre de vues de la résidence."
    );
  }
};

export const getPropertiesByOwner = async (ownerId) => {
  return await api.get(`/properties/owner/${ownerId}`);
};

export const createProperty = async (data) => {
  try {
    const response = await api.post('/properties', data, {
      headers: {
        'Content-Type': 'application/json',
      },
    });
    return response.data;
  } catch (error) {
    const errorMsg =
      error.response?.data?.message ||
      error.response?.data?.error ||
      (typeof error.response?.data === 'string' ? error.response.data : null) ||
      error.message ||
      'Erreur lors de la création du bien.';
    throw new Error(errorMsg);
  }
};

export const updateProperty = async (id, data) => {
  try {
    const response = await api.put(`/properties/${id}`, data, {
      headers: {
        'Content-Type': 'application/json',
      },
    });
    return response.data;
  } catch (error) {
    const errorMsg =
      error.response?.data?.message ||
      error.response?.data?.error ||
      (typeof error.response?.data === 'string' ? error.response.data : null) ||
      error.message ||
      'Erreur lors de la modification du bien.';
    throw new Error(errorMsg);
  }
};

export const deleteProperty = async (id) => {
  try {
    await api.delete(`/properties/${id}`);
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

// ─── Disponibilités & Réservations de Visite ──────────────────────────────────

export const getAvailabilitiesByOwner = async (ownerId) => {
  try {
    // Tente d'abord /availabilities/owner/{ownerId}
    const response = await api.get(`/availabilities/owner/${ownerId}`);
    return response.data;
  } catch (error) {
    try {
      // Fallback sur /availabilities/user/{userId}
      const fallback = await api.get(`/availabilities/user/${ownerId}`);
      return fallback.data;
    } catch {
      throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
    }
  }
};

export const createAvailability = async (data) => {
  try {
    const response = await api.post('/availabilities', data);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de créer le créneau de disponibilité.'
    );
  }
};

export const deleteAvailability = async (id) => {
  try {
    await api.delete(`/availabilities/${id}`);
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de supprimer ce créneau.'
    );
  }
};

export const createBooking = async (data) => {
  return await api.post('/bookings', data);
};

export const getClientBookings = async (clientId) => {
  try {
    const response = await api.get(`/bookings/client/${clientId}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de charger vos réservations.'
    );
  }
};

export const getOwnerBookings = async (ownerId) => {
  try {
    const response = await api.get(`/bookings/owner/${ownerId}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de charger les réservations.'
    );
  }
};

export const updateBookingStatus = async (bookingId, status, reason) => {
  try {
    const reasonParam = reason ? `&reason=${encodeURIComponent(reason)}` : '';
    const response = await api.patch(`/bookings/${bookingId}/status?status=${status}${reasonParam}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de mettre à jour le statut de la visite.'
    );
  }
};

export const cancelBooking = async (bookingId, reason) => {
  try {
    const reasonParam = reason ? `?reason=${encodeURIComponent(reason)}` : '';
    const response = await api.patch(`/bookings/${bookingId}/cancel${reasonParam}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      "Impossible d'annuler la visite."
    );
  }
};

export const rescheduleBooking = async (id, newAvailabilityId) => {
  try {
    const response = await api.patch(`/bookings/${id}/reschedule?newAvailabilityId=${newAvailabilityId}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de replanifier la visite.'
    );
  }
};

export const respondToReschedule = async (id, accept) => {
  try {
    const response = await api.patch(`/bookings/${id}/respond-reschedule?accept=${accept}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de répondre à la replanification.'
    );
  }
};

export const createReview = async (data) => {
  try {
    const response = await api.post('/reviews', data);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      "Impossible d'enregistrer l'avis."
    );
  }
};

export const getReviewsByTargetUser = async (targetUserId) => {
  try {
    const response = await api.get(`/reviews/target/${targetUserId}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de charger les avis.'
    );
  }
};

export const getReviewsByClient = async (clientId) => {
  try {
    const response = await api.get(`/reviews/client/${clientId}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de charger vos avis publiés.'
    );
  }
};

export const getReviewsByProperty = async (propertyId) => {
  try {
    const response = await api.get(`/reviews/property/${propertyId}`);
    return response.data;
  } catch (error) {
    throw new Error(
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de charger les avis pour cette annonce.'
    );
  }
};


// ─── Administration ──────────────────────────────────────────────────────────

export const getAdminStats = async () => {
  try {
    const response = await api.get('/admin/stats');
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const getAllUsersAdmin = async () => {
  try {
    const response = await api.get('/users');
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const getModerationActions = async () => {
  try { return (await api.get('/admin/moderation-actions')).data; }
  catch (error) { throw new Error(error.response?.data?.message || 'Impossible de charger les motifs de modération.'); }
};

export const getAllPropertiesAdmin = async () => {
  try {
    const response = await api.get('/properties/all');
    return response.data;
  } catch (error) {
    // Fallback vers /properties si /properties/all n'est pas mappé
    try {
      const fallback = await api.get('/properties');
      return fallback.data;
    } catch {
      throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
    }
  }
};

export const getAllReportsAdmin = async () => {
  try {
    const response = await api.get('/reports/all');
    return response.data;
  } catch (error) {
    // Fallback vers /reports si /reports/all n'est pas mappé
    try {
      const fallback = await api.get('/reports');
      return fallback.data;
    } catch {
      throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
    }
  }
};

export const toggleUserStatus = async (id, isActive, reason) => {
  try {
    const response = await api.patch(`/admin/users/${id}/status?isActive=${isActive}`, { reason });
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const verifyUser = async (id) => {
  try {
    const response = await api.patch(`/admin/verify/${id}`);
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const getPendingListings = async () => {
  try {
    const response = await api.get('/admin/pending-listings');
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const getPendingResidences = async () => {
  try {
    const response = await api.get('/admin/pending-residences');
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const approveProperty = async (id) => {
  try {
    const response = await api.patch(`/admin/approve-property/${id}`);
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};
export const verifyPropertyListing = approveProperty;
export const verifyProperty = approveProperty;

export const rejectPropertyListing = async (id) => {
  try {
    const response = await api.patch(`/admin/reject-property/${id}`);
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};
export const rejectProperty = rejectPropertyListing;

export const approveResidence = async (id) => {
  try {
    const response = await api.patch(`/admin/approve-residence/${id}`);
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};
export const verifyResidenceListing = approveResidence;
export const verifyResidence = approveResidence;

export const rejectResidenceListing = async (id) => {
  try {
    const response = await api.patch(`/admin/reject-residence/${id}`);
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};
export const rejectResidence = rejectResidenceListing;

export const togglePropertyAvailability = async (id) => {
  try {
    const response = await api.patch(`/properties/${id}/toggle-availability`);
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

export const hardDeleteProperty = async (id) => {
  try {
    const response = await api.delete(`/properties/${id}/hard`);
    return response.data;
  } catch (error) {
    // Fallback vers /properties/{id} si /hard n'est pas encore redéployé
    try {
      const fallback = await api.delete(`/properties/${id}`);
      return fallback.data;
    } catch {
      throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
    }
  }
};

export const createReport = async (data) => {
  try {
    const response = await api.post('/reports', data);
    return response.data;
  } catch (error) {
    const message =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Erreur lors de la création du signalement.';
    throw new Error(message);
  }
};

export const updateReportStatus = async (id, status) => {
  try {
    const response = await api.patch(`/reports/${id}/status?status=${status}`);
    return response.data;
  } catch (error) {
    throw new Error(error.response?.data?.message || error.response?.data?.error || error.message);
  }
};

// ─── Messagerie / Chat (Conversations & Messages) ─────────────────────────────

export const getUnreadConversationCount = async () => (await api.get('/messages/unread-conversations/count')).data.count;
export const updateConversationPresence = async (conversationId, tabId, active) => {
  if (active) await api.post(`/messages/conversation/${conversationId}/presence`, { tabId });
  else await api.delete(`/messages/conversation/${conversationId}/presence/${tabId}`);
};
export const markConversationRead = async (conversationId, throughId) => {
  await api.patch(`/messages/conversation/${conversationId}/read`, null, { params: { throughId } });
  window.dispatchEvent(new Event('urbanet:messages-read'));
};

export const getUserConversations = async (userId) => {
  try {
    const response = await api.get(`/conversations/user/${userId}`);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de récupérer les conversations.';
    throw new Error(errorMessage);
  }
};

export const createConversation = async (user1Id, user2Id, propertyId) => {
  try {
    // Prend en charge soit les arguments directs, soit un objet { user1Id, user2Id, propertyId }
    const u1 = typeof user1Id === 'object' && user1Id !== null ? user1Id.user1Id : user1Id;
    const u2 = typeof user1Id === 'object' && user1Id !== null ? user1Id.user2Id : user2Id;
    const pId = typeof user1Id === 'object' && user1Id !== null ? user1Id.propertyId : propertyId;

    const payload = {
      user1Id: Number(u1),
      user2Id: Number(u2),
      propertyId: pId ? Number(pId) : null,
      user1: { id: Number(u1) },
      user2: { id: Number(u2) },
      property: pId ? { id: Number(pId) } : null,
    };
    const response = await api.post('/conversations', payload);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de créer la conversation.';
    throw new Error(errorMessage);
  }
};

export const getConversationMessages = async (conversationId) => {
  try {
    const response = await api.get(`/messages/conversation/${conversationId}`);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de charger les messages.';
    throw new Error(errorMessage);
  }
};

export const sendMessage = async (conversationId, senderId, content) => {
  try {
    // Prend en charge soit les arguments directs, soit un objet { conversationId, senderId, content }
    const cId = typeof conversationId === 'object' && conversationId !== null ? conversationId.conversationId : conversationId;
    const sId = typeof conversationId === 'object' && conversationId !== null ? conversationId.senderId : senderId;
    const text = typeof conversationId === 'object' && conversationId !== null ? conversationId.content : content;

    const payload = {
      conversationId: Number(cId),
      senderId: Number(sId),
      content: text,
      conversation: { id: Number(cId) },
      sender: { id: Number(sId) },
    };
    const response = await api.post('/messages', payload);
    return response.data;
  } catch (error) {
    const errorMessage =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      "Impossible d'envoyer le message.";
    throw new Error(errorMessage);
  }
};

// ─── Notifications ──────────────────────────────────────────────────────────

export const getUserNotifications = async (userId) => {
  try {
    const response = await api.get(`/notifications/user/${userId}`);
    return response.data;
  } catch (error) {
    const message =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de récupérer les notifications.';
    throw new Error(message);
  }
};

export const markNotificationAsRead = async (id) => {
  try {
    const response = await api.patch(`/notifications/${id}/read`);
    return response.data;
  } catch (error) {
    const message =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'Impossible de marquer la notification comme lue.';
    throw new Error(message);
  }
};

// ─────────────────────────────────────────────────────────────────────────────

export const testBackend = async () => {
  try {
    const response = await api.get('/test');
    return { success: true, data: response.data };
  } catch (error) {
    return {
      success: false,
      error:
        error.response?.data?.message ||
        error.response?.data?.error ||
        error.message ||
        'Erreur de connexion',
    };
  }
};

export default api;
