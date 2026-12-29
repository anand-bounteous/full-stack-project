# UI (claims-ui)

Written for: frontend engineers new to this repository.

React 17.0.2 with react-router 5 and Vite 4. No state library: the app keeps the access token in `sessionStorage` and calls the API with `fetch`.

## Pages

| Route | Page | Access |
|---|---|---|
| `/` | Home: sign-in button | public; redirects to `/claims` when signed in |
| `/callback` | Completes the OAuth code exchange | public |
| `/claims` | Submit a claim and list your claims | signed in |
| `/tasks` | Adjuster task list with approve/reject | signed in; the nav link shows only for `ROLE_ADJUSTER` |

## Source layout

```
src/
├── main.jsx          ReactDOM.render (no StrictMode: the auth code is single-use)
├── App.jsx           router, header, RequireAuth wrapper
├── auth.js           PKCE login, code exchange, token storage, decoded user
├── api.js            fetch wrapper: bearer token, error handling, money format
├── pages/            Home, Callback, Claims, Tasks
└── styles.css
```

## Authentication

`auth.js` implements Authorization Code + PKCE against claim-service:

1. `startLogin()` creates a verifier and `state`, stores them in `sessionStorage`, and redirects to `/oauth2/authorize`.
2. `/callback` calls `completeLogin()`, which checks `state` and posts the code and verifier to `/oauth2/token`.
3. The access token is stored. `currentUser()` reads `sub` and `roles` from the token and signs the user out when it expires.

The client ID is `claims-ui`. The UI never handles a client secret.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `VITE_AUTH_BASE` | `http://localhost:8080` | Authorization server base URL. Empty string means same origin. |
| `VITE_API_BASE` | `http://localhost:8080` | API base URL. Empty string means same origin. |

These are read with `??`, so an empty string is respected.

## Run

```bash
npm install
npm run dev       # http://localhost:3000 (must match the claims-ui redirect URI)
npm run build     # output in dist/
```

The dev server port must stay 3000. claim-service only allows `http://localhost:3000/callback` for `claims-ui`.

## Demo sign-in

- `alice` / `password`: claimant. Submit claims on `/claims`.
- `bob` / `password`: adjuster. Approve or reject open claims on `/tasks`.

## Notes for developers

- `main.jsx` deliberately omits `React.StrictMode`. The callback page exchanges a single-use code in an effect, and a wrapper that re-runs effects (as StrictMode does in React 18+) would exchange it twice. Keep the effect guarded if StrictMode is added later.
- Claim amounts are sent as numbers. Money is formatted for INR with `Intl.NumberFormat`.
- A `401` from the API clears the token and returns to `/`.
