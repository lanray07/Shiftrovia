import {test} from 'node:test';
import assert from 'node:assert/strict';
import {Miniflare,convertV4MiniflareOptions} from 'miniflare';
import {generateKeyPairSync,createHash,verify} from 'node:crypto';
import {mkdtemp,writeFile,rm} from 'node:fs/promises';
import {fileURLToPath} from 'node:url';
import {join,dirname} from 'node:path';

test('workerd uses the actual outbound fetch and refuses upstream redirects',async()=>{
 const root=dirname(fileURLToPath(import.meta.url));const pair=generateKeyPairSync('rsa',{modulusLength:2048});
 const pin=createHash('sha256').update(pair.publicKey.export({format:'der',type:'spki'})).digest('hex');
 for(const upstream of [400,301]){
  let calls=0;
  const runtime=new Miniflare(convertV4MiniflareOptions({modules:['worker.mjs','configuration.mjs','verify.mjs'].map(name=>({type:'ESModule',path:join(root,name)})),modulesRoot:root,compatibilityDate:'2026-11-29',bindings:{AMAZON_ENVIRONMENT:'production',AMAZON_PREMIUM_SKU:'shiftrovia_premium_lifetime',AMAZON_SHARED_SECRET:'fixture-only',ENTITLEMENT_SIGNING_KEY:pair.privateKey.export({format:'pem',type:'pkcs8'}),ENTITLEMENT_PUBLIC_KEY_SHA256:pin},ratelimits:{RECEIPT_LIMITER:{namespace_id:'3847291001',simple:{limit:20,period:60}}},outboundService:async()=>{calls++;return new Response(null,{status:upstream,headers:upstream===301?{location:'https://unapproved.invalid/'}:{}});}}));
  try{
   const response=await runtime.dispatchFetch('https://fixture/verify',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({userId:'account',receiptId:'receipt'})});
   assert.equal(response.status,upstream===400?403:503);assert.deepEqual(await response.json(),{error:upstream===400?'receipt_not_verified':'upstream_redirect'});assert.equal(calls,1);
  }finally{await runtime.dispose();}
 }
});

test('workerd executes production RSA verification adapter with real rate-limit binding',async()=>{
 const root=dirname(fileURLToPath(import.meta.url));const folder=await mkdtemp(join(root,'.worker-test-'));
 const pair=generateKeyPairSync('rsa',{modulusLength:2048});const pin=createHash('sha256').update(pair.publicKey.export({format:'der',type:'spki'})).digest('hex');
 let runtime;
 try {
  const script=join(folder,'entry.mjs');
  await writeFile(script,`import {createWorker} from '../worker.mjs'; export default createWorker({fetcher:async()=>Response.json({receiptId:'receipt',productId:'shiftrovia_premium_lifetime',productType:'ENTITLED',purchaseDate:1,cancelDate:null,testTransaction:false,betaProduct:false})});`);
  runtime=new Miniflare(convertV4MiniflareOptions({modules:[script,...['worker.mjs','configuration.mjs','verify.mjs'].map(name=>join(root,name))].map(path=>({type:'ESModule',path})),modulesRoot:root,compatibilityDate:'2026-11-29',bindings:{AMAZON_ENVIRONMENT:'production',AMAZON_PREMIUM_SKU:'shiftrovia_premium_lifetime',AMAZON_SHARED_SECRET:'fixture-only',ENTITLEMENT_SIGNING_KEY:pair.privateKey.export({format:'pem',type:'pkcs8'}),ENTITLEMENT_PUBLIC_KEY_SHA256:pin},ratelimits:{RECEIPT_LIMITER:{namespace_id:'3847291001',simple:{limit:2,period:60}}}}));
  const ready=await runtime.dispatchFetch('https://fixture/readyz');assert.equal(ready.status,200);assert.equal((await ready.json()).publicKeySha256,pin);
  const send=()=>runtime.dispatchFetch('https://fixture/verify',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({userId:'fixture-account',receiptId:'receipt'})});
  const response=await send();assert.equal(response.status,200);const assertion=await response.json();
  assert.ok(verify('RSA-SHA256',Buffer.from(assertion.payload),pair.publicKey,Buffer.from(assertion.signature,'base64url')));
  assert.equal(JSON.parse(Buffer.from(assertion.payload,'base64url')).active,true);
  assert.equal((await send()).status,200);assert.equal((await send()).status,429);
 }finally{await runtime?.dispose();await rm(folder,{recursive:true,force:true});}
});
