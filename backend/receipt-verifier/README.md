# Optional Amazon receipt verifier

This is a native-app billing service, not a website. It has not been deployed. Purchases must stay disabled until the approved product, Amazon app public key, HTTPS endpoint and verification public key are configured and sandbox tests pass.

Run local deterministic tests with `node --test verify.test.mjs`. Start an authorised configured service with `node server.mjs`. Production requires an HTTPS reverse proxy, restricted inbound traffic, durable/routed rate limiting appropriate to the selected host, monitoring and environment-managed secrets. Do not run this development listener as an unreviewed public deployment.

`POST /verify` accepts only an Amazon user ID and receipt ID. No payslip, shift, employer or tax records are sent. The service calls Amazon RVS, validates receipt/SKU/type/environment/cancellation and returns an RSA-SHA256 signed seven-day entitlement assertion bound to hashed user and receipt identifiers. Cancellation produces a signed inactive assertion. Signing keys and the Amazon shared secret stay server-side. The client must pin the matching public key, verify signatures and scope, and refresh expired assertions; existing work records must remain readable.

Source: [Amazon receipt verification](https://developer.amazon.com/docs/in-app-purchasing/iap-rvs-for-android-apps). No live Amazon transaction or production deployment has been performed. The tests use fictional receipts and an ephemeral test key generated in memory.

For an authorised sandbox build, supply Gradle properties `amazonSku`, `receiptVerifierUrl` (HTTPS, including `/verify`) and `receiptSandbox=true`. Put the app-specific Amazon public key in `app/src/main/assets/AppstoreAuthenticationKey.pem` and the verifier's RSA public key in `app/src/main/assets/receipt-verifier-public.pem`. These are public verification keys; private keys and the shared secret belong only in the server environment. Release builds reject sandbox assertions. No keys or live configuration are provided in this repository.
