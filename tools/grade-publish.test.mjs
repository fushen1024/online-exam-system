import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import vm from 'node:vm';
const text=readFileSync(new URL('../src/main/webapp/WEB-INF/views/teacher/grade-list.jsp',import.meta.url),'utf8');
const handler=text.slice(text.indexOf('        // 发布成绩'),text.lastIndexOf('    });\n</script>'));
const tick=()=>new Promise(r=>setImmediate(r));
test('only one publication in flight; button can retry after rejection',async()=>{
    let click, resolve, reject, calls=0, scheduled=0, disabled=false;
    const node={ on(_event,fn){click=fn;}, prop(_key,value){ if(arguments.length===1)return disabled;disabled=value;return this;} };
    vm.runInNewContext(handler,{$:()=>node,Exam:{confirm:()=>true,post(){calls++;return new Promise((a,b)=>{resolve=a;reject=b;});},success:()=>{}},
        examId:1,setTimeout(){scheduled++;},window:{location:{reload(){}}}});
    click.call(node);
    assert.equal(disabled,true);
    click.call(node); assert.equal(calls,1);
    reject(new Error('ordinary network failure')); await tick();
    assert.equal(disabled,false);
    click.call(node); assert.equal(calls,2);
    resolve({message:'published'}); await tick();
    assert.equal(scheduled,1);
    assert.equal(disabled,true);
});

