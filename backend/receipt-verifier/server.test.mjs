import test from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync,createHash,verify } from 'node:crypto';
import { once } from 'node:events';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { createVerifierServer } from './server.mjs';
const keys=generateKeyPairSync('rsa',{modulusLength:2048});
const env={AMAZON_ENVIRONMENT:'production',AMAZON_SHARED_SECRET:'fixture-not-a-production-secret',AMAZON_PREMIUM_SKU:'fixture.premium',ENTITLEMENT_SIGNING_KEY:keys.privateKey.export({type:'pkcs8',format:'pem'}),ENTITLEMENT_PUBLIC_KEY_SHA256:createHash('sha256').update(keys.publicKey.export({type:'spki',format:'der'})).digest('hex')};
async function start(t,config=env,options={}){
  const server=createVerifierServer(config,options);server.listen(0,'127.0.0.1');await once(server,'listening');
  t.after(()=>{server.closeAllConnections();return new Promise(resolve=>server.close(resolve));});
  return 'http://127.0.0.1:'+server.address().port;
}
const post=(url,body,headers={'Content-Type':'application/json'})=>fetch(url+'/verify',{method:'POST',headers,body});
test('HTTP readiness binds app, production mode, SKU and public key; no-store is enforced',async t=>{
  const base=await start(t);const response=await fetch(base+'/readyz');const body=await response.json();
  assert.equal(response.status,200);assert.equal(body.publicKeySha256,env.ENTITLEMENT_PUBLIC_KEY_SHA256);assert.equal(body.environment,'production');assert.equal(body.appId,'com.shiftrovia.app');
  assert.equal(response.headers.get('cache-control'),'no-store');assert.equal(response.headers.get('x-content-type-options'),'nosniff');
});
test('HTTP invalid configuration stays unready and never contacts Amazon',async t=>{
  const base=await start(t,{}, {fetcher:()=>{throw Error('must not fetch')}});
  assert.equal((await fetch(base+'/readyz')).status,503);assert.equal((await post(base,'{"userId":"fixture","receiptId":"fixture"}')).status,503);
});
test('HTTP signed assertion traverses parsing, Amazon boundary and signature verification',async t=>{
  let called=0;const base=await start(t,env,{now:()=>1000,fetcher:async()=>{called++;return new Response(JSON.stringify({receiptId:'receipt',productId:env.AMAZON_PREMIUM_SKU,productType:'ENTITLED',purchaseDate:100,cancelDate:null,testTransaction:false,betaProduct:false}),{status:200});}});
  const response=await post(base,JSON.stringify({userId:'user',receiptId:'receipt'}));const body=await response.json();
  assert.equal(response.status,200);assert.equal(called,1);assert(verify('RSA-SHA256',Buffer.from(body.payload),keys.publicKey,Buffer.from(body.signature,'base64url')));
});
test('HTTP rejects malformed JSON, oversized bodies, unsupported media and unexpected routes',async t=>{
  const base=await start(t);
  assert.equal((await post(base,'{')).status,400);
  assert.equal((await post(base,'x'.repeat(4097))).status,413);
  assert.equal((await post(base,'{}',{'Content-Type':'text/plain'})).status,415);
  assert.equal((await fetch(base+'/verify?userId=must-not-be-accepted')).status,404);
});
test('HTTP rate-limit window is bounded and expires; forwarded address cannot bypass it',async t=>{
  let clock=1000;const base=await start(t,{}, {now:()=>clock});
  for(let i=0;i<20;i++)assert.equal((await post(base,'{}',{'Content-Type':'application/json','X-Forwarded-For':'198.51.100.'+i})).status,503);
  const limited=await post(base,'{}');assert.equal(limited.status,429);assert.equal(limited.headers.get('retry-after'),'60');
  clock+=60000;assert.equal((await post(base,'{}')).status,503);
});
test('production listener refuses missing configuration and sandbox mode',()=>{
  for(const patch of [{AMAZON_ENVIRONMENT:''},{...env,AMAZON_ENVIRONMENT:'sandbox'}]){
    const result=spawnSync(process.execPath,[fileURLToPath(new URL('./server.mjs',import.meta.url))],{env:{...process.env,ENTITLEMENT_SIGNING_KEY:'',AMAZON_SHARED_SECRET:'',...patch},encoding:'utf8',timeout:10000});
    assert.equal(result.status,1);assert.match(result.stderr,/No listener started/);assert(!result.stderr.includes(env.AMAZON_SHARED_SECRET));
  }
});
