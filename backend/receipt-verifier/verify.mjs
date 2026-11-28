import { createHash, createPrivateKey, sign } from 'node:crypto';

const digest = value => createHash('sha256').update(value).digest('hex');
// Trusted Amazon receipts and the verifier can differ slightly in wall clock, as can the client.
const MAX_CLOCK_SKEW_MS = 5 * 60 * 1000;
export async function verifyReceipt(input, env, fetcher = fetch, now = Date.now()) {
  if (!env.AMAZON_SHARED_SECRET || !env.AMAZON_PREMIUM_SKU || !env.ENTITLEMENT_SIGNING_KEY) return { status: 503, body: { error: 'not_configured' } };
  if (!input || typeof input.userId !== 'string' || typeof input.receiptId !== 'string' || !input.userId.length || !input.receiptId.length || input.userId.length > 512 || input.receiptId.length > 512) return { status: 400, body: { error: 'invalid_request' } };
  const sandbox = env.AMAZON_ENVIRONMENT === 'sandbox';
  const url = `https://appstore-sdk.amazon.com/${sandbox ? 'sandbox/' : ''}version/1.0/verifyReceiptId/developer/${encodeURIComponent(env.AMAZON_SHARED_SECRET)}/user/${encodeURIComponent(input.userId)}/receiptId/${encodeURIComponent(input.receiptId)}`;
  let response;
  try { response = await fetcher(url, { signal: AbortSignal.timeout(8000), redirect: 'error' }); } catch { return { status: 503, body: { error: 'verification_unavailable' } }; }
  let active = false;
  if (response.status === 200) {
    let receipt;
    try { receipt = await response.json(); } catch { return { status: 502, body: { error: 'invalid_upstream' } }; }
    if (receipt.receiptId !== input.receiptId || receipt.productId !== env.AMAZON_PREMIUM_SKU || receipt.productType !== 'ENTITLED' || !Number.isSafeInteger(receipt.purchaseDate) || receipt.purchaseDate <= 0 || receipt.purchaseDate > now + MAX_CLOCK_SKEW_MS || !(receipt.cancelDate === null || Number.isSafeInteger(receipt.cancelDate) && receipt.cancelDate >= 0)) return { status: 403, body: { error: 'receipt_scope' } };
    if (!sandbox && (receipt.testTransaction !== false || receipt.betaProduct !== false)) return { status: 403, body: { error: 'test_receipt_in_production' } };
    active = receipt.cancelDate === null;
  } else if (response.status !== 410) {
    return { status: response.status === 429 || response.status >= 500 ? 503 : 403, body: { error: 'receipt_not_verified' } };
  }
  const payload = Buffer.from(JSON.stringify({ version: 1, appId: 'com.shiftrovia.app', sku: env.AMAZON_PREMIUM_SKU, userHash: digest(input.userId), receiptHash: digest(input.receiptId), active, issuedAt: now, expiresAt: now + 7 * 86400000, sandbox })).toString('base64url');
  try { return { status: 200, body: { payload, signature: sign('RSA-SHA256', Buffer.from(payload), createPrivateKey(env.ENTITLEMENT_SIGNING_KEY)).toString('base64url') } }; }
  catch { return { status: 503, body: { error: 'signing_unavailable' } }; }
}
