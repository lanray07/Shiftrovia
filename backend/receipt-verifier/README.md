# Amazon receipt verifier

Production uses Cloudflare Workers at `https://shiftrovia-receipts.lanraybanks.workers.dev`. Approved SKU: `shiftrovia_premium_lifetime`, one-time £4.99 UK base price. The Amazon item remains an unsubmitted draft. Ordinary Android builds keep billing disabled. See [production evidence and remaining gates](../../deliverables/reports/PRODUCTION_BILLING_SIGNING.md).

`POST /verify` accepts Amazon user/receipt identifiers, calls Amazon RVS, validates SKU/type/environment/cancellation, and returns an RSA-SHA256 seven-day assertion bound to identifier hashes. Work records are never sent. The client checks scope, signature, environment and expiry with a pinned public key. Production rejects sandbox/test/beta receipts. No valid production paid receipt has been tested yet.

`/healthz` checks liveness. `/readyz` checks configuration and exposes only public app/environment/SKU/key identity. Readiness cannot certify valid store transactions. See `../../production/release.json`.

## Checks

```powershell
npm ci --ignore-scripts
npm test
npm run check:worker
```

Tests cover Node HTTP boundaries, strict configuration, receipt scope/signatures, actual workerd RSA/limiter execution and real workerd outbound fetch against a controlled upstream. Workerd uses manual redirect handling with explicit rejection of every redirect. The account secret in Amazon's URL is never forwarded to a redirect target.

## Secrets and deployment

Keep `AMAZON_SHARED_SECRET`, `ENTITLEMENT_SIGNING_KEY` and `ENTITLEMENT_PUBLIC_KEY_SHA256` in Cloudflare secrets. Optional encrypted PEMs also use `ENTITLEMENT_KEY_PASSPHRASE`. Public variables and bindings belong in `wrangler.jsonc`.

`tools/configure_cloudflare.ps1 -CreateIdentity` creates a dedicated verifier identity in owner-only current-user DPAPI storage and refuses overwrites. `-UploadSecrets` reads protected credentials, validates the public pin and pipes JSON through stdin. No plaintext secret file or secret-bearing command arguments are used. Keep recoverable owner backups outside Git.

Use the existing Cloudflare account and pinned CLI with `npm run deploy`. No paid plan or subscription was created. Review shared free quotas and capacity before launch. The native limiter uses account-identifier hashes; limits are approximate and per Cloudflare location. They are not a strict global abuse/cost cap.

Worker observability is disabled. Application code does not log bodies, receipt/user identifiers or secret-bearing Amazon URLs and has no receipt database. Cloudflare infrastructure practices still apply; see [privacy](../../PRIVACY.md). Never enable URL/exception logging that exposes the upstream secret.

`server.mjs` is an optional controlled Node listener behind appropriate HTTPS ingress. It rejects incomplete/sandbox CLI configuration, validates body/media size and has a bounded per-process limiter, not shared replica state. `local-sandbox.mjs` remains loopback-only with explicit sandbox environment/test keys. Test assets never enter main/release source sets. See [sandbox workflow](../../deliverables/reports/AMAZON_BILLING_SANDBOX.md) and [Amazon RVS](https://developer.amazon.com/docs/in-app-purchasing/iap-rvs-for-android-apps).
