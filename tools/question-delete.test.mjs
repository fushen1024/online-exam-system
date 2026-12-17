import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';
import assert from 'node:assert/strict';
import { test } from 'node:test';
const page = readFileSync(new URL('../src/main/webapp/WEB-INF/views/teacher/question-list.jsp', import.meta.url), 'utf8');
const start = page.indexOf("$('#tbody').on('click', 'button[data-act=\"delete\"]'");
const end = page.indexOf("$('#btnExport').on('click'", start);
assert(start >= 0 && end > start, 'Question delete UI handlers not found');
const handlers = {};
const notices = [];
let deleted;
let refreshes = 0;
runInNewContext(page.slice(start, end), {
  $(selector) {
    if (selector === '#tbody' || selector === '#btnBatchDelete') {
      return { on(_event, ...args) { handlers[selector] = args.at(-1); } };
    }
    if (selector === '.row-check:checked') return { map: () => ({ get: () => [1, 2] }) };
    return { data: () => 1 };
  },
  Exam: {
    confirm: () => true,
    post: () => ({ then(fn) { fn({ deleted }); } }),
    warn: (message) => notices.push(['warn', message]),
    success: (message) => notices.push(['success', message])
  },
  load: () => refreshes++
});
for (const [handler, count, level, text] of [
  ['#btnBatchDelete', 0, 'warn', '没有删除任何题目'],
  ['#tbody', 0, 'warn', '没有删除任何题目'],
  ['#btnBatchDelete', 1, 'success', '已删除 1 道题目'],
  ['#btnBatchDelete', 2, 'success', '已删除 2 道题目'],
  ['#tbody', 1, 'success', '已删除 1 道题目'],
]) {
  deleted = count;
  handlers[handler]();
  assert.deepEqual(notices.at(-1), [level, text], handler + ': ' + count);
}
assert.equal(refreshes, 5);
console.log('Question delete reporting passed (5 cases)');

function listHarness(initialPage) {
  const loadStart = page.indexOf('        var state =');
  const loadEnd = page.indexOf('        function render(list)', loadStart);
  assert(loadStart >= 0 && loadEnd > loadStart, 'Question list loader not found');
  const requests = [];
  const rendered = [];
  const pagination = [];
  const warnings = [];
  const dollar = Object.assign(() => ({ val: () => '' }), {
    extend: Object.assign,
    trim: (value) => value.trim()
  });
  const harness = {
    $: dollar,
    Exam: {
      warn(message) { warnings.push(message); },
      get(path, params) {
        assert.equal(path, '/teacher/question/page');
        return { then(resolve) { requests.push({ page: params.page, resolve }); } };
      },
      renderPagination(_element, page, size, total) {
        pagination.push({ page, size, total });
      }
    },
    render(list) { rendered.push(Array.from(list, (question) => question.id)); }
  };
  runInNewContext(page.slice(loadStart, loadEnd), harness);
  harness.state.page = initialPage;
  return { ...harness, requests, rendered, pagination, warnings };
}

test('deleting the last item on the last page loads the previous page', () => {
  const h = listHarness(2);
  h.load();
  h.requests[0].resolve({ page: 2, size: 10, total: 10, list: [] });
  assert.deepEqual(h.requests.map((r) => r.page), [2, 1]);
  assert.deepEqual(h.rendered, [], 'Do not paint the transient empty list');
  h.requests[1].resolve({ page: 1, size: 10, total: 10, list: [{ id: 19 }] });
  assert.deepEqual(h.rendered, [[19]]);
  assert.deepEqual(h.pagination, [{ page: 1, size: 10, total: 10 }]);
  assert.equal(h.state.page, 1);
});

test('a completely empty list shows page one without another fetch', () => {
  const h = listHarness(2);
  h.load();
  h.requests[0].resolve({ page: 2, size: 10, total: 0, list: [] });
  assert.deepEqual(h.requests.map((r) => r.page), [2]);
  assert.deepEqual(h.rendered, [[]]);
  assert.deepEqual(h.pagination, [{ page: 1, size: 10, total: 0 }]);
  assert.equal(h.state.page, 1);
});

test('a normal reload keeps the current page', () => {
  const h = listHarness(2);
  h.load();
  h.requests[0].resolve({ page: 2, size: 10, total: 11, list: [{ id: 19 }] });
  assert.deepEqual(h.requests.map((r) => r.page), [2]);
  assert.deepEqual(h.rendered, [[19]]);
  assert.deepEqual(h.pagination, [{ page: 2, size: 10, total: 11 }]);
  assert.equal(h.state.page, 2);
});

test('an older response cannot repaint a newer page', () => {
  const h = listHarness(2);
  h.load();
  h.state.page = 1;
  h.load();
  h.requests[1].resolve({ page: 1, size: 10, total: 10, list: [{ id: 19 }] });
  h.requests[0].resolve({ page: 2, size: 10, total: 11, list: [{ id: 20 }] });
  assert.deepEqual(h.requests.map((r) => r.page), [2, 1]);
  assert.deepEqual(h.rendered, [[19]]);
  assert.deepEqual(h.pagination, [{ page: 1, size: 10, total: 10 }]);
});

test('a second shrink does not start an unbounded retry sequence', () => {
  const h = listHarness(4);
  h.load();
  h.requests[0].resolve({ page: 4, size: 10, total: 30, list: [] });
  assert.deepEqual(h.requests.map((r) => r.page), [4, 3]);
  h.requests[1].resolve({ page: 3, size: 10, total: 20, list: [] });
  assert.deepEqual(h.requests.map((r) => r.page), [4, 3]);
  assert.equal(h.warnings.length, 1);
  assert.deepEqual(h.rendered, []);
});
