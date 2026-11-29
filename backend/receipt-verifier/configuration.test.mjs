import test from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync,createHash } from 'node:crypto';
import { readConfiguration,publicConfiguration } from './configuration.mjs';
import { verifyReceipt } from './verify.mjs';

const keys=generateKeyPairSync('rsa',{modulusLength:2048});
const env={AMAZON_ENVIRONMENT:'production',AMAZON_SHARED_SECRET:'fixture-not-a-production-secret',AMAZON_PREMIUM_SKU:'fixture.premium',ENTITLEMENT_SIGNING_KEY:keys.privateKey.export({type:'pkcs8',format:'pem'}),ENTITLEMENT_PUBLIC_KEY_SHA256:createHash('sha256').update(keys.publicKey.export({type:'spki',format:'der'})).digest('hex')};
test('production requires explicit mode and the pinned signing-key identity',()=>{
  assert(readConfiguration(env));
  for(const patch of [{AMAZON_ENVIRONMENT:undefined},{AMAZON_ENVIRONMENT:'prod'},{ENTITLEMENT_PUBLIC_KEY_SHA256:'0'.repeat(64)},{AMAZON_SHARED_SECRET:''},{ENTITLEMENT_SIGNING_KEY:'invalid'}])assert.equal(readConfiguration({...env,...patch}),null);
});
test('known sandbox products cannot be enabled in production',()=>{
  assert.equal(readConfiguration({...env,AMAZON_PREMIUM_SKU:'com.shiftrovia.premium.sandbox'}),null);
  assert.equal(readConfiguration({...env,AMAZON_PREMIUM_SKU:'com.shiftrovia.pagination.probe.00'}),null);
  assert(readConfiguration({...env,AMAZON_ENVIRONMENT:'sandbox',AMAZON_PREMIUM_SKU:'com.shiftrovia.premium.sandbox',ENTITLEMENT_PUBLIC_KEY_SHA256:undefined}));
});
test('weak or non-RSA assertion keys fail closed before any Amazon request',async()=>{
  for(const key of [generateKeyPairSync('rsa',{modulusLength:1024}).privateKey,generateKeyPairSync('ec',{namedCurve:'prime256v1'}).privateKey]){
    const result=await verifyReceipt({userId:'fixture',receiptId:'fixture'},{...env,ENTITLEMENT_SIGNING_KEY:key.export({type:'pkcs8',format:'pem'})},()=>{throw Error('must not contact Amazon')});
    assert.equal(result.status,503);assert.equal(result.body.signature,undefined);
  }
});
test('encrypted server key can be supplied through a separate secret passphrase',()=>{
  const pem=keys.privateKey.export({type:'pkcs8',format:'pem',cipher:'aes-256-cbc',passphrase:'fixture-passphrase'});
  assert(readConfiguration({...env,ENTITLEMENT_SIGNING_KEY:pem,ENTITLEMENT_KEY_PASSPHRASE:'fixture-passphrase'}));
  assert.equal(readConfiguration({...env,ENTITLEMENT_SIGNING_KEY:pem,ENTITLEMENT_KEY_PASSPHRASE:'wrong'}),null);
});
test('readiness returns only public configuration, never credential values or key objects',()=>{
  const result=publicConfiguration(env);
  assert.deepEqual(Object.keys(result).sort(),['appId','environment','publicKeySha256','ready','sku']);
  assert(!JSON.stringify(result).includes(env.AMAZON_SHARED_SECRET));assert(!JSON.stringify(result).includes('PRIVATE KEY'));
});
test('malformed upstream JSON values cannot produce a signed assertion',async()=>{
  const result=await verifyReceipt({userId:'fixture',receiptId:'fixture'},env,async()=>new Response('null',{status:200}));
  assert.equal(result.status,502);assert.equal(result.body.signature,undefined);
});
