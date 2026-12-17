/* ==========================================================================
   exam-answer.js · 作答（docs/05 第 15 章、docs/04 6.2 ~ 6.3）
   - 答案自动保存：选项变更立即提交；主观题每 5 秒 + 失焦提交
   - 倒计时：用 serverNow 校正本地时钟偏移，归零自动交卷
   - 每 15 秒轮询服务端状态（是否被强制交卷）
   - 交卷（幂等）+ 上报失败补偿队列由 exam-guard.js 统一处理
   ========================================================================== */
(function (window, $) {
    'use strict';

    var TEXT_SAVE_INTERVAL_MS = 5000;
    var STATUS_POLL_MS = 15000;

    var state = {
        paperId: null,
        questions: [],
        deadlineAt: null,
        offset: 0,          // 服务端时间 - 本地时间（毫秒）
        countdownTimer: null,
        pollTimer: null,
        textTimer: null,
        submitting: false,
        finished: false,
        answers: Object.create(null)
    };

    function url(path) {
        return (window.Exam && Exam.url) ? Exam.url(path) : path;
    }

    function csrfToken() {
        if (window.Exam && Exam.csrfToken) return Exam.csrfToken();
        var meta = document.querySelector('meta[name="csrf-token"]');
        return meta ? meta.getAttribute('content') : '';
    }

    function setState($card, text, cls) {
        $card.find('[data-role="state"]')
            .removeClass('saving error')
            .addClass(cls || '')
            .text(text);
    }

    // ===================== 加载试卷 =====================

    function loadPaper() {
        return fetch(url('/student/exam/paper?paperId=' + encodeURIComponent(state.paperId)), {
            method: 'GET',
            headers: { 'X-Requested-With': 'XMLHttpRequest' },
            credentials: 'same-origin'
        }).then(function (res) {
            if (!res.ok) throw new Error('HTTP ' + res.status);
            return res.json();
        }).then(function (json) {
            if (!json || json.code !== 0) {
                var err = new Error((json && json.message) || '加载试卷失败');
                err.code = json ? json.code : -1;
                throw err;
            }
            return json.data;
        });
    }

    /**
     * 初始化作答页。
     * @param options {paperId, startInfo, onReady(paper)}
     */
    function init(options) {
        options = options || {};
        state.paperId = options.paperId;
        var startInfo = options.startInfo;

        // 时钟校正：offset = serverNow - Date.now()
        if (startInfo && startInfo.serverNow) {
            var serverNow = Exam.parseTime(startInfo.serverNow);
            state.offset = serverNow ? serverNow.getTime() - Date.now() : 0;
        }
        if (startInfo && startInfo.deadlineAt) {
            state.deadlineAt = Exam.parseTime(startInfo.deadlineAt);
        }
        if (startInfo && startInfo.maxSwitchCount != null) {
            $('#switchLimit').text(startInfo.maxSwitchCount);
        }

        return loadPaper().then(function (paper) {            // 以试卷返回的 serverNow / deadlineAt 为准（更精确）
            if (paper.serverNow) {
                var sn = Exam.parseTime(paper.serverNow);
                if (sn) state.offset = sn.getTime() - Date.now();
            }
            if (paper.deadlineAt) {
                state.deadlineAt = Exam.parseTime(paper.deadlineAt);
            }
            state.questions = paper.questions || [];
            updateAnsweredCount();

            if (typeof options.onReady === 'function') {
                options.onReady(paper);
            }

            startCountdown();
            startStatusPoll();
            startTextAutoSave();

            // 供切屏上报附带答题进度
            window.__examProgress = function () {
                return {
                    answered: currentAnsweredCount(),
                    total: state.questions.length
                };
            };
            return paper;
        });
    }

    // ===================== 答案收集 =====================

    function collectAnswer($card) {
        var form = $card.data('form');
        if (form === 'TEXT') {
            return { answerText: $.trim($card.find('[data-role="text"]').val()) };
        }
        var values = [];
        $card.find('[data-role="choice"]:checked').each(function () {
            values.push($(this).val());
        });
        values.sort();
        return { answerChoice: values.join(',') };
    }

    function currentAnsweredCount() {
        var count = 0;
        $('#paperBody .question-card').each(function () {
            var $card = $(this);
            var ans = collectAnswer($card);
            if ((ans.answerText && ans.answerText.length) || (ans.answerChoice && ans.answerChoice.length)) {
                count++;
            }
        });
        return count;
    }

    function updateAnsweredCount() {
        $('#answeredCount').text(currentAnsweredCount());
        $('#totalCount').text(state.questions.length);
    }

    // ===================== 自动保存 =====================

    function answerRecord($card) {
        var key = String($card.data('pq'));
        if (!state.answers[key]) {
            state.answers[key] = { revision: 0, saved: 0, pending: null };
        }
        return state.answers[key];
    }

    function markChanged($card) {
        if (state.finished || state.submitting) return;
        answerRecord($card).revision++;
        setState($card, '待保存', '');
        updateAnsweredCount();
    }

    // One request per question at a time. A delayed older write cannot replace a newer answer.
    function saveAnswer($card, flushing) {
        if (state.finished) return Promise.resolve(false);
        if (state.submitting && !flushing) return Promise.resolve(false);
        var record = answerRecord($card);
        if (record.pending) {
            return record.pending.then(function (ok) {
                if (record.saved < record.revision && (ok || flushing)) {
                    return saveAnswer($card, flushing);
                }
                return ok;
            });
        }
        if (record.saved === record.revision) return Promise.resolve(true);

        var revision = record.revision;
        var payload = collectAnswer($card);
        payload.paperQuestionId = $card.data('pq');
        setState($card, '保存中…', 'saving');
        record.pending = fetch(url('/student/exam/save-answer?paperId=' + encodeURIComponent(state.paperId)), {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                'X-CSRF-Token': csrfToken(),
                'X-Requested-With': 'XMLHttpRequest'
            },
            body: $.param(payload),
            credentials: 'same-origin'
        }).then(function (res) {
            return res.json();
        }).then(function (json) {
            if (!json || json.code !== 0) {
                setState($card, (json && json.message) || '保存失败，稍后重试', 'error');
                return false;
            }
            record.saved = revision;
            if (record.revision === revision) {
                setState($card, '已保存 ' + Exam.formatTime(json.data.savedAt).substring(11), '');
            }
            return true;
        }).catch(function () {
            setState($card, '保存失败，稍后重试', 'error');
            return false;
        }).finally(function () {
            record.pending = null;
        });
        return record.pending;
    }

    function bindQuestions() {
        $('#paperBody').on('change', '[data-role="choice"]', function () {
            var $card = $(this).closest('.question-card');
            markChanged($card);
            saveAnswer($card);
        });
        $('#paperBody').on('blur', '[data-role="text"]', function () {
            saveAnswer($(this).closest('.question-card'));
        });
        $('#paperBody').on('input', '[data-role="text"]', function () {
            markChanged($(this).closest('.question-card'));
        });
        $('#paperBody .question-card').each(function () {
            var $card = $(this);
            var ans = collectAnswer($card);
            var has = (ans.answerText && ans.answerText.length) || (ans.answerChoice && ans.answerChoice.length);
            setState($card, has ? '已保存' : '未作答', '');
        });
        updateAnsweredCount();
    }

    /** Also retries failed option saves; successful revisions are not re-sent. */
    function startTextAutoSave() {
        state.textTimer = setInterval(function () {
            $('#paperBody .question-card').each(function () {
                saveAnswer($(this));
            });
        }, TEXT_SAVE_INTERVAL_MS);
    }

    // ===================== 倒计时 =====================

    function remainingMs() {
        if (!state.deadlineAt) return 0;
        return state.deadlineAt.getTime() - (Date.now() + state.offset);
    }

    function renderCountdown() {
        var ms = remainingMs();
        var sec = Math.max(0, Math.floor(ms / 1000));
        var h = Math.floor(sec / 3600);
        var m = Math.floor((sec % 3600) / 60);
        var s = sec % 60;
        var pad = function (n) { return (n < 10 ? '0' : '') + n; };
        var $el = $('#countdown');
        $el.text(pad(h) + ':' + pad(m) + ':' + pad(s));
        $el.removeClass('warn danger');
        if (sec <= 60) {
            $el.addClass('danger');
        } else if (sec <= 300) {
            $el.addClass('warn');
        }
        return ms;
    }

    function startCountdown() {
        renderCountdown();
        state.countdownTimer = setInterval(function () {
            var ms = renderCountdown();
            if (ms <= 0 && !state.finished && !state.submitting) {
                // 归零自动交卷（服务端 ForceSubmitJob 兜底）
                stopTimers();
                submit(true);
            }
        }, 1000);
    }

    // ===================== 状态轮询 =====================

    function startStatusPoll() {
        state.pollTimer = setInterval(function () {
            if (state.finished || state.submitting) return;
            fetch(url('/student/proctor/status?paperId=' + encodeURIComponent(state.paperId)), {
                method: 'GET',
                headers: { 'X-Requested-With': 'XMLHttpRequest' },
                credentials: 'same-origin'
            }).then(function (res) {
                if (!res.ok) throw new Error('HTTP ' + res.status);
                return res.json();
            }).then(function (json) {
                if (!json || json.code !== 0) return;
                var data = json.data;
                if (data.switchCount != null) {
                    $('#switchCount').text(data.switchCount);
                }
                // Load returns an exact server deadline; polling seconds are rounded.
                // Polling settles an early end on the server rather than guessing a new client deadline.
                if (data.forceSubmitted || data.status === 'SUBMITTED') {
                    forceFinish(data);
                }
            }).catch(function () {
                /* 网络异常：补偿队列由 ExamGuard 负责 */
            });
        }, STATUS_POLL_MS);
    }

    function stopTimers() {
        if (state.countdownTimer) {
            clearInterval(state.countdownTimer);
            state.countdownTimer = null;
        }
        if (state.pollTimer) {
            clearInterval(state.pollTimer);
            state.pollTimer = null;
        }
        if (state.textTimer) {
            clearInterval(state.textTimer);
            state.textTimer = null;
        }
    }

    // ===================== 交卷 =====================

    /** 主动交卷（幂等：服务端已交卷直接返回原结果） */
    function submit(auto) {
        if (state.submitting || state.finished) return;
        state.submitting = true;
        stopTimers();
        var enabled = Array.from(document.querySelectorAll(
            '#paperBody [data-role="text"]:not(:disabled), #paperBody [data-role="choice"]:not(:disabled)'));
        enabled.forEach(function (element) { element.disabled = true; });
        $('#btnSubmit').prop('disabled', true);

        function retry(message) {
            if (state.finished) return;
            state.submitting = false;
            if (!auto) {
                enabled.forEach(function (element) { element.disabled = false; });
                $('#btnSubmit').prop('disabled', false);
            }
            Exam.error(message);
            startCountdown();
            startStatusPoll();
            startTextAutoSave();
        }

        var pending = [];
        $('#paperBody .question-card').each(function () {
            var $card = $(this);
            var record = answerRecord($card);
            // A deadline-triggered submission cannot commit new answers after cutoff.
            // It may briefly wait for previously dispatched writes.
            if (auto) {
                if (record.pending) pending.push(record.pending);
            } else {
                pending.push(saveAnswer($card, true));
            }
        });
        return Promise.all(pending).then(function (results) {
            if (state.finished) return null;
            if (!auto && results.some(function (ok) { return !ok; })) {
                retry('有答案尚未保存，未交卷。请检查网络后重试。');
                return null;
            }
            return fetch(url('/student/exam/submit?paperId=' + encodeURIComponent(state.paperId)), {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                    'X-CSRF-Token': csrfToken(),
                    'X-Requested-With': 'XMLHttpRequest'
                },
                body: 'paperId=' + encodeURIComponent(state.paperId),
                credentials: 'same-origin'
            }).then(function (res) {
                return res.json();
            }).then(function (json) {
                if (state.finished) return;
                if (!json || json.code !== 0) {
                    retry((json && json.message) || '交卷失败，请重试');
                    return;
                }
                state.finished = true;
                if (window.ExamGuard) {
                    ExamGuard.reportEvent('SUBMIT', { submitType: json.data.submitType, auto: !!auto });
                    ExamGuard.leave(url('/student/exam/result?paperId=' + state.paperId));
                } else {
                    window.location.href = url('/student/exam/result?paperId=' + state.paperId);
                }
            });
        }).catch(function () {
            retry('网络异常，交卷失败，请重试');
        });
    }

    /** 被强制交卷：停止作答、停止录制、跳结果页 */
    function forceFinish(data) {
        if (state.finished) return;
        state.finished = true;
        state.submitting = true;
        stopTimers();
        $('#btnSubmit').prop('disabled', true);

        var tip = '考试已被强制交卷';
        if (data && data.submitType === 'SWITCH_LIMIT') {
            tip = '切屏次数已达上限，系统已强制交卷';
        } else if (data && data.submitType === 'TEACHER_FORCE') {
            tip = '教师已强制交卷';
        } else if (data && data.submitType === 'TIMEOUT') {
            tip = '作答时间已到，系统已自动交卷';
        }
        if (window.Exam) Exam.warn(tip);

        if (window.ExamGuard) {
            ExamGuard.leave(url('/student/exam/result?paperId=' + state.paperId));
        } else {
            window.location.href = url('/student/exam/result?paperId=' + state.paperId);
        }
    }

    window.ExamAnswer = {
        init: init,
        bindQuestions: bindQuestions,
        saveAnswer: saveAnswer,
        submit: submit,
        forceFinish: forceFinish,
        remainingMs: remainingMs
    };

})(window, window.jQuery);
