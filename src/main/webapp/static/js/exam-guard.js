/* ==========================================================================
   exam-guard.js · 考试守卫（docs/05 第 2、4、5、8、9、10、15 章）
   职责：设备自检、强制全屏、切屏检测与去重、多标签页、操作拦截、水印
   原则：前端只负责采集与上报，判定权在服务端
   ========================================================================== */
(function (window, $) {
    'use strict';

    var DEDUP_MS = 1000;          // 切屏去重窗口（docs/05 5.2）
    var HEARTBEAT_MS = 3000;      // 多标签页心跳
    var REENTER_DELAY_MS = 3000;  // 退出全屏后自动重入延时
    var WATERMARK_REFRESH_MS = 30000;
    var MAX_PENDING = 100;        // 上报失败补偿队列上限
    var WM_ID = '__wm__';

    var state = {
        paperId: null,
        studentNo: '',
        realName: '',
        lastSwitchAt: 0,
        channel: null,
        tabId: Math.random().toString(36).slice(2),
        watermarkTimer: null,
        observer: null,
        pending: [],
        flushing: false,
        copyLogged: false,
        inited: false,
        beforeLeave: null,
        leaving: false,
        finished: false,
        onForceSubmit: null
    };

    function ctx() {
        return (window.Exam && Exam.ctx) || '';
    }

    function url(path) {
        return (window.Exam && Exam.url) ? Exam.url(path) : ctx() + path;
    }

    function csrfToken() {
        if (window.Exam && Exam.csrfToken) return Exam.csrfToken();
        var meta = document.querySelector('meta[name="csrf-token"]');
        return meta ? meta.getAttribute('content') : '';
    }

    // ===================== 统一事件上报 =====================

    /** 上报失败进入待上报队列，网络恢复后补报（最多保留 100 条） */
    function reportEvent(eventType, detail) {
        var payload = {
            paperId: state.paperId,
            eventType: eventType,
            detail: JSON.stringify(detail || {}),
            clientTime: Date.now()
        };
        return sendEvent(payload).catch(function () {
            enqueuePending(payload);
            return null;
        });
    }

    function sendEvent(payload) {
        return fetch(url('/student/proctor/event'), {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'X-CSRF-Token': csrfToken(),
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: JSON.stringify(payload),
            credentials: 'same-origin'
        }).then(function (res) {
            if (!res.ok) throw new Error('HTTP ' + res.status);
            return res.json();
        }).then(function (json) {
            if (json && json.code !== 0) {
                throw new Error(json.message || '上报失败');
            }
            var data = json && json.data;
            if (data && data.forceSubmitted) {
                handleForceSubmit(data);
            }
            return data;
        });
    }

    function enqueuePending(payload) {
        state.pending.push(payload);
        if (state.pending.length > MAX_PENDING) {
            state.pending.shift();
        }
    }

    function flushPending() {
        if (state.flushing || !state.pending.length || !state.paperId) {
            return Promise.resolve();
        }
        state.flushing = true;
        var queue = state.pending.slice();
        state.pending = [];
        var chain = Promise.resolve();
        queue.forEach(function (payload) {
            chain = chain.then(function () {
                return sendEvent(payload).catch(function () {
                    // 再次失败重新入队，避免丢事件
                    enqueuePending(payload);
                });
            });
        });
        return chain.then(function () {
            state.flushing = false;
        }).catch(function () {
            state.flushing = false;
        });
    }

    window.addEventListener('online', flushPending);

    function handleForceSubmit(data) {
        if (state.finished) return;
        state.finished = true;
        stopWatermark();
        disableBeforeUnload();
        if (typeof state.onForceSubmit === 'function') {
            state.onForceSubmit(data);
        }
    }

    // ===================== 设备能力自检（docs/05 第 2 章） =====================

    function checkSecureContext() {
        var passed = !!window.isSecureContext;
        return {
            name: '安全上下文（HTTPS）',
            passed: passed,
            detail: passed ? '当前为安全上下文' : '当前连接不安全',
            fix: '当前连接不安全，请使用 https:// 访问（浏览器在非安全上下文禁用录屏、摄像头与定位）'
        };
    }

    function checkBrowser() {
        var ua = navigator.userAgent || '';
        var isChrome = /Chrome\/(\d+)/.test(ua) && !/Edge\/(1[0-9]|[0-9])\./.test(ua);
        var isEdge = /Edg\/(\d+)/.test(ua);
        var core = 0;
        var m = ua.match(/Chrome\/(\d+)/) || ua.match(/Edg\/(\d+)/);
        if (m) core = parseInt(m[1], 10);
        var hasDisplayMedia = !!(navigator.mediaDevices && 'getDisplayMedia' in navigator.mediaDevices);
        var passed = (isChrome || isEdge) && core >= 100 && hasDisplayMedia;
        return {
            name: '浏览器内核',
            passed: passed,
            detail: passed ? '内核版本 ' + core : '当前内核 ' + (core || '未知'),
            fix: '请使用 Chrome 或 Edge 浏览器（内核 ≥ 100），不支持 Safari / Firefox / 移动端'
        };
    }

    function checkScreen() {
        var w = window.screen.width;
        var h = window.screen.height;
        var passed = w >= 1366 && h >= 768;
        return {
            name: '屏幕分辨率',
            passed: passed,
            detail: w + ' × ' + h,
            fix: '屏幕分辨率过低，请使用分辨率 ≥ 1366×768 的显示器'
        };
    }

    function checkLocalStorage() {
        var passed = false;
        try {
            var key = '__exam_storage_test__';
            window.localStorage.setItem(key, '1');
            window.localStorage.removeItem(key);
            passed = true;
        } catch (e) {
            passed = false;
        }
        return {
            name: '本地存储',
            passed: passed,
            detail: passed ? '可读写' : '不可写',
            fix: '浏览器禁用了本地存储，请在浏览器设置中允许本站点存储'
        };
    }

    /** 录屏授权试调用：成功后立即 track.stop()，避免占用设备 */
    function checkDisplayMedia() {
        if (!navigator.mediaDevices || !navigator.mediaDevices.getDisplayMedia) {
            return Promise.resolve({
                name: '录屏授权',
                passed: false,
                detail: '浏览器不支持录屏',
                fix: '请使用 Chrome 或 Edge 浏览器'
            });
        }
        return navigator.mediaDevices.getDisplayMedia({
            video: { width: 1280, height: 720, frameRate: 15 },
            audio: false
        }).then(function (stream) {
            stream.getTracks().forEach(function (t) { t.stop(); });
            return {
                name: '录屏授权',
                passed: true,
                detail: '授权通过（试调用已立即停止）',
                fix: ''
            };
        }).catch(function (err) {
            return {
                name: '录屏授权',
                passed: false,
                detail: '未授权（' + (err && err.name ? err.name : '未知错误') + '）',
                fix: '请允许屏幕共享，并选择「整个屏幕」而非单个窗口'
            };
        });
    }

    /** 摄像头授权试调用：成功后立即 track.stop() */
    function checkCamera() {
        if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
            return Promise.resolve({
                name: '摄像头授权',
                passed: false,
                detail: '浏览器不支持摄像头',
                fix: '请使用 Chrome 或 Edge 浏览器'
            });
        }
        return navigator.mediaDevices.getUserMedia({
            video: { width: 640, height: 480, facingMode: 'user' },
            audio: false
        }).then(function (stream) {
            stream.getTracks().forEach(function (t) { t.stop(); });
            return {
                name: '摄像头授权',
                passed: true,
                detail: '授权通过（试调用已立即停止）',
                fix: ''
            };
        }).catch(function (err) {
            return {
                name: '摄像头授权',
                passed: false,
                detail: '未授权（' + (err && err.name ? err.name : '未知错误') + '）',
                fix: '请允许摄像头权限'
            };
        });
    }

    /** 多标签页检测：进入前先发一次心跳，若收到其他标签页响应则阻断 */
    function checkMultiTab() {
        return new Promise(function (resolve) {
            if (typeof BroadcastChannel === 'undefined') {
                resolve({
                    name: '多标签页',
                    passed: true,
                    detail: '当前浏览器不支持 BroadcastChannel，跳过检测',
                    fix: ''
                });
                return;
            }
            var channel = new BroadcastChannel('exam_guard_' + (state.paperId || 'check'));
            var answered = false;
            var timer = setTimeout(function () {
                if (answered) return;
                answered = true;
                channel.close();
                resolve({
                    name: '多标签页',
                    passed: true,
                    detail: '未检测到其他考试页面',
                    fix: ''
                });
            }, 800);

            channel.onmessage = function (e) {
                if (!e.data || e.data.tabId === state.tabId) return;
                if (e.data.type === 'probe') {
                    // 其他标签页在探测，回应它
                    channel.postMessage({ type: 'ack', tabId: state.tabId, t: Date.now() });
                }
                if (!answered) {
                    answered = true;
                    clearTimeout(timer);
                    channel.close();
                    resolve({
                        name: '多标签页',
                        passed: false,
                        detail: '检测到已打开的考试页面',
                        fix: '检测到已打开的考试页面，请关闭其他标签页后重新检测'
                    });
                }
            };
            channel.postMessage({ type: 'probe', tabId: state.tabId, t: Date.now() });
        });
    }

    /**
     * 执行全部自检项。
     * @param options {needRecord, needCamera}
     * @returns Promise<{passed:boolean, items:Array}>
     */
    function runSelfCheck(options) {
        options = options || {};
        var items = [];
        var tasks = [];

        var base = [checkSecureContext(), checkBrowser(), checkScreen(), checkLocalStorage()];
        base.forEach(function (item) { items.push(item); });

        // Location is checked by the dedicated site-check control, not by device self-check.

        // 录屏 / 摄像头试调用需用户手势，否则浏览器拒绝；仍执行以给出明确指引
        if (options.needRecord !== false) {
            tasks.push(checkDisplayMedia().then(function (i) { items.push(i); }));
        }
        if (options.needCamera !== false) {
            tasks.push(checkCamera().then(function (i) { items.push(i); }));
        }
        tasks.push(checkMultiTab().then(function (i) { items.push(i); }));

        return Promise.all(tasks).then(function () {
            var passed = items.every(function (i) { return i.passed; });
            return { passed: passed, items: items };
        });
    }

    // ===================== 强制全屏（docs/05 第 4 章） =====================

    /** 必须在用户手势回调中调用，否则浏览器会拒绝 */
    function enterFullscreen() {
        var el = document.documentElement;
        if (document.fullscreenElement) return Promise.resolve();
        if (!el.requestFullscreen) return Promise.reject(new Error('浏览器不支持全屏'));
        try {
            var p = el.requestFullscreen();
            return p && p.then ? p : Promise.resolve();
        } catch (e) {
            return Promise.reject(e);
        }
    }

    function bindFullscreen() {
        document.addEventListener('fullscreenchange', function () {
            if (!document.fullscreenElement) {
                reportEvent('EXIT_FULLSCREEN', { at: Date.now() });
                showOverlay('请返回全屏继续作答', '3 秒后将尝试重新进入全屏');
                setTimeout(function () {
                    enterFullscreen().then(hideOverlay).catch(function () {
                        // 浏览器要求用户手势，提示手动点击
                        showOverlay('请点击页面任意位置以重新进入全屏', '');
                    });
                }, REENTER_DELAY_MS);
            } else {
                hideOverlay();
            }
        });

        // 点击遮罩也算用户手势，可重新进入全屏
        var overlay = document.getElementById('guardOverlay');
        if (overlay) {
            overlay.addEventListener('click', function () {
                enterFullscreen().then(hideOverlay).catch(function () {});
            });
        }
    }

    // ===================== 切屏检测（docs/05 第 5 章） =====================

    /** 1 秒内重复触发只计 1 次 */
    function reportSwitch(reason) {
        var now = Date.now();
        if (now - state.lastSwitchAt < DEDUP_MS) return;
        state.lastSwitchAt = now;
        var progress = typeof window.__examProgress === 'function' ? window.__examProgress() : {};
        reportEvent('SWITCH_TAB', $.extend({ reason: reason, at: now }, progress));
    }

    function bindSwitchDetection() {
        document.addEventListener('visibilitychange', function () {
            if (document.hidden) reportSwitch('visibilitychange');
        });
        window.addEventListener('blur', function () {
            reportSwitch('blur');
        });
    }

    // ===================== 多标签页（docs/05 第 10 章） =====================

    function bindMultiTab() {
        if (typeof BroadcastChannel === 'undefined' || !state.paperId) return;
        state.channel = new BroadcastChannel('exam_guard_' + state.paperId);
        state.channel.onmessage = function (e) {
            if (!e.data || e.data.tabId === state.tabId) return;
            reportEvent('MULTI_TAB', { otherTab: e.data.tabId, at: Date.now() });
            showOverlay('检测到同一考试在多个标签页打开，请关闭其他页面', '');
        };
        state.channel.postMessage({ type: 'hello', tabId: state.tabId, t: Date.now() });
        setInterval(function () {
            if (state.channel) {
                state.channel.postMessage({ type: 'heartbeat', tabId: state.tabId, t: Date.now() });
            }
        }, HEARTBEAT_MS);
    }

    // ===================== 水印（docs/05 第 8 章） =====================

    function drawWatermark(text) {
        var canvas = document.createElement('canvas');
        canvas.width = 320;
        canvas.height = 180;
        var c = canvas.getContext('2d');
        c.font = '14px sans-serif';
        c.fillStyle = 'rgba(0,0,0,0.08)';   // 透明度 0.06–0.10
        c.translate(160, 90);
        c.rotate(-0.3);
        c.textAlign = 'center';
        c.fillText(text, 0, 0);
        return canvas.toDataURL('image/png');
    }

    function watermarkText() {
        var now = new Date();
        var pad = function (n) { return (n < 10 ? '0' : '') + n; };
        var ts = now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate())
            + ' ' + pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds());
        return (state.studentNo || '') + ' ' + (state.realName || '') + ' ' + ts;
    }

    /** 水印关键样式：被篡改即视为异常 */
    var WM_STYLE = 'position:fixed;inset:0;z-index:2147483647;pointer-events:none;'
        + 'background-repeat:repeat;display:block;visibility:visible;opacity:1;';

    /** 重建水印节点（节点被删除时调用），并上报异常 */
    function rebuildWatermark() {
        var wm = document.getElementById(WM_ID);
        if (wm && wm.parentNode) {
            wm.parentNode.removeChild(wm);
        }
        wm = document.createElement('div');
        wm.id = WM_ID;
        wm.setAttribute('data-exam-wm', '1');
        wm.style.cssText = WM_STYLE;
        document.body.appendChild(wm);
        reportEvent('DEVTOOL_ATTEMPT', { reason: 'watermarkRemoved', at: Date.now() });
        return wm;
    }

    /** 刷新水印文本（每 30 秒），仅改 backgroundImage，不触发自愈逻辑 */
    function refreshWatermarkText() {
        var wm = document.getElementById(WM_ID);
        if (!wm) {
            return;
        }
        wm.style.backgroundImage = 'url(' + drawWatermark(watermarkText()) + ')';
    }

    /**
     * 水印自愈：节点被删或关键样式被改时立即重建并上报。
     * <p>
     * 注意：只做「检测 + 修复」，绝不无条件改写样式，
     * 否则会与 MutationObserver 形成死循环。
     */
    function ensureWatermark() {
        var wm = document.getElementById(WM_ID);
        if (!wm || !wm.parentNode) {
            wm = rebuildWatermark();
            refreshWatermarkText();
            return wm;
        }
        var tampered = wm.style.pointerEvents !== 'none'
            || wm.style.display === 'none'
            || wm.style.visibility === 'hidden'
            || wm.style.zIndex !== '2147483647'
            || wm.style.position !== 'fixed';
        if (tampered) {
            wm.style.cssText = WM_STYLE;
            reportEvent('DEVTOOL_ATTEMPT', { reason: 'watermarkStyleChanged', at: Date.now() });
        }
        if (!wm.style.backgroundImage) {
            refreshWatermarkText();
        }
        return wm;
    }

    function startWatermark() {
        ensureWatermark();
        refreshWatermarkText();
        if (state.watermarkTimer) clearInterval(state.watermarkTimer);
        state.watermarkTimer = setInterval(refreshWatermarkText, WATERMARK_REFRESH_MS);

        // 防删除：节点被删或样式被改立即重建并上报
        if (window.MutationObserver) {
            state.observer = new MutationObserver(function (mutations) {
                if (state.finished) return;
                // 仅在确实涉及水印节点时处理，避免与无关 DOM 变更互相触发
                var relevant = false;
                for (var i = 0; i < mutations.length; i++) {
                    var m = mutations[i];
                    if (m.type === 'attributes') {
                        if (m.target && m.target.id === WM_ID) {
                            relevant = true;
                            break;
                        }
                    } else if (m.type === 'childList') {
                        for (var j = 0; j < m.removedNodes.length; j++) {
                            if (m.removedNodes[j] && m.removedNodes[j].id === WM_ID) {
                                relevant = true;
                                break;
                            }
                        }
                        if (relevant) break;
                    }
                }
                if (relevant) {
                    ensureWatermark();
                }
            });
            state.observer.observe(document.body, {
                childList: true,
                subtree: true,
                attributes: true,
                attributeFilter: ['style', 'class', 'id']
            });
        }
    }

    function stopWatermark() {
        if (state.watermarkTimer) {
            clearInterval(state.watermarkTimer);
            state.watermarkTimer = null;
        }
        if (state.observer) {
            state.observer.disconnect();
            state.observer = null;
        }
        var wm = document.getElementById(WM_ID);
        if (wm && wm.parentNode) wm.parentNode.removeChild(wm);
    }

    // ===================== 操作拦截（docs/05 第 9 章） =====================

    function isEditableTarget(target) {
        if (!target) return false;
        var tag = (target.tagName || '').toUpperCase();
        if (tag === 'TEXTAREA') return true;
        if (tag === 'INPUT') {
            var type = (target.type || '').toLowerCase();
            return type === 'text' || type === 'search' || type === 'number';
        }
        return !!target.isContentEditable;
    }

    function logCopyAttemptOnce(kind) {
        if (state.copyLogged) return;
        state.copyLogged = true;
        reportEvent('COPY_ATTEMPT', { kind: kind, at: Date.now() });
    }

    function bindOperationBlocking() {
        // 右键
        document.addEventListener('contextmenu', function (e) {
            e.preventDefault();
            logCopyAttemptOnce('contextmenu');
        });

        // 复制 / 剪切 / 粘贴：主观题作答框必须允许输入与选中
        ['copy', 'cut', 'paste'].forEach(function (type) {
            document.addEventListener(type, function (e) {
                if (isEditableTarget(e.target)) return;
                e.preventDefault();
                logCopyAttemptOnce(type);
            });
        });

        // 文本选中（题目与选项）；作答框除外
        document.addEventListener('selectstart', function (e) {
            if (isEditableTarget(e.target)) return;
            e.preventDefault();
        });

        // 拖拽
        document.addEventListener('dragstart', function (e) {
            e.preventDefault();
        });

        // 打印
        window.addEventListener('beforeprint', function () {
            reportEvent('DEVTOOL_ATTEMPT', { reason: 'print', at: Date.now() });
        });
        window.addEventListener('afterprint', function () {
            reportEvent('DEVTOOL_ATTEMPT', { reason: 'afterprint', at: Date.now() });
        });

        // 快捷键
        document.addEventListener('keydown', function (e) {
            var key = (e.key || '').toLowerCase();
            var ctrl = e.ctrlKey || e.metaKey;
            var devtool = key === 'f12'
                || (ctrl && e.shiftKey && ['i', 'j', 'c'].indexOf(key) >= 0)
                || (ctrl && ['u', 'p'].indexOf(key) >= 0);
            var refresh = (ctrl && key === 'r') || key === 'f5';
            var save = ctrl && key === 's';

            if (devtool) {
                e.preventDefault();
                reportEvent('DEVTOOL_ATTEMPT', { key: e.key, at: Date.now() });
                return;
            }
            if (save) {
                e.preventDefault();
                return;
            }
            if (refresh) {
                e.preventDefault();
                if (window.confirm('考试过程中刷新会中断作答，确定刷新吗？已保存的答案不会丢失。')) {
                    window.location.reload();
                } else {
                    reportEvent('DEVTOOL_ATTEMPT', { key: e.key, at: Date.now() });
                }
            }
        });
    }

    // ===================== 离开确认（docs/05 9.3） =====================

    function beforeUnloadHandler(e) {
        if (state.finished) return;
        e.preventDefault();
        e.returnValue = '';   // 触发浏览器原生确认框
        return '';
    }

    function enableBeforeUnload() {
        window.addEventListener('beforeunload', beforeUnloadHandler);
    }

    /** 考试结束后必须移除，否则学生无法正常离开页面 */
    function disableBeforeUnload() {
        window.removeEventListener('beforeunload', beforeUnloadHandler);
    }

    /** 注册「离开前」的收尾钩子（如等待录屏队列清空） */
    function beforeLeave(fn) {
        state.beforeLeave = fn;
    }

    /** 交卷 / 强制交卷后调用：执行收尾并跳转 */
    function leave(targetUrl) {
        if (state.leaving) return;
        state.leaving = true;
        state.finished = true;
        disableBeforeUnload();
        stopWatermark();
        if (state.channel) {
            try { state.channel.close(); } catch (e) { /* ignore */ }
            state.channel = null;
        }
        var go = function () {
            window.location.href = targetUrl || url('/student/exam/list');
        };
        if (typeof state.beforeLeave === 'function') {
            var p;
            try {
                p = state.beforeLeave();
            } catch (e) {
                p = null;
            }
            if (p && typeof p.then === 'function') {
                p.then(go, go);
                return;
            }
        }
        go();
    }

    // ===================== 遮罩 =====================

    function showOverlay(msg, sub) {
        var overlay = document.getElementById('guardOverlay');
        if (!overlay) return;
        var msgEl = document.getElementById('guardMsg');
        var subEl = document.getElementById('guardSub');
        if (msgEl) msgEl.textContent = msg || '';
        if (subEl) subEl.textContent = sub || '';
        overlay.classList.add('show');
    }

    function hideOverlay() {
        var overlay = document.getElementById('guardOverlay');
        if (overlay) overlay.classList.remove('show');
    }

    // ===================== 初始化 =====================

    /**
     * 作答页初始化。
     * @param options {paperId, studentNo, realName, onForceSubmit}
     */
    function init(options) {
        options = options || {};
        state.paperId = options.paperId;
        state.studentNo = options.studentNo || '';
        state.realName = options.realName || '';
        state.onForceSubmit = options.onForceSubmit || null;
        if (state.inited) return;
        state.inited = true;

        bindFullscreen();
        bindSwitchDetection();
        bindMultiTab();
        bindOperationBlocking();
        enableBeforeUnload();
    }

    window.ExamGuard = {
        init: init,
        runSelfCheck: runSelfCheck,
        enterFullscreen: enterFullscreen,
        reportEvent: reportEvent,
        reportSwitch: reportSwitch,
        startWatermark: startWatermark,
        stopWatermark: stopWatermark,
        showOverlay: showOverlay,
        hideOverlay: hideOverlay,
        beforeLeave: beforeLeave,
        disableBeforeUnload: disableBeforeUnload,
        leave: leave,
        flushPending: flushPending
    };

})(window, window.jQuery);
