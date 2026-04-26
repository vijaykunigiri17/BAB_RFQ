import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import client from '../api/client.js';
import Countdown from '../components/Countdown.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

export default function RfqList() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [rows, setRows] = useState([]);
  const [err, setErr] = useState(null);

  const refresh = async () => {
    try {
      const { data } = await client.get('/rfqs');
      setRows(data);
      setErr(null);
    } catch (e) {
      setErr(e.response?.data?.message || 'Failed to load auctions');
    }
  };

  useEffect(() => {
    refresh();
    const id = setInterval(refresh, 5000);
    return () => clearInterval(id);
  }, []);

  return (
    <div className="container">
      <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>British Auctions</h2>
        <span className="muted">live</span>
        <div style={{ flex: 1 }} />
        {user?.role === 'BUYER' && <Link to="/rfqs/new" className="primary" style={{ background: '#2563eb', color: '#fff', padding: '8px 14px', borderRadius: 4 }}>+ New RFQ</Link>}
      </div>

      {err && <div className="error">{err}</div>}

      <div className="card" style={{ padding: 0 }}>
        <table>
          <thead>
            <tr>
              <th>Ref ID</th>
              <th>Name</th>
              <th>Buyer</th>
              <th>Status</th>
              <th>Lowest Bid</th>
              <th>Bid Close</th>
              <th>Forced Close</th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 && (
              <tr><td colSpan={7} className="muted" style={{ textAlign: 'center', padding: 24 }}>No auctions yet</td></tr>
            )}
            {rows.map(r => (
              <tr key={r.id} onClick={() => navigate(`/auctions/${r.id}`)}>
                <td>{r.referenceId}</td>
                <td>{r.name}</td>
                <td>{r.buyerName}</td>
                <td><span className={`status-badge status-${r.status}`}>{r.status}</span></td>
                <td>{r.currentLowestBid != null ? `${r.currentLowestBid} (${r.currentLowestSupplier})` : '—'}</td>
                <td>
                  {new Date(r.bidCloseAt).toLocaleString()}<br />
                  <span className="muted">in </span><Countdown target={r.bidCloseAt} />
                </td>
                <td>{new Date(r.forcedBidCloseAt).toLocaleString()}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
