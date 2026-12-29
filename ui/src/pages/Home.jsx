import { useState } from 'react';
import { Redirect, useHistory } from 'react-router-dom';
import { currentUser, signIn } from '../session.js';

const EMPTY = { accessKeyId: '', secretAccessKey: '', sessionToken: '' };

export default function Home() {
  const history = useHistory();
  const [form, setForm] = useState(EMPTY);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  if (currentUser()) {
    return <Redirect to="/claims" />;
  }

  const update = (field) => (e) => setForm({ ...form, [field]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await signIn(form);
      history.replace('/claims');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="card narrow">
      <h1>Sign in with AWS IAM</h1>
      <p>Enter the access key of your IAM user. Requests are signed with AWS SigV4 and verified by AWS STS.</p>
      <form className="stack" onSubmit={submit}>
        <label>Access key ID
          <input required autoComplete="off" value={form.accessKeyId} onChange={update('accessKeyId')} />
        </label>
        <label>Secret access key
          <input required type="password" autoComplete="off" value={form.secretAccessKey} onChange={update('secretAccessKey')} />
        </label>
        <label>Session token <span className="hint">(only for temporary credentials)</span>
          <input autoComplete="off" value={form.sessionToken} onChange={update('sessionToken')} />
        </label>
        <button type="submit" disabled={busy}>{busy ? 'Checking…' : 'Sign in'}</button>
      </form>
      {error && <p className="error">{error}</p>}
      <p className="hint">Demo IAM users: <code>alice</code> (claimant) and <code>bob</code> (adjuster). Their keys are created by the infrastructure setup.</p>
    </section>
  );
}
