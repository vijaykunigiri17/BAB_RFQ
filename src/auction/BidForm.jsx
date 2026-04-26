import { useState } from 'react';
import client from '../api/client.js';

const initial = {
  carrierName: '',
  freightCharges: '',
  originCharges: '',
  destinationCharges: '',
  transitTimeHours: '',
  quoteValidityUntil: '',
};

export default function BidForm({ rfqId, onSubmitted }) {
  const [form, setForm] = useState(initial);
  const [err, setErr] = useState(null);
  const [msg, setMsg] = useState(null);
  const [busy, setBusy] = useState(false);

  const update = (k, v) => setForm(prev => ({ ...prev, [k]: v }));

  const submit = async (e) => {
    e.preventDefault();
    setErr(null);
    setMsg(null);
    setBusy(true);
    try {
      const body = {
        carrierName: form.carrierName,
        freightCharges: Number(form.freightCharges),
        originCharges: Number(form.originCharges),
        destinationCharges: Number(form.destinationCharges),
        transitTimeHours: Number(form.transitTimeHours),
        quoteValidityUntil: new Date(form.quoteValidityUntil).toISOString(),
      };
      const { data } = await client.post(`/rfqs/${rfqId}/bids`, body);
      const ext = data.auctionExtended ? ` Auction extended! New close: ${new Date(data.newBidCloseAt).toLocaleString()}.` : '';
      setMsg(`Bid submitted — total ${data.totalAmount}, rank L${data.rank}.${ext}`);
      setForm(initial);
      onSubmitted?.();
    } catch (e) {
      const details = e.response?.data?.details;
      const fields = details && typeof details === 'object'
        ? Object.entries(details).map(([k, v]) => `${k}: ${v}`).join('; ')
        : null;
      setErr(fields || e.response?.data?.message || 'Bid failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <form onSubmit={submit}>
      <div className="row">
        <div className="col">
          <div className="form-group">
            <label>Carrier Name *</label>
            <input value={form.carrierName} onChange={e => update('carrierName', e.target.value)} required />
          </div>
        </div>
        <div className="col">
          <div className="form-group">
            <label>Transit Time (hours) *</label>
            <input type="number" min="1" value={form.transitTimeHours}
                   onChange={e => update('transitTimeHours', e.target.value)} required />
          </div>
        </div>
      </div>
      <div className="row">
        <div className="col">
          <div className="form-group">
            <label>Freight *</label>
            <input type="number" step="0.01" min="0" value={form.freightCharges}
                   onChange={e => update('freightCharges', e.target.value)} required />
          </div>
        </div>
        <div className="col">
          <div className="form-group">
            <label>Origin *</label>
            <input type="number" step="0.01" min="0" value={form.originCharges}
                   onChange={e => update('originCharges', e.target.value)} required />
          </div>
        </div>
        <div className="col">
          <div className="form-group">
            <label>Destination *</label>
            <input type="number" step="0.01" min="0" value={form.destinationCharges}
                   onChange={e => update('destinationCharges', e.target.value)} required />
          </div>
        </div>
      </div>
      <div className="form-group">
        <label>Quote Valid Until *</label>
        <input type="datetime-local" value={form.quoteValidityUntil}
               onChange={e => update('quoteValidityUntil', e.target.value)} required />
      </div>
      {err && <div className="error">{err}</div>}
      {msg && <div className="success">{msg}</div>}
      <button type="submit" className="primary" disabled={busy}>
        {busy ? 'Submitting…' : 'Submit Bid'}
      </button>
    </form>
  );
}
