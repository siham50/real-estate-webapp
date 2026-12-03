export function getOwnerListingStatus(item, user) {
  if (item.archived) return { label: 'Archivé', kind: 'muted' };
  if (user?.voluntarilyDeactivated) return { label: 'Compte désactivé', kind: 'muted' };
  if (item.verificationStatus === 'PENDING') return { label: 'En attente de validation', kind: 'pending' };
  if (item.verificationStatus === 'REJECTED') return { label: 'Refusé', kind: 'danger' };
  if (!item.isAvailable) return { label: 'Masqué', kind: 'pending' };
  return { label: 'Disponible', kind: 'available' };
}
