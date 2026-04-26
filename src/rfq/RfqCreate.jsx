import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import client from '../api/client.js';

const localToInstant = (localValue) => {
  if (!localValue) return null;
  return new Date(localValue).toISOString();
};

// Returns "YYYY-MM-DDTHH:mm" in the user's local timezone — what <input type="datetime-local"> expects.
const minutesFromNow = (m) => {
  const d = new Date(Date.now() + m * 60 * 1000);
  d.setSeconds(0, 0);
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
};

export default function RfqCreate() {
  const navigate = useNavigate();
  const [form, setForm] = useState({
    referenceId: `RFQ-${Date.now()}`,
    name: '',
    bidStartAt: minutesFromNow(1),
    bidCloseAt: minutesFromNow(6),
    forcedBidCloseAt: minutesFromNow(16),
    pickupDate: '',
    triggerWindowMinutes: 2,
    extensionDurationMinutes: 2,
    triggerTypes: ['BID_RECEIVED'],
  });
  const [err, setErr] = useState(null);
  const [busy, setBusy] = useState(false);

  const update = (k, v) => setForm(prev => ({ ...prev, [k]: v }));

  const toggleTrigger = (type) => {
    setForm(prev => {
      const has = prev.triggerTypes.includes(type);
      const next = has ? prev.triggerTypes.filter(t => t !== type) : [...prev.triggerTypes, type];
      return { ...prev, triggerTypes: next };
    });
  };

  const submit = async (e) => {
    e.preventDefault();
    setErr(null);
    if (form.triggerTypes.length === 0) {
      setErr('Select at least one extension trigger.');
      return;
    }
    setBusy(true);
    try {
      const body = {
        referenceId: form.referenceId,
        name: form.name,
        bidStartAt: localToInstant(form.bidStartAt),
        bidCloseAt: localToInstant(form.bidCloseAt),
        forcedBidCloseAt: localToInstant(form.forcedBidCloseAt),
        pickupDate: form.pickupDate || null,
        auctionConfig: {
          triggerWindowMinutes: Number(form.triggerWindowMinutes),
          extensionDurationMinutes: Number(form.extensionDurationMinutes),
          triggerTypes: form.triggerTypes,
        },
      };
      const { data } = await client.post('/rfqs', body);
      navigate(`/auctions/${data.id}`);
    } catch (e) {
      const details = e.response?.data?.details;
      const fields = details && typeof details === 'object'
        ? Object.entries(details).map(([k, v]) => `${k}: ${v}`).join('; ')
        : null;
      setErr(fields || e.response?.data?.message || 'Create failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="container" style={{ maxWidth: 720 }}>
      <h2>Create RFQ (British Auction)</h2>
      <form onSubmit={submit} className="card">
        <div className="row">
          <div className="col">
            <div className="form-group">
              <label>Reference ID *</label>
              <input value={form.referenceId} onChange={e => update('referenceId', e.target.value)} required />
            </div>
          </div>
          <div className="col">
            <div className="form-group">
              <label>RFQ Name *</label>
              <input value={form.name} onChange={e => update('name', e.target.value)} placeholder="e.g. Mumbai → Delhi LTL" required />
            </div>
          </div>
        </div>

        <div className="row">
          <div className="col">
            <div className="form-group">
              <label>Bid Start *</label>
              <input type="datetime-local" value={form.bidStartAt} onChange={e => update('bidStartAt', e.target.value)} required />
            </div>
          </div>
          <div className="col">
            <div className="form-group">
              <label>Bid Close *</label>
              <input type="datetime-local" value={form.bidCloseAt} onChange={e => update('bidCloseAt', e.target.value)} required />
            </div>
          </div>
          <div className="col">
            <div className="form-group">
              <label>Forced Bid Close *</label>
              <input type="datetime-local" value={form.forcedBidCloseAt} onChange={e => update('forcedBidCloseAt', e.target.value)} required />
            </div>
          </div>
        </div>

        <div className="form-group">
          <label>Pickup / Service Date</label>
          <input type="date" value={form.pickupDate} onChange={e => update('pickupDate', e.target.value)} />
        </div>

        <h3>British Auction Configuration</h3>

        <div className="row">
          <div className="col">
            <div className="form-group">
              <label>Trigger Window X (minutes) *</label>
              <input type="number" min="1" value={form.triggerWindowMinutes}
                     onChange={e => update('triggerWindowMinutes', e.target.value)} required />
            </div>
          </div>
          <div className="col">
            <div className="form-group">
              <label>Extension Duration Y (minutes) *</label>
              <input type="number" min="1" value={form.extensionDurationMinutes}
                     onChange={e => update('extensionDurationMinutes', e.target.value)} required />
            </div>
          </div>
        </div>

        <div className="form-group">
          <label>Extension Triggers (select one or more) *</label>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6, padding: '6px 0' }}>
            {[
              { key: 'BID_RECEIVED',     label: 'Bid received in last X minutes' },
              { key: 'ANY_RANK_CHANGE',  label: 'Any supplier rank change in last X minutes' },
              { key: 'L1_RANK_CHANGE',   label: 'Lowest bidder (L1) rank change in last X minutes' },
            ].map(opt => (
              <label key={opt.key} style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 'normal', cursor: 'pointer' }}>
                <input
                  type="checkbox"
                  style={{ width: 'auto' }}
                  checked={form.triggerTypes.includes(opt.key)}
                  onChange={() => toggleTrigger(opt.key)}
                />
                <span>{opt.label}</span>
              </label>
            ))}
          </div>
          <div className="muted" style={{ fontSize: 12 }}>
            If multiple are selected, the auction extends when ANY of them fires (logical OR).
          </div>
        </div>

        {err && <div className="error">{err}</div>}
        <button type="submit" className="primary" disabled={busy}>
          {busy ? 'Creating…' : 'Create RFQ'}
        </button>
      </form>
    </div>
  );
}
