// Run from any directory: node --test tools/student-gates.test.mjs
import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
const source = n => fs.readFileSync(new URL('../src/main/webapp/WEB-INF/views/student/'+n+'.jsp',import.meta.url),'utf8');
const paper = source('exam-paper'), check = source('exam-check');
const script = (jsp, values={}) => jsp.match(/<script>([\s\S]*?)<\/script>/)[1]
  .replace(/<c:out\b[^>]*\/>/g,'1')
  .replace(/\x24\{([^}]+)\}/g,(_,exp)=>String(values[exp.split(/[ ?]/)[0]]??false));

test('paper is inert from first paint; named startup dialog owns focus and restores it on completion',()=>{
  assert.match(paper,/<main\b[^>]*\binert\b/);
  assert.match(paper,/<div\b(?=[^>]*id="startGate")(?=[^>]*role="dialog")(?=[^>]*aria-modal="true")(?=[^>]*aria-labelledby=)[^>]*>/);
  const unlock = script(paper).split('startupDone = true;')[1].split('return;')[0];
  assert.match(unlock,/\.removeAttr\('inert'\)/);
  assert.match(unlock,/\.focus\(\)/);
  const onReady = script(paper).split('onReady: function (paper)')[1].split('}).catch')[0];
  assert.match(onReady,/focus\(\)/);
});

test('paper load error is announced in the visible dialog and offers a reload',()=>{
  const recovery=script(paper).split('}).catch(function (err) {').at(-1);
  assert.match(recovery,/#startGateHint/);
  assert.match(recovery,/#btnRetryPaper/);
  assert.match(script(paper),/location\.reload\(\)/);
  assert.match(paper,/<button\b[^>]*id="btnRetryPaper"[^>]*>/);
});

test('relocation invalidates the previous pass, serializes the two buttons and restores both after failure',async()=>{
  const elems=new Map(), callbacks=[];
  const element = k=>{ if(!elems.has(k)) elems.set(k,{checked:false,disabled:false,handlers:{}}); return elems.get(k); };
  function $(arg){
    if(typeof arg==='function'){arg();return}
    const all=arg.split(/,\s*/).map(element), one=all[0];
    const api={ on(event,fn){for(const e of all)e.handlers[event]=fn;return api},
      prop(k,v){if(arguments.length===1)return one[k];for(const e of all)e[k]=v;return api},
      is(k){return k===':checked' && one.checked}, html(){return api},text(){return api},
      empty(){return api}, addClass(){return api},removeClass(){return api},attr(){return api} };
    return api;
  }
  $.each=(items,cb)=>items.forEach((x,i)=>cb(i,x));
  vm.runInNewContext(script(check,{'info.locationConfigured':true,'info.locationReady':true}),{
    $,ExamGuard:{runSelfCheck:()=>Promise.resolve({items:[],passed:true})},
    LocationCheck:{sample:fn=>callbacks.push(fn)}, Exam:{postJson(){}}
  });
  await new Promise(resolve=>setImmediate(resolve));
  const agree=element('#chkAgree'), start=element('#btnStart');
  agree.checked=true;agree.handlers.change();assert.equal(start.disabled,false,'initial location pass');
  element('#btnRelocate').handlers.click();
  assert.equal(start.disabled,true,'superseded location must not authorize Start');
  for(const k of ['#btnRelocate','#btnLocate'])assert.equal(element(k).disabled,true);
  element('#btnLocate').handlers.click();assert.equal(callbacks.length,1);
  callbacks[0](new Error('unavailable'),null);
  for(const k of ['#btnRelocate','#btnLocate'])assert.equal(element(k).disabled,false);
  assert.equal(start.disabled,true);
});
test('a server-approved location waiver shows its own message and no repeat-location controls',()=>{
  assert.match(check,/<c:set var="locationWaived" value="\x24\{info\.locationReady and info\.locationBypass eq 1\}"\/>/);
  assert.match(check,/<c:if test="\x24\{info\.locationConfigured and not locationWaived\}"><button[^>]+id="btnRelocate"/);
  assert.match(check,/<c:when test="\x24\{locationWaived\}">[\s\S]*?教师已放行，无需定位[\s\S]*?<\/c:when>\s*<c:otherwise>[\s\S]*?id="btnLocate"/);
  assert.match(script(check),/if \(!locationConfigured \|\| locationWaived \|\| locating \|\| starting\) return;/);
});
test('retrying a failed load does not warn about leaving an exam that never opened',()=>{
  assert.match(script(paper),/ExamGuard\.disableBeforeUnload\(\);\s*window\.location\.reload\(\)/);
});