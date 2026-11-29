import { createHash, createPrivateKey, createPublicKey } from 'node:crypto';

export function readConfiguration(env) {
  try {
    const environment=env.AMAZON_ENVIRONMENT;
    if (!['production','sandbox'].includes(environment)) return null;
    const sku=env.AMAZON_PREMIUM_SKU;
    if (typeof sku!=='string'||!/^[A-Za-z0-9_.-]{1,150}$/.test(sku)) return null;
    if (environment==='production'&&(/sandbox/i.test(sku)||sku.includes('pagination.probe'))) return null;
    if (typeof env.AMAZON_SHARED_SECRET!=='string'||!env.AMAZON_SHARED_SECRET.trim()||env.AMAZON_SHARED_SECRET.length>4096) return null;
    const privateKey=createPrivateKey({key:env.ENTITLEMENT_SIGNING_KEY,passphrase:env.ENTITLEMENT_KEY_PASSPHRASE||undefined});
    if (privateKey.asymmetricKeyType!=='rsa'||privateKey.asymmetricKeyDetails.modulusLength<2048) return null;
    const publicKeySha256=createHash('sha256').update(createPublicKey(privateKey).export({type:'spki',format:'der'})).digest('hex');
    if (environment==='production'&&env.ENTITLEMENT_PUBLIC_KEY_SHA256!==publicKeySha256) return null;
    return {environment,sku,privateKey,publicKeySha256};
  } catch { return null; }
}

export function publicConfiguration(env) {
  const config=readConfiguration(env);
  return config?{ready:true,appId:'com.shiftrovia.app',environment:config.environment,sku:config.sku,publicKeySha256:config.publicKeySha256}:null;
}
