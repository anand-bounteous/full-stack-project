import { useCallback, useEffect, useState } from 'react';
import { api, formatMoney } from '../api.js';

const EMPTY_FORM = { policyNumber: 'POL-1001', claimAmount: '', description: '' };

export default function Claims() {
  const [claims, setClaims] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [message, setMessage] = useState(null);
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    api('/api/claims').then(setClaims).catch((err) => setMessage({ type: 'error', text: err.message }));
  }, []);

  useEffect(() => { load(); }, [load]);

  const update = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setMessage(null);
    try {
      const created = await api('/api/claims', {
        method: 'POST',
        body: { ...form, claimAmount: Number(form.claimAmount) },
      });
      setMessage({ type: 'ok', text: `Claim ${created.claimNumber} submitted — status ${created.status}.` });
      setForm(EMPTY_FORM);
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <section className="card">
        <h2>Submit a claim</h2>
        <form className="grid-form" onSubmit={submit}>
          <label>Policy number
            <select value={form.policyNumber} onChange={update('policyNumber')}>
              <option value="POL-1001">POL-1001 (active, limit ₹50,000)</option>
              <option value="POL-1002">POL-1002 (active, limit ₹5,000)</option>
              <option value="POL-1003">POL-1003 (lapsed)</option>
            </select>
          </label>
          <label>Claim amount (₹)
            <input type="number" min="1" step="0.01" required value={form.claimAmount} onChange={update('claimAmount')} />
          </label>
          <label className="span-2">Description
            <textarea rows="3" maxLength="1000" value={form.description} onChange={update('description')} />
          </label>
          <div className="span-2">
            <button type="submit" disabled={busy}>{busy ? 'Submitting…' : 'Submit claim'}</button>
          </div>
        </form>
        {message && <p className={message.type === 'ok' ? 'success' : 'error'}>{message.text}</p>}
      </section>

      <section className="card">
        <div className="row-between">
          <h2>My claims</h2>
          <button className="secondary" onClick={load}>Refresh</button>
        </div>
        {claims.length === 0 ? <p className="hint">No claims yet.</p> : (
          <table>
            <thead>
              <tr><th>Claim</th><th>Policy</th><th>Amount</th><th>Status</th><th>Coverage</th><th>Payment</th></tr>
            </thead>
            <tbody>
              {claims.map((c) => (
                <tr key={c.claimNumber}>
                  <td>{c.claimNumber}</td>
                  <td>{c.policyNumber}</td>
                  <td>{formatMoney(c.claimAmount)}</td>
                  <td><span className={`status status-${c.status.toLowerCase()}`}>{c.status}</span></td>
                  <td>{c.coverageReason || '—'}</td>
                  <td>{c.paymentReference || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  );
}
