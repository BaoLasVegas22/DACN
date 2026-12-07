# Mockup implementation checklist

- [x] Workspace data: employer totals/series owned by that employer; admin totals/series, user filters/pages and joined activity. Verify API integration tests for scope, counts, ordering and invalid filters.
- [x] Catalog: add/archive/restore industry and skill through moderator-only APIs, duplicate validation and preserved historical references. Verify migration and public filters.
- [x] Employer FE: overview, posts, application/screening links, interviews, company and notifications with vertical navigation, real counts and guided forms. Verify build and browser interactions.
- [x] Admin FE: users, moderation, catalogs, reporting/export, AI status and audit as separate navigable screens. Verify all actions and responsive tables/charts.
- [x] Password change: current password checked, limits and CSRF enforced, all old sessions revoked, form clears secrets and returns to login. Verify API/browser cases.
- [x] DeepSeek boundary: server credentials, strict response parsing, timeout/provider errors, positive budget/readiness gate and persistent reservations. Verify with local HTTP server; no paid calls.
- [x] AI features: candidate recommendations/chat and employer screening/chat with consent, owned data, source-linked results and manual decisions. Verify input/output contracts and rejected/invented IDs.
- [x] Finish: full JavaScript/backend suites, production build, isolated end-to-end workflow, responsive/browser/error checks, updated docs and local running app. Report actual limits.
