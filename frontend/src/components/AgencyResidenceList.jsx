import React, { useState } from 'react';
import { deleteResidence, setListingArchived } from '../services/api';
import { useAuth } from '../context/AuthContext';
import ResidenceCard from './ResidenceCard';
import OwnerListingActions from './owner/OwnerListingActions';
import DeleteListingDialog from './owner/DeleteListingDialog';
import ArchiveListingDialog from './owner/ArchiveListingDialog';
import ResidenceReviewsDialog from './owner/ResidenceReviewsDialog';
import { getOwnerListingStatus } from './owner/listingStatus';

export default function AgencyResidenceList({ residences, properties = [], onDeleted, onEdit, onUpdated }) {
  const { user } = useAuth();
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');
  const [toDelete, setToDelete] = useState(null);
  const [toArchive, setToArchive] = useState(null);
  const [reviewsFor, setReviewsFor] = useState(null);
  const associated = item => properties.filter(property => Number(property.residence?.id) === Number(item.id));
  const archive = async item => {
    setBusyId(item.id); setError('');
    try { onUpdated(await setListingArchived('residences', item.id, !item.archived)); }
    catch (err) { setError(err.message || 'Impossible de modifier l’archivage.'); }
    finally { setBusyId(null); setToArchive(null); }
  };
  const remove = async () => {
    if (!toDelete || busyId !== null) return;
    setBusyId(toDelete.id); setError('');
    try { await deleteResidence(toDelete.id); onDeleted(toDelete.id); setToDelete(null); }
    catch (err) { setError(err.message || 'Impossible de supprimer cette résidence.'); setToDelete(null); }
    finally { setBusyId(null); }
  };
  if (!residences.length) return <div className="agency-empty-state"><p className="agency-empty-title">Aucune résidence</p><p className="agency-empty-desc">Ajoutez votre première résidence en cliquant sur « Ajouter une résidence ».</p></div>;
  return <>
    {error && <div className="agency-alert-error" role="alert">{error}</div>}
    <div className="urbanet-properties-grid owner-listing-grid">
      {residences.map(item => <ResidenceCard key={item.id} residence={item} propertiesCount={associated(item).length} ownerStatus={getOwnerListingStatus(item, user)}
        ownerActions={<OwnerListingActions name={item.name} residence archived={item.archived} busy={busyId === item.id}
          onReviews={() => setReviewsFor(item)} onEdit={onEdit ? () => onEdit(item) : undefined}
          onArchive={() => setToArchive(item)} onDelete={() => setToDelete(item)}/>}/>)}
    </div>
    {toDelete && <DeleteListingDialog name={toDelete.name} busy={busyId === toDelete.id} onCancel={() => setToDelete(null)} onConfirm={remove}/>}
    {toArchive && <ArchiveListingDialog name={toArchive.name} archived={toArchive.archived} busy={busyId === toArchive.id} onCancel={() => setToArchive(null)} onConfirm={() => archive(toArchive)}/>}
    {reviewsFor && <ResidenceReviewsDialog residence={reviewsFor} properties={associated(reviewsFor)} onClose={() => setReviewsFor(null)}/>}
  </>;
}
