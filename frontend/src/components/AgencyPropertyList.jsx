import React, { useState } from 'react';
import { deleteProperty, setListingArchived } from '../services/api';
import { useAuth } from '../context/AuthContext';
import PropertyCard from './PropertyCard';
import OwnerListingActions from './owner/OwnerListingActions';
import DeleteListingDialog from './owner/DeleteListingDialog';
import ArchiveListingDialog from './owner/ArchiveListingDialog';
import { getOwnerListingStatus } from './owner/listingStatus';

export default function AgencyPropertyList({ properties, onDeleted, onEdit, onViewReviews, onUpdated }) {
  const { user } = useAuth();
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');
  const [toDelete, setToDelete] = useState(null);
  const [toArchive, setToArchive] = useState(null);

  const archive = async item => {
    setBusyId(item.id); setError('');
    try { onUpdated(await setListingArchived('properties', item.id, !item.archived)); }
    catch (err) { setError(err.message || 'Impossible de modifier l’archivage.'); }
    finally { setBusyId(null); setToArchive(null); }
  };
  const remove = async () => {
    if (!toDelete || busyId !== null) return;
    setBusyId(toDelete.id); setError('');
    try { await deleteProperty(toDelete.id); onDeleted(toDelete.id); setToDelete(null); }
    catch (err) { setError(err.message || 'Impossible de supprimer cette annonce.'); setToDelete(null); }
    finally { setBusyId(null); }
  };
  if (!properties.length) return <div className="agency-empty-state"><p className="agency-empty-title">Aucun bien immobilier</p><p className="agency-empty-desc">Ajoutez votre premier bien en cliquant sur « Ajouter un bien ».</p></div>;
  return <>
    {error && <div className="agency-alert-error" role="alert">{error}</div>}
    <div className="urbanet-properties-grid owner-listing-grid">
      {properties.map(item => <PropertyCard key={item.id} property={item} ownerStatus={getOwnerListingStatus(item, user)}
        ownerActions={<OwnerListingActions name={item.title} archived={item.archived} busy={busyId === item.id}
          onReviews={onViewReviews ? () => onViewReviews(item) : undefined}
          onEdit={onEdit ? () => onEdit(item) : undefined} onArchive={() => setToArchive(item)} onDelete={() => setToDelete(item)}/>}/>)}
    </div>
    {toDelete && <DeleteListingDialog name={toDelete.title} busy={busyId === toDelete.id} onCancel={() => setToDelete(null)} onConfirm={remove}/>}
    {toArchive && <ArchiveListingDialog name={toArchive.title} archived={toArchive.archived} busy={busyId === toArchive.id} onCancel={() => setToArchive(null)} onConfirm={() => archive(toArchive)}/>}
  </>;
}
