import { useEffect, useState } from 'react';
import { getOwnerBookings } from '../../services/api';

export default function useOwnerBookingCount(userId) {
  const [count, setCount] = useState(null);
  useEffect(() => {
    if (!userId) return;
    let active = true;
    const refresh = async () => {
      try { const data = await getOwnerBookings(userId); if (active) setCount(Array.isArray(data) ? data.length : null); }
      catch { if (active) setCount(null); }
    };
    refresh();
    const timer = setInterval(() => { if (!document.hidden) refresh(); }, 30000);
    window.addEventListener('focus', refresh);
    return () => { active = false; clearInterval(timer); window.removeEventListener('focus', refresh); };
  }, [userId]);
  return count;
}
