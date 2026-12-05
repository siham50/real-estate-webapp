import { test } from 'node:test';
import assert from 'node:assert/strict';
import { getOwnerListingStatus } from './listingStatus.js';

test('les annonces archivées et les comptes désactivés ne paraissent pas disponibles', () => {
  assert.equal(getOwnerListingStatus({ archived: true, isAvailable: true }, {}).label, 'Archivé');
  assert.equal(getOwnerListingStatus({ isAvailable: true }, { voluntarilyDeactivated: true }).label, 'Compte désactivé');
});

test('la validation et la visibilité déterminent le statut affiché', () => {
  assert.equal(getOwnerListingStatus({ verificationStatus: 'PENDING', isAvailable: true }, {}).label, 'En attente de validation');
  assert.equal(getOwnerListingStatus({ verificationStatus: 'REJECTED', isAvailable: true }, {}).label, 'Refusé');
  assert.equal(getOwnerListingStatus({ verificationStatus: 'VERIFIED', isAvailable: false }, {}).label, 'Masqué');
  assert.equal(getOwnerListingStatus({ verificationStatus: 'VERIFIED', isAvailable: true }, {}).label, 'Disponible');
});
