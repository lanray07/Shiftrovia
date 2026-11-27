import { createServer } from 'node:http';
import { verifyReceipt } from './verify.mjs';

// No request URLs, bodies, IDs, receipts or secrets are logged.
const rates = new Map();
createServer(async (request, response) => {
  response.setHeader('Content-Type', 'application/json'); response.setHeader('Cache-Control', 'no-store');
  if (request.method !== 'POST' || request.url !== '/verify') { response.writeHead(404); response.end('{"error":"not_found"}'); return; }
  const address = request.socket.remoteAddress || ''; const current = Date.now();
  if (rates.size > 10000) for (const [key, value] of rates) if (current - value.at > 60000) rates.delete(key);
  if (rates.size > 10000 && !rates.has(address)) { response.writeHead(503); response.end('{"error":"busy"}'); return; }
  const bucket = rates.get(address); const count = bucket && current - bucket.at < 60000 ? bucket.count + 1 : 1;
  rates.set(address, { at: bucket && current - bucket.at < 60000 ? bucket.at : current, count });
  if (count > 20) { response.setHeader('Retry-After', '60'); response.writeHead(429); response.end('{"error":"rate_limited"}'); return; }
  try {
    let data = ''; for await (const chunk of request) { data += chunk.toString('utf8'); if (Buffer.byteLength(data) > 4096) throw new Error('size'); }
    const result = await verifyReceipt(JSON.parse(data), process.env); response.writeHead(result.status); response.end(JSON.stringify(result.body));
  } catch { response.writeHead(400); response.end('{"error":"invalid_request"}'); }
}).listen(Number(process.env.PORT || 8080), process.env.HOST || '127.0.0.1');
