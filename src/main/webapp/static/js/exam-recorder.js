/* ==========================================================================
   exam-recorder.js · 录屏（docs/05 第 6 章、docs/01 4.3）
   - getDisplayMedia({video:{1280x720,15fps}, audio:false})
   - MediaRecorder mimeType video/webm;codecs=vp8，500kbps，start(10000) 每 10 秒分片
   - 串行上传队列，失败重试 3 次（间隔 2s / 4s / 8s），仍失败上报 RECORD_UPLOAD_FAIL
   - track.onended 上报 RECORD_STOP 并提示重新授权
   - 交卷时等待队列清空（最多 10 秒）
   ========================================================================== */
(function (window, $) {
    'use strict';

    var CHUNK_MS = 10000;
    var VIDEO_BITS = 500000;
    var RETRY_DELAYS = [2000, 4000, 8000];
    var MAX_WAIT_MS = 10000;
    var MIME = 'video/webm;codecs=vp8';

    var state = {
        paperId: null,
        stream: null,
        recorder: null,
        chunkIndex: 0,
        queue: [],
        uploading: false,
        stopped: false,
        startedAt: 0
    };

    function url(path) {
        return (window.Exam && Exam.url) ? Exam.url(path) : path;
    }

    function csrfToken() {
        if (window.Exam && Exam.csrfToken) return Exam.csrfToken();
        var meta = document.querySelector('meta[name="csrf-token"]');
        return meta ? meta.getAttribute('content') : '';
    }

    function sleep(ms) {
        return new Promise(function (resolve) { setTimeout(resolve, ms); });
    }

    function report(eventType, detail) {
        if (window.ExamGuard && ExamGuard.reportEvent) {
            return ExamGuard.reportEvent(eventType, detail);
        }
        return Promise.resolve();
    }

    /** 启动录屏 */
    function start(options) {
        options = options || {};
        state.paperId = options.paperId;
        state.stopped = false;
        state.chunkIndex = 0;
        state.queue = [];

        if (!navigator.mediaDevices || !navigator.mediaDevices.getDisplayMedia) {
            return Promise.reject(new Error('当前浏览器不支持录屏'));
        }

        // 必须在用户手势中调用；引导用户选择「整个屏幕」
        return navigator.mediaDevices.getDisplayMedia({
            video: { width: 1280, height: 720, frameRate: 15 },
            audio: false
        }).then(function (stream) {
            state.stream = stream;
            state.startedAt = Date.now();

            var track = stream.getVideoTracks()[0];
            if (track) {
                track.onended = function () {
                    report('RECORD_STOP', { at: Date.now() });
                    if (window.ExamGuard && ExamGuard.showOverlay) {
                        ExamGuard.showOverlay('录屏已中断，请重新共享屏幕', '点击此处重新授权');
                    }
                    stopRecorder();
                };
            }

            var mimeType = MediaRecorder.isTypeSupported(MIME) ? MIME : '';
            state.recorder = mimeType
                ? new MediaRecorder(stream, { mimeType: mimeType, videoBitsPerSecond: VIDEO_BITS })
                : new MediaRecorder(stream, { videoBitsPerSecond: VIDEO_BITS });

            state.recorder.ondataavailable = function (e) {
                if (e.data && e.data.size > 0) {
                    enqueue(e.data);
                }
            };

            // 每 10 秒产出一个分片
            state.recorder.start(CHUNK_MS);
            report('RECORD_START', { mimeType: state.recorder.mimeType, chunkMs: CHUNK_MS });
            return true;
        });
    }

    function enqueue(blob) {
        var chunk = {
            index: state.chunkIndex++,
            blob: blob,
            durationMs: CHUNK_MS
        };
        state.queue.push(chunk);
        pump();
    }

    /** 串行上传：一次只传一片，避免占用过多带宽 */
    function pump() {
        if (state.uploading || !state.queue.length) return;
        state.uploading = true;
        var chunk = state.queue.shift();
        uploadWithRetry(chunk, 0).then(function () {
            state.uploading = false;
            pump();
        }).catch(function () {
            state.uploading = false;
            pump();
        });
    }

    function uploadWithRetry(chunk, attempt) {
        return uploadOnce(chunk).catch(function (err) {
            if (attempt >= RETRY_DELAYS.length) {
                // 重试 3 次仍失败：记异常，不中断考试
                report('RECORD_UPLOAD_FAIL', {
                    chunkIndex: chunk.index,
                    size: chunk.blob.size,
                    reason: err && err.message ? err.message : 'unknown'
                });
                return null;
            }
            return sleep(RETRY_DELAYS[attempt]).then(function () {
                return uploadWithRetry(chunk, attempt + 1);
            });
        });
    }

    function uploadOnce(chunk) {
        var form = new FormData();
        form.append('paperId', state.paperId);
        form.append('chunkIndex', chunk.index);
        form.append('durationMs', chunk.durationMs);
        form.append('file', chunk.blob, 'chunk_' + chunk.index + '.webm');

        return fetch(url('/student/proctor/record-chunk'), {
            method: 'POST',
            headers: {
                'X-CSRF-Token': csrfToken(),
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: form,
            credentials: 'same-origin'
        }).then(function (res) {
            if (!res.ok) throw new Error('HTTP ' + res.status);
            return res.json();
        }).then(function (json) {
            if (!json || json.code !== 0) {
                throw new Error((json && json.message) || '分片上传失败');
            }
            return json.data;
        });
    }

    function stopRecorder() {
        if (state.recorder && state.recorder.state !== 'inactive') {
            try {
                state.recorder.stop();
            } catch (e) {
                /* ignore */
            }
        }
        if (state.stream) {
            state.stream.getTracks().forEach(function (t) {
                t.onended = null;
                t.stop();
            });
            state.stream = null;
        }
    }

    /**
     * 交卷时等待队列清空（最多等 10 秒）。
     * @returns Promise，resolve 表示已清空或超时
     */
    function flush(maxWaitMs) {
        state.stopped = true;
        stopRecorder();
        var deadline = Date.now() + (maxWaitMs || MAX_WAIT_MS);
        return new Promise(function (resolve) {
            (function check() {
                if (!state.uploading && !state.queue.length) {
                    resolve(true);
                    return;
                }
                if (Date.now() >= deadline) {
                    // 超时仍未清空：上报剩余分片失败
                    var left = state.queue.length + (state.uploading ? 1 : 0);
                    report('RECORD_UPLOAD_FAIL', { reason: 'flushTimeout', left: left });
                    resolve(false);
                    return;
                }
                pump();
                setTimeout(check, 200);
            })();
        });
    }

    function stop() {
        state.stopped = true;
        stopRecorder();
        return Promise.resolve();
    }

    function isRunning() {
        return !!(state.recorder && state.recorder.state === 'recording');
    }

    window.ExamRecorder = {
        start: start,
        stop: stop,
        flush: flush,
        isRunning: isRunning
    };

})(window, window.jQuery);
