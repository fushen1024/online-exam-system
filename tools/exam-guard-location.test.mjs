import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import vm from 'node:vm';

const script = readFileSync(new URL('../src/main/webapp/static/js/exam-guard.js', import.meta.url), 'utf8');

async function run(permission, locationConfigured, width = 1920) {
    let queries = 0;
    const navigator = {
        userAgent: 'Chrome/130.0',
        mediaDevices: {getDisplayMedia() {}},
        permissions: {async query() { queries++; return {state: permission}; }}
    };
    const window = {
        isSecureContext: true, screen: {width, height: 1080},
        addEventListener() {}, localStorage: {setItem() {}, removeItem() {}}
    };
    vm.runInNewContext(script, {window, navigator});
    const result = await window.ExamGuard.runSelfCheck({needRecord: false, needCamera: false, locationConfigured});
    return {result, queries};
}

for (const configured of [false, true]) {
    for (const permission of ['prompt', 'denied']) {
        test('device checks do not gate on location (' + (configured ? 'configured site' : 'no site') + ', ' + permission + ')', async () => {
            const {result, queries} = await run(permission, configured);
            assert.equal(result.passed, true);
            assert.equal(queries, 0);
        });
    }
}

test('a required device check can still block entry', async () => {
    const {result} = await run('granted', false, 640);
    assert.equal(result.passed, false);
});
