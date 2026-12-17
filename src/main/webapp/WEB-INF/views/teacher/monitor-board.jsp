<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><%@ include file="/WEB-INF/views/common/head.jsp" %></head>
<body>
<div class="layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jsp" %>
    <div class="main">
        <%@ include file="/WEB-INF/views/common/topbar.jsp" %>
        <div class="content">

            <div class="card">
                <div class="card-header">
                    <span>监考看板 · <c:out value="${examTitle}"/></span>
                    <span class="btn-group">
                        <span class="tag tag-primary" id="examStatus"><c:out value="${examStatus}"/></span>
                        <a class="btn btn-sm" href="${ctx}/teacher/exam/detail?id=${examId}">考试详情</a>
                        <button class="btn btn-sm" id="btnRefresh">立即刷新</button>
                    </span>
                </div>
                <div class="card-body">
                    <div class="stat-grid">
                        <div class="stat-card">
                            <div class="label">班级人数</div>
                            <div class="value" id="sumTotal">0</div>
                        </div>
                        <div class="stat-card">
                            <div class="label">未进入</div>
                            <div class="value" id="sumNotStarted">0</div>
                        </div>
                        <div class="stat-card">
                            <div class="label">作答中</div>
                            <div class="value" id="sumInProgress">0</div>
                        </div>
                        <div class="stat-card">
                            <div class="label">已交卷</div>
                            <div class="value" id="sumSubmitted">0</div>
                        </div>
                        <div class="stat-card">
                            <div class="label">强制交卷</div>
                            <div class="value text-danger" id="sumForce">0</div>
                        </div>
                    </div>
                    <div class="text-muted mt-8">
                        每 10 秒自动刷新；最近刷新：<span id="lastRefresh">—</span>
                    </div>
                </div>
            </div>

            <div class="card">
                <div class="card-header">
                    <span>学生状态</span>
                    <span class="text-muted">切屏 = 上限-1 标黄；≥ 上限、2 分钟无活动、录屏/摄像头未启动标红</span>
                </div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>学号</th>
                                <th>姓名</th>
                                <th>状态</th>
                                <th class="num">剩余时间</th>
                                <th class="num">已答/总题</th>
                                <th class="num">切屏/上限</th>
                                <th class="num">全屏退出</th>
                                <th>定位</th>
                                <th>录屏 / 摄像头</th>
                                <th class="num">异常事件</th>
                                <th>最近活跃</th>
                                <th class="nowrap">操作</th>
                            </tr>
                            </thead>
                            <tbody id="boardBody">
                            <tr><td colspan="12" class="empty">正在加载…</td></tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

        </div>
    </div>
</div>

<!-- 录屏播放 -->
<div class="modal-mask" id="recordModal">
    <div class="modal modal-lg">
        <div class="modal-header">
            <span>录屏回放（按分片顺序连续播放）</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <video id="recordVideo" controls style="width:100%;background:#000;"></video>
            <div class="mt-8 text-muted" id="recordInfo"></div>
            <div class="table-wrap mt-8">
                <table class="table">
                    <thead>
                    <tr><th>分片</th><th class="num">时长(秒)</th><th class="num">大小</th><th>上传时间</th><th>状态</th><th>下载</th></tr>
                    </thead>
                    <tbody id="recordBody"></tbody>
                </table>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn btn-primary" onclick="Exam.closeModal('recordModal')">关闭</button>
        </div>
    </div>
</div>

<!-- 抓拍查看 -->
<div class="modal-mask" id="snapModal">
    <div class="modal modal-lg">
        <div class="modal-header">
            <span>摄像头抓拍</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <div id="snapGrid" style="display:flex;flex-wrap:wrap;gap:10px;"></div>
            <div class="mt-16" id="snapLargeWrap" style="text-align:center;">
                <img id="snapLarge" alt="抓拍大图" style="max-width:100%;border:1px solid #e5e7eb;"/>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn btn-primary" onclick="Exam.closeModal('snapModal')">关闭</button>
        </div>
    </div>
</div>

<script>
    $(function () {
        var examId = '<c:out value="${examId}"/>';
        var polling = null;
        var recordChunks = [];
        var recordIdx = 0;

        function fmtSeconds(sec) {
            if (sec == null) return '-';
            sec = Math.max(0, Math.floor(sec));
            var h = Math.floor(sec / 3600);
            var m = Math.floor((sec % 3600) / 60);
            var s = sec % 60;
            return (h < 10 ? '0' : '') + h + ':' + (m < 10 ? '0' : '') + m + ':' + (s < 10 ? '0' : '') + s;
        }

        function fmtBytes(bytes) {
            if (bytes == null) return '-';
            if (bytes < 1024) return bytes + ' B';
            if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
            return (bytes / 1024 / 1024).toFixed(2) + ' MB';
        }

        function statusTag(status, label) {
            var cls = 'tag';
            if (status === 'IN_PROGRESS') cls += ' tag-warning';
            else if (status === 'SUBMITTED') cls += ' tag-success';
            else if (status === 'FORCE_SUBMITTED') cls += ' tag-danger';
            return '<span class="' + cls + '">' + Exam.escape(label || status) + '</span>';
        }

        function locationText(s) {
            if (s.locationBypass) return '<span class="tag tag-primary">教师放行</span>';
            if (s.locationPassed === true) return '<span class="tag tag-success">通过</span>';
            if (s.locationPassed === false) {
                return '<span class="tag tag-danger">未通过</span>'
                    + (s.locationDistance != null ? ' <span class="text-muted">' + s.locationDistance + 'm</span>' : '');
            }
            return '<span class="text-muted">未校验</span>';
        }

        function renderBoard(data) {
            var sum = data.summary || {};
            $('#examStatus').text(data.examStatusLabel || data.examStatus || '');
            $('#sumTotal').text(sum.total || 0);
            $('#sumNotStarted').text(sum.notStarted || 0);
            $('#sumInProgress').text(sum.inProgress || 0);
            $('#sumSubmitted').text(sum.submitted || 0);
            $('#sumForce').text(sum.forceSubmitted || 0);
            $('#lastRefresh').text(Exam.formatTime(data.serverNow));

            var html = '';
            $.each(data.students || [], function (_, s) {
                var rowStyle = '';
                if (s.alertLevel === 'DANGER') {
                    rowStyle = ' style="background:#fef2f2;"';
                } else if (s.alertLevel === 'WARN') {
                    rowStyle = ' style="background:#fffbeb;"';
                }
                var switchCls = s.switchAlert === 'DANGER' ? 'text-danger text-bold'
                    : (s.switchAlert === 'WARN' ? 'text-warning text-bold' : '');
                var device = '';
                if (s.deviceAlert) {
                    device = '<span class="tag tag-danger">'
                        + (s.recordEnabled ? '' : '录屏未启动 ')
                        + (s.cameraEnabled ? '' : '摄像头未启动')
                        + '</span>';
                } else {
                    device = '<span class="tag tag-success">正常</span>';
                }
                var lastActive = Exam.formatTime(s.lastActiveAt) || '-';
                if (s.idleAlert) {
                    lastActive = '<span class="text-danger text-bold">' + lastActive + '（失联）</span>';
                }
                html += '<tr' + rowStyle + '>'
                    + '<td class="mono">' + Exam.escape(s.studentNo || '') + '</td>'
                    + '<td>' + Exam.escape(s.realName || '') + '</td>'
                    + '<td>' + statusTag(s.status, s.statusLabel) + '</td>'
                    + '<td class="num">' + (s.status === 'IN_PROGRESS' ? fmtSeconds(s.remainingSeconds) : '-') + '</td>'
                    + '<td class="num">' + (s.answeredCount || 0) + ' / ' + (s.totalCount || 0) + '</td>'
                    + '<td class="num ' + switchCls + '">' + (s.switchCount || 0) + ' / ' + (s.switchLimit == null ? '-' : s.switchLimit) + '</td>'
                    + '<td class="num">' + (s.fullscreenExitCount || 0) + '</td>'
                    + '<td>' + locationText(s) + '</td>'
                    + '<td>' + device + '</td>'
                    + '<td class="num">' + (s.abnormalCount || 0) + '</td>'
                    + '<td class="nowrap">' + lastActive + '</td>'
                    + '<td class="nowrap">'
                    + (s.paperId
                        ? '<button class="btn btn-sm" data-act="log" data-paper="' + s.paperId + '">日志</button> '
                          + '<button class="btn btn-sm" data-act="record" data-paper="' + s.paperId + '">录屏</button> '
                          + '<button class="btn btn-sm" data-act="snap" data-paper="' + s.paperId + '">抓拍</button> '
                        : '<span class="text-muted">未进入</span> ')
                    // 未开考学生没有 paperId，放行改传 examId + studentId（后端按留痕方式处理）
                    + '<button class="btn btn-sm" data-act="bypass"'
                    + ' data-paper="' + (s.paperId || '') + '"'
                    + ' data-student="' + s.studentId + '"'
                    + ' data-bypass="' + (s.locationBypass ? 1 : 0) + '">'
                    + (s.locationBypass ? '撤销放行' : '定位放行') + '</button> '
                    + (s.paperId
                        ? '<button class="btn btn-sm btn-danger" data-act="force" data-paper="' + s.paperId
                          + '" data-name="' + Exam.escape(s.realName || '') + '">强制交卷</button>'
                        : '')
                    + '</td></tr>';
            });
            if (!html) {
                html = '<tr><td colspan="12" class="empty">暂无学生进入考试</td></tr>';
            }
            $('#boardBody').html(html);
        }

        function loadBoard() {
            return Exam.get('/teacher/monitor/board-data', { examId: examId }, { silent: true })
                .then(renderBoard);
        }

        // ---------- 操作 ----------
        $('#boardBody').on('click', 'button[data-act]', function () {
            var $btn = $(this);
            var act = $btn.data('act');
            var paperId = $btn.data('paper');

            if (act === 'log') {
                window.open(Exam.url('/teacher/monitor/log-page?paperId=' + paperId), '_blank');
            } else if (act === 'record') {
                openRecords(paperId);
            } else if (act === 'snap') {
                openSnapshots(paperId);
            } else if (act === 'bypass') {
                var current = $btn.data('bypass') === 1;
                var studentId = $btn.data('student');
                if (!Exam.confirm(current ? '确定撤销该学生的定位放行吗？' : '确定放行该学生的定位校验吗？放行后学生可重新进入考试。')) return;
                // 有试卷传 paperId；未开考（卡在定位）则传 examId + studentId
                var payload = paperId
                    ? { paperId: paperId, bypass: !current }
                    : { examId: examId, studentId: studentId, bypass: !current };
                Exam.post('/teacher/monitor/location-bypass', payload)
                    .then(function () { loadBoard(); });
            } else if (act === 'force') {
                if (!Exam.confirm('确定强制「' + $btn.data('name') + '」交卷吗？该操作不可撤销。')) return;
                Exam.post('/teacher/monitor/force-submit', { paperId: paperId }).then(function () {
                    loadBoard();
                });
            }
        });

        // ---------- 录屏 ----------
        function openRecords(paperId) {
            Exam.get('/teacher/monitor/records', { paperId: paperId }, { silent: true }).then(function (list) {
                recordChunks = list || [];
                recordIdx = 0;
                var html = '';
                $.each(recordChunks, function (_, c) {
                    html += '<tr>'
                        + '<td>#' + c.chunkIndex + '</td>'
                        + '<td class="num">' + (c.durationMs == null ? '-' : (c.durationMs / 1000).toFixed(1)) + '</td>'
                        + '<td class="num">' + fmtBytes(c.fileSize) + '</td>'
                        + '<td class="nowrap">' + Exam.formatTime(c.uploadedAt) + '</td>'
                        + '<td>' + (c.available
                            ? '<span class="tag tag-success">可播放</span>'
                            : '<span class="tag">已清除</span>') + '</td>'
                        + '<td>' + (c.available
                            ? '<a href="' + Exam.url('/teacher/monitor/record/' + c.id + '?download=true') + '">下载</a>'
                            : '-') + '</td>'
                        + '</tr>';
                });
                $('#recordBody').html(html || '<tr><td colspan="6" class="empty">暂无录屏分片</td></tr>');
                playNextChunk();
                Exam.openModal('recordModal');
            });
        }

        function playNextChunk() {
            var video = document.getElementById('recordVideo');
            while (recordIdx < recordChunks.length && !recordChunks[recordIdx].available) {
                recordIdx++;
            }
            if (recordIdx >= recordChunks.length) {
                $('#recordInfo').text('全部分片播放完毕');
                return;
            }
            var chunk = recordChunks[recordIdx];
            $('#recordInfo').text('正在播放分片 #' + chunk.chunkIndex
                + '（' + (recordIdx + 1) + ' / ' + recordChunks.length + '）');
            video.src = Exam.url('/teacher/monitor/record/' + chunk.id);
            video.onended = function () {
                recordIdx++;
                playNextChunk();
            };
            var playPromise = video.play();
            if (playPromise && playPromise.catch) {
                playPromise.catch(function () {
                    $('#recordInfo').text('点击播放按钮开始播放分片 #' + chunk.chunkIndex);
                });
            }
        }

        // ---------- 抓拍 ----------
        function openSnapshots(paperId) {
            Exam.get('/teacher/monitor/snapshots', { paperId: paperId }, { silent: true }).then(function (list) {
                var html = '';
                $.each(list || [], function (_, s) {
                    if (!s.available) return;
                    var url = Exam.url('/teacher/monitor/snapshot/' + s.id);
                    html += '<div style="text-align:center;">'
                        + '<img class="snap-thumb" data-src="' + url + '" src="' + url + '" alt="抓拍" '
                        + 'style="width:140px;height:105px;object-fit:cover;border:1px solid #e5e7eb;cursor:pointer;"/>'
                        + '<div class="text-muted" style="font-size:12px;">' + Exam.formatTime(s.capturedAt) + '</div>'
                        + '</div>';
                });
                $('#snapGrid').html(html || '<div class="empty">暂无抓拍或已按期清除</div>');
                $('#snapLarge').attr('src', '');
                $('#snapLargeWrap').hide();
                Exam.openModal('snapModal');
            });
        }

        $('#snapGrid').on('click', '.snap-thumb', function () {
            $('#snapLarge').attr('src', $(this).data('src'));
            $('#snapLargeWrap').show();
        });

        // 关闭录屏弹窗时停止播放
        $('#recordModal').on('click', '.modal-close', function () {
            var video = document.getElementById('recordVideo');
            video.pause();
            video.removeAttribute('src');
        });

        $('#btnRefresh').on('click', loadBoard);
        loadBoard();
        polling = Exam.poll(loadBoard, 10000);
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
