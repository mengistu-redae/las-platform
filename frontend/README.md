# las-web

The LAS staff web app (React 18 + TypeScript + Vite). See `docs/system-design.md` for the
platform design and `CLAUDE.md` for the coding rules.

```
npm ci
npm run dev      # dev server, proxies /api to http://localhost:8080
npm run lint
npm test
npm run build
```

Copy `.env.example` to `.env` and point `VITE_OIDC_AUTHORITY` / `VITE_OIDC_CLIENT_ID` at the
Keycloak realm `las` client `las-web` (see `infra/docker-compose.yml`).
