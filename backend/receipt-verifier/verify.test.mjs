import test from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync, verify, createHash } from 'node:crypto';
import { verifyReceipt } from './verify.mjs';
const keys=generateKeyPairSync('rsa',{modulusLength:2048});
const env={AMAZON_ENVIRONMENT:'production',AMAZON_SHARED_SECRET:'fixture-only-not-a-secret',AMAZON_PREMIUM_SKU:'fixture.premium',ENTITLEMENT_SIGNING_KEY:keys.privateKey.export({type:'pkcs8',format:'pem'}),ENTITLEMENT_PUBLIC_KEY_SHA256:createHash('sha256').update(keys.publicKey.export({type:'spki',format:'der'})).digest('hex')};
const input={userId:'fictional-user',receiptId:'fictional-receipt'};
const receipt={receiptId:input.receiptId,productId:env.AMAZON_PREMIUM_SKU,productType:'ENTITLED',purchaseDate:100,cancelDate:null,testTransaction:false,betaProduct:false};
const reply=(data=receipt,status=200)=>async()=>new Response(status===200?JSON.stringify(data):'',{status});
test('only Amazon-verified entitlement produces a valid signed active token',async()=>{const result=await verifyReceipt(input,env,reply(),1000);assert.equal(result.status,200);assert(verify('RSA-SHA256',Buffer.from(result.body.payload),keys.publicKey,Buffer.from(result.body.signature,'base64url')));const claims=JSON.parse(Buffer.from(result.body.payload,'base64url'));assert.equal(claims.active,true);assert.equal(claims.issuedAt,1000);assert.equal(claims.expiresAt,604801000);assert(!result.body.payload.includes(input.userId));});
test('wrong SKU cannot grant premium',async()=>assert.equal((await verifyReceipt(input,env,reply({...receipt,productId:'another.sku'}),1000)).status,403));
test('consumable cannot grant lifetime entitlement',async()=>assert.equal((await verifyReceipt(input,env,reply({...receipt,productType:'CONSUMABLE'}),1000)).status,403));
test('sandbox receipt rejected in production',async()=>assert.equal((await verifyReceipt(input,env,reply({...receipt,testTransaction:true}),1000)).status,403));
test('cancelled receipt produces signed inactive state',async()=>{const result=await verifyReceipt(input,env,reply({...receipt,cancelDate:500}),1000);assert.equal(JSON.parse(Buffer.from(result.body.payload,'base64url')).active,false)});
test('HTTP 410 revokes receipt',async()=>{const result=await verifyReceipt(input,env,reply(null,410),1000);assert.equal(JSON.parse(Buffer.from(result.body.payload,'base64url')).active,false)});
test('throttling is retryable and never a grant',async()=>{const result=await verifyReceipt(input,env,reply(null,429),1000);assert.equal(result.status,503);assert.equal(result.body.payload,undefined)});
test('unconfigured service fails closed',async()=>assert.equal((await verifyReceipt(input,{},reply(),1000)).status,503));
test('malformed request is rejected before contacting Amazon',async()=>assert.equal((await verifyReceipt({},env,()=>{throw Error('must not call')},1000)).status,400));
test('trusted Amazon purchase date allows at most five minutes of clock skew',async()=>{
  const result=await verifyReceipt(input,env,reply({...receipt,purchaseDate:301000}),1000);
  assert.equal(result.status,200);
  assert.equal(JSON.parse(Buffer.from(result.body.payload,'base64url')).issuedAt,1000);
});
test('purchase dates beyond clock tolerance and invalid timestamps stay rejected',async()=>{
  for(const purchaseDate of [301001,0,-1,1.5,'100']) {
    const result=await verifyReceipt(input,env,reply({...receipt,purchaseDate}),1000);
    assert.equal(result.status,403);
    assert.equal(result.body.signature,undefined);
  }
});
