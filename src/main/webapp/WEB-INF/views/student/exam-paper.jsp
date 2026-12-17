<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta http-equiv="X-UA-Compatible" content="IE=edge">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="${csrfToken}">
    <title><c:out value="${empty pageTitle ? '在线作答' : pageTitle}"/></title>
    <link rel="stylesheet" href="${ctx}/static/css/main.css?v=workspace-2">
    <script src="${ctx}/static/lib/jquery-3.7.1.min.js"></script>
    <script src="${ctx}/static/js/common.js"></script>
    <style>
        /* Timed workspace: keep the paper quiet, make status and selected answers unmistakable. */
        html, body { margin: 0; padding: 0; background: #f2f5fa; }
        .exam-topbar { position: sticky; top: 0; z-index: 100; color: #fff; background: #172745;
            border-bottom: 1px solid #354c77; box-shadow: 0 4px 12px #1b2b4a26; }
        .exam-topbar-inner { max-width: 1160px; margin-inline: auto; padding: 13px clamp(14px,3vw,32px);
            display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 10px 24px; }
        .exam-topbar .title { font-size: 17px; font-weight: 700; overflow-wrap: anywhere; }
        .exam-topbar .eyebrow { display: block; color: #c1cdec; font-size: 11px; font-weight: 600; letter-spacing: .12em; }
        .exam-topbar .meta { display: flex; align-items: stretch; flex-wrap: wrap; gap: 6px 9px; font-size: 13px; }
        .exam-pulse { display: inline-flex; align-items: center; gap: 4px; padding: 6px 11px; border-radius: 8px;
            color: #dae5ff; background: #253a60; font-variant-numeric: tabular-nums; }
        .exam-pulse strong { color: #fff; }
        .countdown { display: inline-block; padding: 5px 13px; border-radius: 8px; background: #e9efff; color: #162e6d;
            font: 750 18px/1.4 Consolas, monospace; font-variant-numeric: tabular-nums; }
        .countdown.warn { color: #663400; background: #ffdf9f; }
        .countdown.danger { background: #ffd9df; color: #9a1526; }
        .exam-container { max-width: 850px; margin: 0 auto; padding: 24px clamp(12px,3vw,26px) 64px; }
        .question-card { overflow: hidden; background: white; border: 1px solid #dbe4f0; border-radius: 13px;
            margin-bottom: 16px; box-shadow: 0 2px 7px #162c4910; }
        .question-card .q-head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap;
            gap: 6px; padding: 12px 17px; border-bottom: 1px solid #e6edf7; background: #f6f8fd; }
        .question-card .q-body { padding: 17px; }
        .q-stem { white-space: pre-wrap; overflow-wrap: anywhere; line-height: 1.82; margin-bottom: 14px; font-size: 15px; }
        .q-option { display: flex; align-items: baseline; gap: 7px; padding: 10px 12px; border: 1px solid #dbe4f0;
            border-radius: 9px; margin-bottom: 8px; cursor: pointer; overflow-wrap: anywhere; min-height: 42px; }
        .q-option:hover { background: #f7f9ff; }
        .q-option:has(input:checked) { border-color: #7797ec; background: #edf2ff; color: #192f78; }
        .q-option:focus-within { border-color: #4167db; }
        .q-option input { accent-color: #254ed0; flex: 0 0 auto; }
        .q-textarea { width: 100%; min-height: 140px; padding: 12px; border: 1px solid #a9b7cd; border-radius: 9px;
            resize: vertical; font-size: 15px; line-height: 1.7; }
        .save-state { font-size: 12px; color: #475772; }
        .question-card .save-state { border-radius: 99px; background: #eaf0f8; padding: 3px 8px; }
        .question-card .save-state.saving { color: #834000; background: #fff0d9; }
        .question-card .save-state.error { color: #a01829; background: #ffe9ec; }
        .exam-footer { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px;
            padding: 15px 17px; border: 1px solid #dbe4f0; border-radius: 12px; background: #fff; }
        .exam-footer .save-state { margin: 0; }
        .no-select { -webkit-user-select: none; user-select: none; }
        #guardOverlay, #startGate {
            position: fixed; inset: 0; z-index: 2147483646; display: none;
            background: rgba(15,27,49,.95); color: #fff; align-items: center; justify-content: center;
            flex-direction: column; text-align: center; padding: 24px;
        }
        #guardOverlay.show, #startGate.show { display: flex; }
        #guardOverlay .msg, #startGate .msg { font-size: clamp(18px,4vw,24px); margin-bottom: 12px; max-width: 36rem; }
        #guardOverlay .text-secondary, #startGate .text-secondary { color: #d7e0f7; max-width: 34rem; }
        #camPreview { position: fixed; right: 12px; bottom: 12px; width: 144px; height: 108px;
            z-index: 90; border: 1px solid #b6c7e5; border-radius: 8px; background: #000; object-fit: cover; opacity: .88; }
        @media (max-width: 720px) {
            .exam-topbar-inner { padding-block: 9px; }
            .exam-pulse { padding: 4px 7px; }
            .exam-topbar .title { font-size: 15px; }
            .countdown { font-size: 16px; padding: 3px 8px; }
            .exam-container { padding-bottom: 106px; }
            .question-card .q-head, .question-card .q-body { padding: 11px 13px; }
            #camPreview { bottom: 7px; right: 7px; width: 84px; height: 63px; }
        }
    </style>
</head>
<body>

<header id="paperHeader" class="exam-topbar no-select" inert>
    <div class="exam-topbar-inner">
        <div class="title"><span class="eyebrow">在线作答</span><c:out value="${paperNo}"/></div>
        <div class="meta">
            <span class="exam-pulse">已答 <strong id="answeredCount">0</strong> / <strong id="totalCount">0</strong></span>
            <span class="exam-pulse">切屏 <strong id="switchCount">0</strong> / <strong id="switchLimit">-</strong></span>
            <span class="countdown" id="countdown" role="timer" aria-label="考试剩余时间">--:--:--</span>
        </div>
    </div>
</header>

<main id="paperWorkspace" class="exam-container" aria-label="试卷作答区" tabindex="-1" inert>
    <div id="paperLoading" class="card"><div class="card-body empty">正在加载试卷…</div></div>
    <div id="paperBody"></div>

    <div class="exam-footer">
        <div class="save-state" id="saveState">答案会自动保存。手动交卷前会先检查未保存的答案。</div>
        <button class="btn btn-lg btn-primary" id="btnSubmit" disabled>交卷</button>
    </div>
</main>

<%-- 摄像头抓拍用的 video：不可 display:none --%>
<video id="camPreview" playsinline muted></video>

<%-- 进入全屏 / 启动录制需要用户手势，页面加载后必须由学生点击确认 --%>
<div id="startGate" class="show" role="dialog" aria-modal="true" aria-labelledby="startGateTitle" aria-describedby="startGateHint" tabindex="-1">
    <div id="startGateTitle" class="msg">开始作答前，请完成本场考试所需的权限设置</div>
    <div id="startGateHint" class="text-secondary" role="status" aria-live="polite" style="margin-bottom:20px;">
        请先进入全屏，再按提示完成本场考试要求的设备授权。
    </div>
    <button class="btn btn-lg btn-primary" id="btnBegin" disabled>进入全屏</button>
    <button class="btn btn-lg btn-primary hidden" id="btnRetryPaper" type="button">重新加载试卷</button>
</div>

<%-- 遮罩 --%>
<div id="guardOverlay">
    <div class="msg" id="guardMsg">请返回全屏继续作答</div>
    <div class="text-secondary" id="guardSub">3 秒后将尝试重新进入全屏</div>
</div>

<script src="${ctx}/static/js/exam-guard.js"></script>
<script src="${ctx}/static/js/exam-recorder.js"></script>
<script src="${ctx}/static/js/exam-camera.js"></script>
<script src="${ctx}/static/js/exam-answer.js"></script>
<script>
    $(function () {
        var paperId = '<c:out value="${paperId}"/>';
        var studentNo = '<c:out value="${studentNo}"/>';
        var realName = '<c:out value="${realName}"/>';
        var ctxPath = '${ctx}';

        // 从自检页带入的开始结果（needRecord / needCamera / maxSwitchCount / deadlineAt）
        var startInfo = null;
        try {
            startInfo = JSON.parse(sessionStorage.getItem('exam_start_' + paperId) || 'null');
        } catch (e) {
            startInfo = null;
        }

        window.__EXAM_CTX__ = {
            ctx: ctxPath,
            paperId: paperId,
            studentNo: studentNo,
            realName: realName
        };

        ExamGuard.init({
            paperId: paperId,
            studentNo: studentNo,
            realName: realName,
            onForceSubmit: function (data) {
                ExamAnswer.forceFinish(data);
            }
        });

        // 交卷 / 强制交卷前先停掉录制（等待上传队列清空，最多 10 秒）
        ExamGuard.beforeLeave(function () {
            return $.when(
                ExamRecorder.flush(10000),
                ExamCamera.stop()
            );
        });

        // ---------- 渲染试卷 ----------
        function renderPaper(paper) {
            var html = '';
            $.each(paper.questions || [], function (_, q) {
                html += '<div class="question-card" data-pq="' + q.paperQuestionId + '" data-form="'
                    + Exam.escape(q.answerForm) + '">'
                    + '<div class="q-head no-select">'
                    + '<span><span class="tag tag-primary">' + Exam.escape(q.typeName) + '</span> '
                    + '第 ' + q.sortOrder + ' 题</span>'
                    + '<span class="save-state" data-role="state" aria-live="polite">未作答</span>'
                    + '</div>'
                    + '<div class="q-body">'
                    + '<div class="q-stem no-select">' + Exam.escape(q.stem || '') + '</div>'
                    + renderAnswerArea(q)
                    + '<div class="text-muted mt-8 no-select">本题 ' + (q.score == null ? '-' : q.score) + ' 分</div>'
                    + '</div></div>';
            });
            $('#paperBody').html(html || '<div class="card"><div class="card-body empty">试卷为空，请联系教师</div></div>');
            $('#totalCount').text((paper.questions || []).length);
            ExamAnswer.bindQuestions();
            paperHasQuestions = !!(paper.questions || []).length;
        }

        function renderAnswerArea(q) {
            if (q.answerForm === 'TEXT') {
                return '<textarea class="q-textarea" data-role="text" maxlength="5000" '
                    + 'aria-label="第 ' + q.sortOrder + ' 题答案" placeholder="请在此作答，内容每 5 秒自动保存">'
                    + Exam.escape(q.answerText || '') + '</textarea>';
            }
            if (q.answerForm === 'JUDGE') {
                var judge = [{ label: 'T', content: '正确' }, { label: 'F', content: '错误' }];
                return renderOptions(q, judge, 'radio');
            }
            if (q.answerForm === 'MULTI') {
                return renderOptions(q, q.options || [], 'checkbox');
            }
            return renderOptions(q, q.options || [], 'radio');
        }

        function renderOptions(q, options, type) {
            if (!options.length) {
                return '<div class="text-muted">本题无选项</div>';
            }
            var selected = (q.answerChoice || '').split(',');
            var html = '';
            $.each(options, function (_, o) {
                var checked = $.inArray(o.label, selected) >= 0 ? ' checked' : '';
                html += '<label class="q-option no-select">'
                    + '<input type="' + type + '" name="q_' + q.paperQuestionId + '" '
                    + 'value="' + Exam.escape(o.label) + '" data-role="choice"' + checked + '/>'
                    + Exam.escape(o.label) + '. ' + Exam.escape(o.content || '')
                    + '</label>';
            });
            return html;
        }

        // 先进入全屏，再用独立点击启动必需设备。共享屏幕必须在该点击的调用栈中申请。
        function beginExam() {
            if (startupBusy || startupDone) return;
            var $button = $('#btnBegin').prop('disabled', true);
            startupBusy = true;

            function readyForNextStep() {
                if (recordReady && cameraReady) {
                    startupDone = true;
                    $('#startGate').removeClass('show');
                    $('#paperHeader, #paperWorkspace').removeAttr('inert');
                    $('#btnSubmit').prop('disabled', !paperHasQuestions);
                    document.getElementById('paperWorkspace').focus();
                    ExamGuard.startWatermark();
                    return;
                }
                $('#startGateHint').text(recordReady
                    ? '请在浏览器弹窗中允许摄像头。'
                    : '请在屏幕共享弹窗中选择「整个屏幕」。');
                $button.text(recordReady ? '授权摄像头' : '共享屏幕');
            }

            if (!document.fullscreenElement) {
                ExamGuard.enterFullscreen().then(readyForNextStep).catch(function () {
                    $('#startGateHint').text('无法进入全屏，请检查浏览器权限后重试。');
                }).finally(function () {
                    startupBusy = false;
                    $button.prop('disabled', startupDone);
                    if (!startupDone) $button[0].focus();
                });
                return;
            }

            if (recordReady && cameraReady) {
                readyForNextStep();
                startupBusy = false;
                return;
            }

            var recording = !recordReady;
            var job;
            try {
                job = recording ? ExamRecorder.start({ paperId: paperId })
                    : ExamCamera.start({ paperId: paperId, videoEl: document.getElementById('camPreview') });
            } catch (err) {
                job = Promise.reject(err);
            }
            Promise.resolve(job).then(function () {
                if (recording) recordReady = true;
                else cameraReady = true;
                readyForNextStep();
            }).catch(function () {
                $('#startGateHint').text(recording
                    ? '未能启动录屏，请点击按钮重新共享整个屏幕。'
                    : '未能启动摄像头，请检查浏览器权限后重试。');
                $button.text(recording ? '重新共享屏幕' : '重新授权摄像头');
                // 启动失败可能已取得媒体流；只释放失败的那台设备。
                return recording ? ExamRecorder.stop() : ExamCamera.stop();
            }).finally(function () {
                startupBusy = false;
                $button.prop('disabled', startupDone);
                if (!startupDone) $button[0].focus();
            });
        }

        var recordReady = !(startInfo && startInfo.needRecord);
        var cameraReady = !(startInfo && startInfo.needCamera);
        var startupBusy = false;
        var startupDone = false;
        var paperHasQuestions = false;

        document.getElementById('startGate').focus();
        $('#btnRetryPaper').on('click', function () {
            ExamGuard.disableBeforeUnload();
            window.location.reload();
        });
        $('#btnBegin').on('click', beginExam);

        ExamAnswer.init({
            paperId: paperId,
            startInfo: startInfo,
            onReady: function (paper) {
                $('#paperLoading').remove();
                renderPaper(paper);
                $('#btnBegin').prop('disabled', false);
                $('#startGate').addClass('show');
                document.getElementById('btnBegin').focus();
            }
        }).catch(function (err) {
            // 试卷加载失败（如已交卷被拦截器拒绝）：跳结果页或提示
            if (err && err.code === 409) {
                window.location.href = Exam.url('/student/exam/result?paperId=' + paperId);
                return;
            }
            $('#startGateTitle').text('试卷未能加载');
            $('#startGateHint').text((err && err.message) || '请检查网络后重新加载试卷。');
            $('#btnBegin').prop('disabled', true).addClass('hidden');
            $('#btnRetryPaper').removeClass('hidden')[0].focus();
        });

        // ---------- 交卷 ----------
        $('#btnSubmit').on('click', function () {
            if (!startupDone || !paperHasQuestions || !Exam.confirm('交卷后无法继续作答，确定交卷吗？')) return;
            $('#btnSubmit').prop('disabled', true);
            ExamAnswer.submit();
        });
    });
</script>
</body>
</html>
