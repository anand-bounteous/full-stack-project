import { BrowserRouter as Router, Link, Redirect, Route, Switch, useHistory } from 'react-router-dom';
import { currentUser, logout } from './auth.js';
import Home from './pages/Home.jsx';
import Callback from './pages/Callback.jsx';
import Claims from './pages/Claims.jsx';
import Tasks from './pages/Tasks.jsx';

function RequireAuth({ children }) {
  return currentUser() ? children : <Redirect to="/" />;
}

function Header() {
  const history = useHistory();
  const user = currentUser();
  if (!user) return null;

  const isAdjuster = user.roles.includes('ROLE_ADJUSTER');
  const signOut = () => {
    logout();
    history.push('/');
  };

  return (
    <header className="app-header">
      <strong>Insurance Claims</strong>
      <nav>
        <Link to="/claims">My claims</Link>
        {isAdjuster && <Link to="/tasks">Adjuster tasks</Link>}
      </nav>
      <div className="user">
        <span>{user.username}</span>
        <button className="secondary" onClick={signOut}>Sign out</button>
      </div>
    </header>
  );
}

export default function App() {
  return (
    <Router>
      <Header />
      <main className="container">
        <Switch>
          <Route exact path="/" component={Home} />
          <Route path="/callback" component={Callback} />
          <Route path="/claims" render={() => <RequireAuth><Claims /></RequireAuth>} />
          <Route path="/tasks" render={() => <RequireAuth><Tasks /></RequireAuth>} />
          <Redirect to="/" />
        </Switch>
      </main>
    </Router>
  );
}
