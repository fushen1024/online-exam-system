const a=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm');
const dsp=fs.readFileSync('src/main/webapp/WEB-INF/views/teacher/grade-review.jsp','utf8');
const script=dsp.slice(dsp.indexOf("        var draftChecks = [];"),dsp.lastIndexOf("    });"));
const events={};let reloads=0,posts=[],warnings=[];
function el(initial=''){return{v:initial,events:{},disabled:false,on(name,fn){this.events[name]=fn;return this},val(v){if(arguments.length){this.v=v;return this}return this.v},text(v){return this.val(...arguments)},prop(key,v){if(arguments.length>1){this.disabled=v;return this}return this.disabled},data(){return this.v}}}
function mk(id){const nodes={'.got-score':el('4'),'.teacher-comment':el(''),'.status-text':el(),'.btn-act':el(),'.ai-box strong':el('3')};return{nodes,data:()=>id,find:s=>nodes[s]||el()}}
const A=mk(1),B=mk(2);const Exam={warn(m){warnings.push(m)},success(){},confirm(){return true},post(path,body){let ok=()=>{},done=()=>{};const req={path,body,then(fn){ok=fn;return req},always(fn){done=fn;return req},resolve(){ok({});done()},reject(){done()}};posts.push(req);return req}};
function $(x){if(x==='.question-card')return{each(fn){[A,B].forEach(c=>fn.call(c));}};if(typeof x==='string')return el();return x}
$.trim=x=>x.trim();
vm.runInNewContext(script,{$,Exam,window:{location:{reload(){reloads++}},addEventListener(k,fn){events[k]=fn}},setTimeout:fn=>fn()});
function set(c,sel,v){const node=c.nodes[sel];node.val(v);Object.values(node.events).forEach(fn=>fn.call(node));}
function click(c,act){c.nodes['.btn-act'].events.click.call(el(act));}
set(B,'.teacher-comment','unsaved draft');
let blocked=false;events.beforeunload({preventDefault(){blocked=true}});a.equal(blocked,true);
click(B,'cancel'); a.equal(posts.length,0); a.equal(warnings.length,1);
click(A,'save');click(A,'save');a.equal(posts.length,1);
posts[0].resolve();
a.equal(reloads,0,'save must not reload away another card draft');
a.equal(B.nodes['.teacher-comment'].val(),'unsaved draft');
click(B,'save');posts[1].reject();
a.equal(B.nodes['.teacher-comment'].val(),'unsaved draft');a.equal(reloads,0);
click(B,'save');posts[2].resolve();
a.equal(reloads,1,'reload only after all drafts saved');
blocked=false;events.beforeunload({preventDefault(){blocked=true}});a.equal(blocked,false);
console.log('grading drafts preserved through dirty navigation, competing actions, failure and success');
