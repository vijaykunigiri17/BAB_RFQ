import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import client from '../api/client.js';
import { useAuth } from './AuthContext.jsx';

export default function Register() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({
    name: '',
    email: '',
    password: '',
    confirmPassword: '',
    role: 'SUPPLIER',
  });
  const [err, setErr] = useState(null);
  const [busy, setBusy] = useState(false);

  const update = (k, v) => setForm(prev => ({ ...prev, [k]: v }));

  const submit = async (e) => {
    e.preventDefault();
    setErr(null);
    if (form.password.length < 6) {
      setErr('Password must be at least 6 characters.');
      return;
    }
    if (form.password !== form.confirmPassword) {
      setErr('Passwords do not match.');
      return;
    }
    setBusy(true);
    try {
      await client.post('/auth/register', {
        email: form.email,
        password: form.password,
        name: form.name,
        role: form.role,
      });
      // Auto-login after successful registration
      await login(form.email, form.password);
      navigate('/auctions', { replace: true });
    } catch (e) {
      const details = e.response?.data?.details;
      const fields = details && typeof details === 'object'
        ? Object.entries(details).map(([k, v]) => `${k}: ${v}`).join('; ')
        : null;
      setErr(fields || e.response?.data?.message || 'Registration failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="container" style={{ maxWidth: 460, marginTop: 60 }}>
      <div className="card">
        <h2>Create an account</h2>
        <form onSubmit={submit}>
          <div className="form-group">
            <label>Full name *</label>
            <input value={form.name} onChange={(e) => update('name', e.target.value)} required />
          </div>
          <div className="form-group">
            <label>Email *</label>
            <input type="email" value={form.email} onChange={(e) => update('email', e.target.value)} required />
          </div>
          <div className="form-group">
            <label>Role *</label>
            <select value={form.role} onChange={(e) => update('role', e.target.value)}>
              <option value="BUYER">Buyer (creates RFQs)</option>
              <option value="SUPPLIER">Supplier (submits bids)</option>
            </select>
          </div>
          <div className="form-group">
            <label>Password * (min 6 chars)</label>
            <input type="password" value={form.password} onChange={(e) => update('password', e.target.value)} required minLength={6} />
          </div>
          <div className="form-group">
            <label>Confirm password *</label>
            <input type="password" value={form.confirmPassword} onChange={(e) => update('confirmPassword', e.target.value)} required minLength={6} />
          </div>
          {err && <div className="error">{err}</div>}
          <button className="primary" type="submit" disabled={busy}>
            {busy ? 'Creating account…' : 'Create account'}
          </button>
        </form>
        <hr style={{ margin: '20px 0' }} />
        <div className="muted" style={{ fontSize: 13 }}>
          Already have an account? <Link to="/login">Sign in</Link>
        </div>
      </div>
    </div>
  );
}
