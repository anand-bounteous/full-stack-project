import ReactDOM from 'react-dom';
import App from './App.jsx';
import './styles.css';

// StrictMode is intentionally omitted: the OAuth callback page exchanges a single-use code.
ReactDOM.render(<App />, document.getElementById('root'));
