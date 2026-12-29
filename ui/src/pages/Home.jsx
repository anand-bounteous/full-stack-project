import { useState } from 'react';
import { Redirect } from 'react-router-dom';
import { currentUser, startLogin } from '../auth.js';

export default function Home() {
  const [error, setError] = useState(null);

  if (currentUser()) {
    return <Redirect to="/claims" />;
  }

  const signIn = () => startLogin().catch((err) => setError(err.message));

  return (
    <section className="card narrow">
      <h1>Insurance claim management</h1>
      <p>Sign in with your account to submit and track claims.</p>
      <p className="hint">Demo accounts: <code>alice</code> (claimant) and <code>bob</code> (adjuster), password <code>password</code>.</p>
      <button onClick={signIn}>Sign in</button>
      {error && <p className="error">{error}</p>}
    </section>
  );
}
