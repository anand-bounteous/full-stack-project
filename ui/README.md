# UI (claims-ui)

Written for: frontend engineers new to this repository.

React 17.0.2 with react-router 5 and Vite 4. No state library. The UI signs each API request with AWS SigV4 in the browser, using the signed-in user's IAM access key.

## Pages

| Route | Page | Access |
|---|---|---|
| `/` | Home: IAM sign-in form | public; redirects to `/claims` when signed in |
| `/claims` | Submit a claim and list your claims | signed in |
| `/tasks` | Adjuster task list with approve/reject | signed in; the nav link shows only for `ROLE_ADJUSTER` |

## Source layout

```
src/
├── main.jsx          ReactDOM.render
├── App.jsx           router, header, RequireAuth wrapper
├── config.js         API base URL
├── iam.js            browser SigV4 signer for the X-Iam-Auth header
├── session.js        sign-in (checks /api/me), sign-out, current user, stored credentials
├── api.js            fetch wrapper: signs each request, error handling, money format
├── pages/            Home, Claims, Tasks
└── styles.css
```

## Sign-in

1. The user enters an IAM access key ID and secret (and a session token for temporary credentials).
2. `signIn()` calls `GET /api/me` with a signed `X-Iam-Auth` header. The service accepts the request only for a known IAM principal, and returns the user name and roles.
3. The credentials and the user are kept in `sessionStorage`, so they last for the browser tab.

Every later call goes through `api()`, which builds a fresh signature for each request. A `401` clears the stored credentials and returns to `/`.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `VITE_API_BASE` | `http://localhost:8080` | API base URL. An empty string means same origin, which is how CloudFront is set up in AWS. |

The value is read with `??`, so an empty string is respected.

## Run

```bash
npm install
npm run dev       # http://localhost:3000
npm run build     # output in dist/
```

For AWS, build with same-origin settings: `VITE_API_BASE= npm run build`, then upload `dist/` to the S3 bucket (see [infrastructure](../docs/infrastructure.md)).

## Verification

The browser signer produces the same signature as the Java signer (`IamRequestSigner`) for the same request and time, including a session token. This was checked by running both and comparing. If you change `iam.js`, repeat that check.

## Notes for developers

- `main.jsx` deliberately omits `React.StrictMode`. The sign-in flow is no longer tied to single-use codes, but keep the note in mind if you add effects that call the API.
- Claim amounts are sent as numbers. Money is formatted for INR with `Intl.NumberFormat`.
- Credentials are stored in `sessionStorage`. This is a sample choice (see [security](../docs/security.md)).
