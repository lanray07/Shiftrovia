import { createHash } from 'node:crypto';
import { publicConfiguration } from './configuration.mjs';
import { verifyReceipt } from './verify.mjs';

const reply=(status,body,headers={})=>Response.json(body,{status,headers:{
  'Cache-Control':'no-store','X-Content-Type-Options':'nosniff',...headers
}});

// This adapter stores no receipts. Cloudflare's limiter retains approximate,
// per-location counters using a hash of the Amazon account identifier.
export function createWorker({fetcher=fetch,now=Date.now}={}) {
  return {async fetch(request,env) {
    const path=new URL(request.url).pathname;
    if(request.method==='GET'&&path==='/healthz')return reply(200,{alive:true});
    if(request.method==='GET'&&path==='/readyz') {
      const config=publicConfiguration(env);
      return config&&env.AMAZON_ENVIRONMENT==='production'&&env.RECEIPT_LIMITER?.limit
        ?reply(200,config):reply(503,{ready:false});
    }
    if(request.method!=='POST'||path!=='/verify')return reply(404,{error:'not_found'});
    if(env.AMAZON_ENVIRONMENT!=='production'||!publicConfiguration(env)||!env.RECEIPT_LIMITER?.limit)return reply(503,{error:'not_configured'});
    if(!/^application\/json(?:\s*;|$)/i.test(request.headers.get('content-type')||''))return reply(415,{error:'json_required'});
    const length=request.headers.get('content-length');
    if(length!==null&&(!/^\d+$/.test(length)||Number(length)>4096))return reply(413,{error:'request_too_large'});
    let input;
    try {
      const reader=request.body?.getReader();
      if(!reader)return reply(400,{error:'invalid_request'});
      const chunks=[];let size=0;
      try {while(true){const {done,value}=await reader.read();if(done)break;size+=value.byteLength;if(size>4096){await reader.cancel();return reply(413,{error:'request_too_large'});}chunks.push(value);}}
      finally{reader.releaseLock();}
      const bytes=new Uint8Array(size);let offset=0;for(const chunk of chunks){bytes.set(chunk,offset);offset+=chunk.byteLength;}
      input=JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes));
    } catch{return reply(400,{error:'invalid_request'});}
    if(!input||typeof input.userId!=='string'||!input.userId.length||input.userId.length>512||typeof input.receiptId!=='string'||!input.receiptId.length||input.receiptId.length>512)return reply(400,{error:'invalid_request'});
    const key='shiftrovia:'+createHash('sha256').update(input.userId).digest('hex');
    let limited;
    try{limited=await env.RECEIPT_LIMITER.limit({key});}
    catch{return reply(503,{error:'rate_limit_unavailable'});}
    if(!limited.success)return reply(429,{error:'rate_limited'},{'Retry-After':'60'});
    try {
      const result=await verifyReceipt(input,env,fetcher,now());
      return reply(result.status,result.body);
    }catch{return reply(503,{error:'verification_unavailable'});}
  }};
}
export default createWorker();
