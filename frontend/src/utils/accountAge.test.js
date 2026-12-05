import { test } from 'node:test';
import assert from 'node:assert/strict';
import { accountAge } from './accountAge.js';

test('affiche les jours, les mois et les années complets', () => {
  const now = new Date(2026, 11, 5, 12);
  assert.equal(accountAge('2026-12-05T08:00:00', now), 'Membre depuis aujourd’hui');
  assert.equal(accountAge('2026-12-04T08:00:00', now), 'Membre depuis 1 jour');
  assert.equal(accountAge('2026-11-06T08:00:00', now), 'Membre depuis 29 jours');
  assert.equal(accountAge('2026-08-05T08:00:00', now), 'Membre depuis 4 mois');
  assert.equal(accountAge('2025-08-05T08:00:00', now), 'Membre depuis 1 an et 4 mois');
  assert.equal(accountAge('2024-12-05T08:00:00', now), 'Membre depuis 2 ans');
});

test('ignore les dates absentes ou invalides', () => {
  assert.equal(accountAge(null), null);
  assert.equal(accountAge('invalide'), null);
});
