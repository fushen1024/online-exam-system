import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import vm from 'node:vm';

const script = readFileSync(new URL('../src/main/webapp/static/js/exam-answer.js', import.meta.url), 'utf8');
const tick = () => new Promise(resolve => setImmediate(resolve));
const later = () => { let resolve; const promise = new Promise(r => { resolve = r; }); return {promise, resolve}; };
function fixture(onSave = () => Promise.resolve(0)) {
    const card = {id: 3, form: 'TEXT', value: '', disabled: false};
    const handlers = new Map(), timers = new Map(), requests = [], errors = [];
    let timer = 0;
    const node = () => ({removeClass(){ return this; }, addClass(){ return this; }, text(){ return this; }, prop(){ return this; }});
    const dom = {
        data: k => k === 'pq' ? card.id : card.form,
        find: s => s.includes('"text"') ? {val: () => card.value} : node(),
        closest: () => dom
    };
    const $ = v => {
        if (v === card) return dom;
        if (v === '#paperBody') return {on(event, _selector, fn) { handlers.set(event, fn); }};
        if (v.includes('.question-card')) return {each(fn){ if (!v.includes('data-form') || card.form === 'TEXT') fn.call(card); }};
        return node();
    };
    $.trim = str => str.trim();
    $.param = data => new URLSearchParams(data).toString();
    const window = {jQuery: $, location: {}, Exam: {
        url: x => x, csrfToken: () => '', parseTime: x => new Date(x), formatTime: x => x,
        error: s => errors.push(s), warn: () => {}
    }};
    const response = (code, data = null, message = '') => ({ok:true,json:async () => ({code,data,message})});
    const saved = {savedAt:'2026-01-01 13:12:11', answeredCount:1};
    vm.runInNewContext(script, {
        window, Exam:window.Exam, document:{querySelectorAll: () => []}, URLSearchParams,
        setInterval(fn, ms){ timers.set(++timer, {fn,ms}); return timer; },
        clearInterval(id){ timers.delete(id); },
        fetch: async (url, opt) => {
            if (url.includes('/paper?')) return response(0,{questions:[{}], deadlineAt:'2099-01-01T00:00:00Z'});
            if (url.includes('/save-answer?')) {
                const value = new URLSearchParams(opt.body).get('answerText');
                requests.push(['save',value]);
                const code = await onSave(value);
                return response(code, code === 0 ? saved : null, '保存失败');
            }
            if (url.includes('/submit?')) {
                requests.push(['submit']);
                return response(0,{submitType:'MANUAL'});
            }
            throw new Error('Unexpected request '+url);
        }
    });
    const api = window.ExamAnswer;
    return { api, requests, errors, timers, async init(){ await api.init({paperId:7}); api.bindQuestions(); },
        input(value){ card.value=value; handlers.get('input').call(card); }, blur(){ handlers.get('blur').call(card); } };
}

test('manual submit saves unblurred text before submitting', async () => {
    const app = fixture();
    await app.init(); app.input('last answer'); app.api.submit(false); await tick();
    assert.deepEqual(app.requests,[['save','last answer'],['submit']]);
});
test('manual submit waits for in-flight save and queues the latest edit', async () => {
    const gate = later(), app = fixture(value => value === 'draft' ? gate.promise : Promise.resolve(0));
    await app.init(); app.input('draft'); app.blur(); await tick();
    app.input('final'); app.api.submit(false); await tick();
    assert.deepEqual(app.requests,[['save','draft']]);
    gate.resolve(0); await tick(); await tick();
    assert.deepEqual(app.requests,[['save','draft'],['save','final'],['submit']]);
});
test('failed manual flush leaves draft pending and restarts autosave', async () => {
    let fail = true;
    const app = fixture(async () => fail ? 500 : 0);
    await app.init(); app.input('keep me'); app.api.submit(false); await tick();
    assert.deepEqual(app.requests,[['save','keep me']]);
    assert.ok(app.errors.length);
    assert.deepEqual([...app.timers.values()].map(t => t.ms).sort((a,b)=>a-b),[1000,5000,15000]);
    fail = false; app.api.submit(false); await tick();
    assert.deepEqual(app.requests,[['save','keep me'],['save','keep me'],['submit']]);
});

