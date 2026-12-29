import { useCallback, useEffect, useState } from 'react';
import { api, formatMoney } from '../api.js';

export default function Tasks() {
  const [tasks, setTasks] = useState([]);
  const [message, setMessage] = useState(null);

  const load = useCallback(() => {
    api('/api/tasks').then(setTasks).catch((err) => setMessage({ type: 'error', text: err.message }));
  }, []);

  useEffect(() => { load(); }, [load]);

  const decide = async (taskId, approved) => {
    setMessage(null);
    try {
      await api(`/api/tasks/${taskId}/complete`, { method: 'POST', body: { approved } });
      setMessage({ type: 'ok', text: approved ? 'Claim approved; payment requested.' : 'Claim rejected.' });
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  };

  return (
    <section className="card">
      <div className="row-between">
        <h2>Open adjudication tasks</h2>
        <button className="secondary" onClick={load}>Refresh</button>
      </div>
      {message && <p className={message.type === 'ok' ? 'success' : 'error'}>{message.text}</p>}
      {tasks.length === 0 ? <p className="hint">No tasks waiting for a decision.</p> : (
        <table>
          <thead>
            <tr><th>Claim</th><th>Amount</th><th>Task</th><th>Created</th><th>Decision</th></tr>
          </thead>
          <tbody>
            {tasks.map((t) => (
              <tr key={t.taskId}>
                <td>{t.claimNumber}</td>
                <td>{formatMoney(t.claimAmount)}</td>
                <td>{t.name}</td>
                <td>{new Date(t.createdAt).toLocaleString()}</td>
                <td className="actions">
                  <button onClick={() => decide(t.taskId, true)}>Approve</button>
                  <button className="danger" onClick={() => decide(t.taskId, false)}>Reject</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
