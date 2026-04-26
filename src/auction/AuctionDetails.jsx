import { useEffect, useState, useCallback, useRef } from 'react';
import { useParams } from 'react-router-dom';
import client from '../api/client.js';
import Countdown from '../components/Countdown.jsx';
import BidForm from './BidForm.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

const triggerLabel = {
  BID_RECEIVED: 'Bid received in last X min',
  ANY_RANK_CHANGE: 'Any supplier rank change in last X min',
  L1_RANK_CHANGE: 'Lowest bidder (L1) change in last X min',
};

const eventMeta = {
  RFQ_CREATED:       { label: 'RFQ created',         tone: '#6b7280' },
  ACTIVATED:         { label: 'Auction activated',   tone: '#16a34a' },
  BID_SUBMITTED:     { label: 'Bid submitted',       tone: '#2563eb' },
  EXTENSION:         { label: 'Auction extended',    tone: '#f59e0b' },
  EXTENSION_SKIPPED: { label: 'Extension skipped',   tone: '#9ca3af' },
  CLOSED:            { label: 'Auction closed',      tone: '#6b7280' },
  FORCE_CLOSED:      { label: 'Force-closed',        tone: '#ef4444' },
};

const relativeTime = (iso) => {
  const ms = Date.now() - new Date(iso).getTime();
  if (ms < 5_000)        return 'just now';
  if (ms < 60_000)       return `${Math.floor(ms / 1000)}s ago`;
  if (ms < 3_600_000)    return `${Math.floor(ms / 60_000)}m ago`;
  if (ms < 86_400_000)   return `${Math.floor(ms / 3_600_000)}h ago`;
  return new Date(iso).toLocaleString();
};

export default function AuctionDetails() {
  const { id } = useParams();
  const { user } = useAuth();
  const [details, setDetails] = useState(null);
  const [err, setErr] = useState(null);
  const [flash, setFlash] = useState(null);    // { from, to } when an extension is detected
  const prevExtensionsRef = useRef(null);
  const prevCloseRef = useRef(null);

  const refresh = useCallback(async () => {
    try {
      const { data } = await client.get(`/rfqs/${id}/details`);

      // Detect a new extension between polls and flash a banner.
      const prevExt = prevExtensionsRef.current;
      const prevClose = prevCloseRef.current;
      if (prevExt != null && data.totalExtensions > prevExt && prevClose) {
        setFlash({ from: prevClose, to: data.bidCloseAt });
        setTimeout(() => setFlash(null), 6000);
      }
      prevExtensionsRef.current = data.totalExtensions;
      prevCloseRef.current = data.bidCloseAt;

      setDetails(data);
      setErr(null);
    } catch (e) {
      setErr(e.response?.data?.message || 'Failed to load auction');
    }
  }, [id]);

  useEffect(() => {
    refresh();
    const t = setInterval(refresh, 3000);
    return () => clearInterval(t);
  }, [refresh]);

  if (err) return <div className="container"><div className="error">{err}</div></div>;
  if (!details) return <div className="container">Loading…</div>;

  const isActive = details.status === 'ACTIVE';
  const isSupplier = user?.role === 'SUPPLIER';
  const canBid = isSupplier && isActive;

  const supplierStatusMessage = () => {
    switch (details.status) {
      case 'DRAFT':
        return `Bidding hasn't started yet. Opens at ${new Date(details.bidStartAt).toLocaleString()}.`;
      case 'CLOSED':
        return `Auction closed at ${new Date(details.bidCloseAt).toLocaleString()}. No further bids accepted.`;
      case 'FORCE_CLOSED':
        return `Auction force-closed at ${new Date(details.forcedBidCloseAt).toLocaleString()}. No further bids accepted.`;
      default:
        return null;
    }
  };

  return (
    <div className="container">
      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 16, flexWrap: 'wrap' }}>
          <h2 style={{ margin: 0 }}>{details.name}</h2>
          <span className="muted">[{details.referenceId}]</span>
          <span className={`status-badge status-${details.status}`}>{details.status}</span>
          <div style={{ flex: 1 }} />
          <div style={{ textAlign: 'right', display: 'flex', gap: 24 }}>
            <div>
              <div className="muted" style={{ fontSize: 12 }}>Bid close in</div>
              <Countdown target={details.bidCloseAt} />
              <div className="muted" style={{ fontSize: 11 }}>
                may extend, capped at hard close
              </div>
            </div>
            <div>
              <div className="muted" style={{ fontSize: 12 }}>Hard close in</div>
              <Countdown target={details.forcedBidCloseAt} />
              <div className="muted" style={{ fontSize: 11 }}>
                absolute deadline
              </div>
            </div>
          </div>
        </div>
        <div className="row" style={{ marginTop: 12, fontSize: 13 }}>
          <div className="col"><strong>Buyer:</strong> {details.buyerName}</div>
          <div className="col"><strong>Bid start:</strong> {new Date(details.bidStartAt).toLocaleString()}</div>
          <div className="col"><strong>Original close:</strong> {new Date(details.originalBidCloseAt).toLocaleString()}</div>
          <div className="col"><strong>Current close:</strong> {new Date(details.bidCloseAt).toLocaleString()}</div>
          <div className="col"><strong>Hard close:</strong> {new Date(details.forcedBidCloseAt).toLocaleString()}</div>
          {details.pickupDate && <div className="col"><strong>Pickup:</strong> {details.pickupDate}</div>}
          <div className="col"><strong>Extensions so far:</strong> {details.totalExtensions}</div>
        </div>
        {flash && (
          <div
            style={{
              marginTop: 12,
              padding: '10px 14px',
              background: '#fef3c7',
              border: '1px solid #f59e0b',
              borderRadius: 6,
              color: '#92400e',
              fontSize: 14,
            }}
          >
            <strong>Auction just extended.</strong>{' '}
            Close moved from {new Date(flash.from).toLocaleTimeString()} to {new Date(flash.to).toLocaleTimeString()}.
          </div>
        )}
      </div>

      {isSupplier && (
        <div
          className="card"
          style={{ borderLeft: `4px solid ${canBid ? '#16a34a' : '#9ca3af'}` }}
        >
          <h3 style={{ marginTop: 0 }}>
            {canBid ? 'Submit Your Bid' : 'Bidding'}
            <span className={`status-badge status-${details.status}`} style={{ marginLeft: 12, verticalAlign: 'middle' }}>
              {details.status}
            </span>
          </h3>
          {canBid ? (
            <BidForm rfqId={id} onSubmitted={refresh} />
          ) : (
            <div className="muted">{supplierStatusMessage()}</div>
          )}
        </div>
      )}

      <div className="row">
        <div className="col" style={{ flex: 2 }}>
          <div className="card">
            <h3>Ranked Bids ({details.rankedBids.length})</h3>
            <table>
              <thead>
                <tr>
                  <th>Rank</th>
                  <th>Supplier</th>
                  <th>Carrier</th>
                  <th>Freight</th>
                  <th>Origin</th>
                  <th>Destination</th>
                  <th>Total</th>
                  <th>Transit (h)</th>
                  <th>Validity</th>
                  <th>Submitted</th>
                </tr>
              </thead>
              <tbody>
                {details.rankedBids.length === 0 && (
                  <tr><td colSpan={10} className="muted" style={{ textAlign: 'center', padding: 16 }}>No bids yet</td></tr>
                )}
                {details.rankedBids.map(b => (
                  <tr key={b.bidId}>
                    <td><span className={`rank-pill rank-${b.rank}`}>L{b.rank}</span></td>
                    <td>{b.supplierName}</td>
                    <td>{b.carrierName}</td>
                    <td>{b.freightCharges}</td>
                    <td>{b.originCharges}</td>
                    <td>{b.destinationCharges}</td>
                    <td><strong>{b.totalAmount}</strong></td>
                    <td>{b.transitTimeHours}</td>
                    <td>{new Date(b.quoteValidityUntil).toLocaleString()}</td>
                    <td>{new Date(b.submittedAt).toLocaleString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

        </div>

        <div className="col">
          <div className="card">
            <h3>Auction Configuration</h3>
            <p><strong>Trigger window (X):</strong> {details.auctionConfig.triggerWindowMinutes} min</p>
            <p><strong>Extension duration (Y):</strong> {details.auctionConfig.extensionDurationMinutes} min</p>
            <div>
              <strong>Extension triggers:</strong>
              <ul style={{ margin: '6px 0 0 18px', padding: 0 }}>
                {(details.auctionConfig.triggerTypes || []).map(t => (
                  <li key={t}>{triggerLabel[t] || t}</li>
                ))}
              </ul>
              {(details.auctionConfig.triggerTypes || []).length > 1 && (
                <div className="muted" style={{ fontSize: 12 }}>
                  Auction extends when ANY of these fires.
                </div>
              )}
            </div>
          </div>

          <div className="card">
            <h3>Activity Log</h3>
            <ul className="timeline">
              {details.activity.length === 0 && <li className="muted">No activity yet</li>}
              {details.activity.map(a => {
                const meta = eventMeta[a.eventType] || { label: a.eventType, tone: '#6b7280' };
                return (
                  <li
                    key={a.id}
                    className={`event-${a.eventType}`}
                    style={{ borderLeftColor: meta.tone }}
                  >
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', gap: 8 }}>
                      <span style={{ color: meta.tone, fontWeight: 600 }}>{meta.label}</span>
                      <span className="ts" title={new Date(a.createdAt).toLocaleString()}>
                        {relativeTime(a.createdAt)}
                      </span>
                    </div>
                    <div style={{ marginTop: 4 }}>{a.description}</div>
                    {a.actorName && (
                      <div className="muted" style={{ fontSize: 12, marginTop: 2 }}>
                        by {a.actorName}
                      </div>
                    )}
                  </li>
                );
              })}
            </ul>
          </div>
        </div>
      </div>
    </div>
  );
}
