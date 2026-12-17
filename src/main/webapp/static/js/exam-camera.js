/* ==========================================================================
   exam-camera.js · 摄像头抓拍（docs/05 第 7 章、docs/01 4.3）
   - getUserMedia({video:{640x480, facingMode:'user'}, audio:false})
   - 每 30 秒 canvas 抓拍，JPEG 压缩 0.7 上传
   - 上传失败重试 2 次，仍失败记 CAMERA_UPLOAD_FAIL
   - 抓拍用 video 元素必须在 DOM 中（可隐藏但不能 display:none，否则部分浏览器不渲染帧）
   ========================================================================== */
(function (window, $) {
    'use strict';

    var CAPTURE_MS = 30000;
    var WIDTH = 640;
    var HEIGHT = 480;
    var JPEG_QUALITY = 0.7;
    var RETRY_TIMES = 2;   // 失败重试 2 次（共 3 次尝试）

    var state = {
        paperId: null,
        stream: null,
        video: null,
        timer: null,
        stopped: false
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

    /**
     * 启动摄像头并开启定时抓拍。
     * @param options {paperId, videoEl}
     */
    function start(options) {
        options = options || {};
        state.paperId = options.paperId;
        state.stopped = false;

        if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
            return Promise.reject(new Error('当前浏览器不支持摄像头'));
        }

        return navigator.mediaDevices.getUserMedia({
            video: { width: WIDTH, height: HEIGHT, facingMode: 'user' },
            audio: false
        }).then(function (stream) {
            state.stream = stream;
            var video = options.videoEl || createVideoElement();
            state.video = video;
            video.srcObject = stream;
            video.muted = true;
            video.setAttribute('playsinline', 'playsinline');
            var playPromise = video.play();
            if (playPromise && playPromise.catch) {
                playPromise.catch(function () {
                    /* 自动播放被拒时静默处理，抓拍仍可尝试 */
                });
            }

            var track = stream.getVideoTracks()[0];
            if (track) {
                track.onended = function () {
                    report('CAMERA_STOP', { at: Date.now() });
                    if (window.ExamGuard && ExamGuard.showOverlay) {
                        ExamGuard.showOverlay('摄像头已中断，请重新授权', '点击此处重新授权');
                    }
                    clearTimer();
                };
            }

            report('CAMERA_START', { width: WIDTH, height: HEIGHT, intervalMs: CAPTURE_MS });

            // 首次抓拍在 5 秒后（给摄像头预热），之后每 30 秒一张
            setTimeout(function () {
                if (!state.stopped) capture();
            }, 5000);
            state.timer = setInterval(function () {
                if (!state.stopped) capture();
            }, CAPTURE_MS);
            return true;
        });
    }

    /** 抓拍用 video 必须存在于 DOM 中，且不能 display:none */
    function createVideoElement() {
        var video = document.createElement('video');
        video.id = 'camPreview';
        video.setAttribute('playsinline', 'playsinline');
        video.muted = true;
        video.style.cssText = 'position:fixed;right:12px;bottom:12px;width:160px;height:120px;'
            + 'z-index:90;opacity:0.85;object-fit:cover;background:#000;';
        document.body.appendChild(video);
        return video;
    }

    function capture() {
        var video = state.video;
        if (!video || !state.stream || video.readyState < 2) {
            return;
        }
        var canvas = document.createElement('canvas');
        canvas.width = WIDTH;
        canvas.height = HEIGHT;
        try {
            canvas.getContext('2d').drawImage(video, 0, 0, WIDTH, HEIGHT);
        } catch (e) {
            report('CAMERA_UPLOAD_FAIL', { reason: 'drawImageFailed' });
            return;
        }
        canvas.toBlob(function (blob) {
            if (!blob) {
                report('CAMERA_UPLOAD_FAIL', { reason: 'toBlobFailed' });
                return;
            }
            uploadWithRetry(blob, 0);
        }, 'image/jpeg', JPEG_QUALITY);
    }

    function uploadWithRetry(blob, attempt) {
        return uploadOnce(blob).catch(function (err) {
            if (attempt >= RETRY_TIMES) {
                report('CAMERA_UPLOAD_FAIL', {
                    size: blob.size,
                    reason: err && err.message ? err.message : 'unknown'
                });
                return null;
            }
            return sleep(2000 * (attempt + 1)).then(function () {
                return uploadWithRetry(blob, attempt + 1);
            });
        });
    }

    function uploadOnce(blob) {
        var form = new FormData();
        form.append('paperId', state.paperId);
        form.append('file', blob, 'snapshot.jpg');

        return fetch(url('/student/proctor/snapshot'), {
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
                throw new Error((json && json.message) || '抓拍上传失败');
            }
            return json.data;
        });
    }

    function clearTimer() {
        if (state.timer) {
            clearInterval(state.timer);
            state.timer = null;
        }
    }

    /** 停止抓拍并释放摄像头（交卷 / 强制交卷时调用） */
    function stop() {
        state.stopped = true;
        clearTimer();
        if (state.stream) {
            state.stream.getTracks().forEach(function (t) {
                t.onended = null;
                t.stop();
            });
            state.stream = null;
        }
        if (state.video) {
            state.video.srcObject = null;
        }
        return Promise.resolve(true);
    }

    function isRunning() {
        return !!(state.stream && state.stream.getVideoTracks().length);
    }

    window.ExamCamera = {
        start: start,
        stop: stop,
        capture: capture,
        isRunning: isRunning
    };

})(window, window.jQuery);
