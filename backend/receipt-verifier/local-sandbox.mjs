// Explicit developer-only listener. No public binding or production RVS/secret support.
import { createServer } from 'node:https';
import { readFileSync, writeFileSync, existsSync } from 'node:fs';
import { resolve, join } from 'node:path';
import { verifyReceipt } from './verify.mjs';

const directory = resolve(process.argv[2] || '.tools/billing-sandbox/generated');
const env = {
  AMAZON_ENVIRONMENT: 'sandbox',
  AMAZON_SHARED_SECRET: 'shiftrovia-sandbox-only', // Amazon accepts any non-empty sandbox string.
  AMAZON_PREMIUM_SKU: 'com.shiftrovia.premium.sandbox',
  ENTITLEMENT_SIGNING_KEY: readFileSync(join(directory, 'verifier-private.pem'), 'utf8'),
};
const outcomes = [];
let held = 0;
writeFileSync(join(directory, 'verification-outcomes.json'), '[]');
const server = createServer({ key: readFileSync(join(directory, 'tls-private.pem')),
  cert: readFileSync(join(directory, 'res/raw/sandbox_verifier_ca.pem')) }, async (request, response) => {
  response.setHeader('Content-Type', 'application/json'); response.setHeader('Cache-Control', 'no-store');
  if (request.method !== 'POST' || request.url !== '/verify') { response.writeHead(404); response.end('{}'); return; }
  try {
    let data = '';
    for await (const part of request) { data += part.toString('utf8'); if (Buffer.byteLength(data) > 4096) throw Error('size'); }
    let amazonStatus = null;
    let receiptChecks = null;
    const input = JSON.parse(data);
    const result = await verifyReceipt(input, env, async (url, options) => {
      const upstream = await fetch(url, options);
      amazonStatus = upstream.status;
      if (upstream.ok) {
        const receipt = await upstream.clone().json();
        receiptChecks = { receiptIdMatches: receipt.receiptId === input.receiptId,
          skuMatches: receipt.productId === env.AMAZON_PREMIUM_SKU, productType: receipt.productType,
          purchaseDateType: typeof receipt.purchaseDate, purchaseDateInteger: Number.isSafeInteger(receipt.purchaseDate),
          purchaseDatePositive: receipt.purchaseDate > 0, purchaseDateInFuture: receipt.purchaseDate > Date.now(),
          cancelDateType: typeof receipt.cancelDate, cancelDateNull: receipt.cancelDate === null,
          cancelDateInteger: Number.isSafeInteger(receipt.cancelDate) };
      }
      return upstream;
    });
    const gated = existsSync(join(directory, 'gate-enabled'));
    if (gated) {
      held++;
      writeFileSync(join(directory, 'gate-held.json'), JSON.stringify({ held, realAmazonResponseReady: amazonStatus === 200 }));
      const deadline = Date.now() + 90000;
      while (!existsSync(join(directory, 'gate-release')) && Date.now() < deadline)
        await new Promise(resolve => setTimeout(resolve, 100));
      if (!existsSync(join(directory, 'gate-release'))) throw Error('gate_timeout');
    }
    outcomes.push({ utc: new Date().toISOString(), gated, amazonEnvironment: 'sandbox', amazonStatus,
      status: result.status, receiptChecks, error: result.body.error || null, signed: Boolean(result.body.signature),
      active: result.body.payload ? JSON.parse(Buffer.from(result.body.payload, 'base64url').toString()).active : false });
    writeFileSync(join(directory, 'verification-outcomes.json'), JSON.stringify(outcomes, null, 2));
    response.writeHead(result.status); response.end(JSON.stringify(result.body));
  } catch { response.writeHead(400); response.end('{"error":"invalid_request"}'); }
});
server.listen(8443, '127.0.0.1', () => process.stdout.write('Local sandbox verifier listening on loopback TLS port 8443\n'));
