import { useEffect, useState } from 'react';
import { useHistory } from 'react-router-dom';
import { completeLogin } from '../auth.js';

export default function Callback() {
  const history = useHistory();
  const [error, setError] = useState(null);

  useEffect(() => {
    completeLogin(window.location.search)
      .then(() => history.replace('/claims'))
      .catch((err) => setError(err.message));
    // The authorization code is single-use; this effect must run exactly once.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (error) {
    return (
      <section className="card narrow">
        <h1>Sign-in failed</h1>
        <p className="error">{error}</p>
        <a href="/">Back to sign in</a>
      </section>
    );
  }
  return <p>Completing sign-in…</p>;
}
