import { createServer } from 'node:http';
import { pathToFileURL } from 'node:url';
import { verifyReceipt } from './verify.mjs';
import { publicConfiguration } from './configuration.mjs';

// No request URLs, bodies, IDs, receipts, upstream URLs or secrets are logged.
// Production ingress must also enforce limits; this bounded limiter is per process.
export function createVerifierServer(env,{fetcher=fetch,now=Date.now}={}) {
  const rates=new Map();
  const server=createServer(async(request,response)=>{
    response.setHeader('Content-Type','application/json');response.setHeader('Cache-Control','no-store');
    response.setHeader('X-Content-Type-Options','nosniff');
    const send=(status,body)=>{response.writeHead(status);response.end(JSON.stringify(body));};
    if(request.method==='GET'&&request.url==='/healthz'){send(200,{alive:true});return;}
    if(request.method==='GET'&&request.url==='/readyz'){
      const config=publicConfiguration(env);send(config?200:503,config||{error:'not_configured'});return;
    }
    if(request.method!=='POST'||request.url!=='/verify'){send(404,{error:'not_found'});return;}
    if((request.headers['content-type']||'').split(';')[0].trim().toLowerCase()!=='application/json'){send(415,{error:'json_required'});return;}
    const address=request.socket.remoteAddress||'';const current=now();
    if(rates.size>=10000)for(const [key,value]of rates)if(current-value.at>=60000)rates.delete(key);
    if(rates.size>=10000&&!rates.has(address)){send(503,{error:'busy'});return;}
    const previous=rates.get(address);const bucket=previous&&current-previous.at<60000?previous:{at:current,count:0};
    bucket.count++;rates.set(address,bucket);
    if(bucket.count>20){response.setHeader('Retry-After',String(Math.max(1,Math.ceil((60000-(current-bucket.at))/1000))));send(429,{error:'rate_limited'});return;}
    try {
      const chunks=[];let size=0;
      for await(const chunk of request){
        size+=chunk.length;
        if(size>4096){send(413,{error:'request_too_large'});request.resume();return;}
        chunks.push(chunk);
      }
      const input=JSON.parse(Buffer.concat(chunks).toString('utf8'));
      const result=await verifyReceipt(input,env,fetcher,current);send(result.status,result.body);
    }catch{if(!response.headersSent)send(400,{error:'invalid_request'});}
  });
  server.requestTimeout=10000;server.headersTimeout=5000;server.keepAliveTimeout=5000;
  return server;
}

if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
  const config=publicConfiguration(process.env);
  if(!config||config.environment!=='production'){
    console.error('Production verifier configuration is incomplete or invalid. No listener started.');process.exitCode=1;
  }else createVerifierServer(process.env).listen(Number(process.env.PORT||8080),process.env.HOST||'127.0.0.1');
}
