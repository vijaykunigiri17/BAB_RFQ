import { useEffect, useState } from 'react';

export default function Countdown({ target, label }) {
  const [now, setNow] = useState(Date.now());

  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(id);
  }, []);

  if (!target) return <span className="muted">—</span>;
  const ms = new Date(target).getTime() - now;

  if (ms <= 0) {
    return <span className="muted">{label || 'Closed'}</span>;
  }

  const totalSec = Math.floor(ms / 1000);
  const h = Math.floor(totalSec / 3600);
  const m = Math.floor((totalSec % 3600) / 60);
  const s = totalSec % 60;
  const urgent = ms < 60 * 1000;

  const text = h > 0
    ? `${h}h ${String(m).padStart(2, '0')}m ${String(s).padStart(2, '0')}s`
    : `${m}m ${String(s).padStart(2, '0')}s`;

  return <span className={`countdown ${urgent ? 'urgent' : ''}`}>{text}</span>;
}
