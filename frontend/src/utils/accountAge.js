export function accountAge(createdAt, now = new Date()) {
  if (!createdAt) return null;
  const start = new Date(createdAt);
  if (Number.isNaN(start.getTime())) return null;
  let months = (now.getFullYear() - start.getFullYear()) * 12 + now.getMonth() - start.getMonth();
  if (now.getDate() < start.getDate()) months--;
  if (months < 1) {
    const today = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
    const joined = Date.UTC(start.getFullYear(), start.getMonth(), start.getDate());
    const days = Math.floor((today - joined) / 86400000);
    return days <= 0 ? 'Membre depuis aujourd’hui' : `Membre depuis ${days} ${days === 1 ? 'jour' : 'jours'}`;
  }
  const years = Math.floor(months / 12);
  const remainingMonths = months % 12;
  const parts = [];
  if (years) parts.push(`${years} ${years === 1 ? 'an' : 'ans'}`);
  if (remainingMonths) parts.push(`${remainingMonths} mois`);
  return `Membre depuis ${parts.join(' et ')}`;
}
