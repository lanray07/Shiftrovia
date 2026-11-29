import {test} from 'node:test';
import assert from 'node:assert/strict';
import {generateKeyPairSync,createHash,verify} from 'node:crypto';
import {createWorker} from './worker.mjs';
const pair=generateKeyPairSync('rsa',{modulusLength:2048});
const pem=pair.privateKey.export({type:'pkcs8',format:'pem'});
const pin=createHash('sha256').update(pair.publicKey.export({type:'spki',format:'der'})).digest('hex');
const env=()=>({AMAZON_ENVIRONMENT:'production',AMAZON_PREMIUM_SKU:'shiftrovia_premium_lifetime',AMAZON_SHARED_SECRET:'fixture-secret',ENTITLEMENT_SIGNING_KEY:pem,ENTITLEMENT_PUBLIC_KEY_SHA256:pin,RECEIPT_LIMITER:{limit:async()=>({success:true})}});
const request=(body,headers={})=>new Request('https://fixture.workers.dev/verify',{method:'POST',headers:{'Content-Type':'application/json',...headers},body:typeof body==='string'?body:JSON.stringify(body)});
test('Worker readiness requires production secrets, matching public key and limiter',async()=>{
 const worker=createWorker();const config=env();
 const ready=await worker.fetch(new Request('https://fixture.workers.dev/readyz'),config);
 assert.equal(ready.status,200);assert.equal(ready.headers.get('cache-control'),'no-store');assert.equal((await ready.json()).publicKeySha256,pin);
 for(const patch of [{AMAZON_ENVIRONMENT:'sandbox'},{ENTITLEMENT_PUBLIC_KEY_SHA256:'0'.repeat(64)},{RECEIPT_LIMITER:null},{AMAZON_SHARED_SECRET:''}])assert.equal((await worker.fetch(new Request('https://fixture.workers.dev/readyz'),{...config,...patch})).status,503);
});
test('Worker rejects malformed, oversized and non-JSON bodies without calling Amazon',async()=>{
 let calls=0;const worker=createWorker({fetcher:()=>{calls++;throw Error('never');}});
 for(const [req,status] of [[request('{'),400],[request(null),400],[request({}),400],[request('x'.repeat(4097)),413],[request('{}',{'Content-Type':'text/plain'}),415],[request('{}',{'Content-Length':'4097'}),413]])assert.equal((await worker.fetch(req,env())).status,status);
 assert.equal(calls,0);
});
test('Worker returns verifiable production assertion and only hashes identifiers in limiter',async()=>{
 const now=1795950000000;let limited;
 const config=env();config.RECEIPT_LIMITER.limit=async value=>{limited=value;return {success:true};};
 const worker=createWorker({now:()=>now,fetcher:async(url,options)=>{
  assert.match(url,/\/version\/1\.0\/verifyReceiptId\//);assert.ok(!url.includes('/sandbox/'));assert.equal(options.redirect,'manual');
  return Response.json({receiptId:'receipt',productId:config.AMAZON_PREMIUM_SKU,productType:'ENTITLED',purchaseDate:now-1000,cancelDate:null,testTransaction:false,betaProduct:false});
 }});
 const response=await worker.fetch(request({userId:'account',receiptId:'receipt'}),config);
 assert.equal(response.status,200);const token=await response.json();
 assert.ok(verify('RSA-SHA256',Buffer.from(token.payload),pair.publicKey,Buffer.from(token.signature,'base64url')));
 const data=JSON.parse(Buffer.from(token.payload,'base64url'));assert.equal(data.active,true);assert.equal(data.sandbox,false);assert.equal(data.expiresAt,now+7*86400000);
 assert.equal(limited.key,'shiftrovia:'+createHash('sha256').update('account').digest('hex'));
 assert.ok(!JSON.stringify(data).includes('account'));assert.ok(!JSON.stringify(data).includes('receipt"'));
});
test('Worker fails closed on limiter failure and returns retry timing on exhaustion',async()=>{
 let calls=0;const worker=createWorker({fetcher:()=>{calls++;}});
 const config=env();config.RECEIPT_LIMITER.limit=async()=>({success:false});
 const response=await worker.fetch(request({userId:'account',receiptId:'receipt'}),config);
 assert.equal(response.status,429);assert.equal(response.headers.get('retry-after'),'60');
 config.RECEIPT_LIMITER.limit=async()=>{throw Error('provider failure');};
 assert.equal((await worker.fetch(request({userId:'account',receiptId:'receipt'}),config)).status,503);assert.equal(calls,0);
});
