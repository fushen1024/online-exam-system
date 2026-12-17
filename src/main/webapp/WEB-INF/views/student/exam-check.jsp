<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="locationWaived" value="${info.locationReady and info.locationBypass eq 1}"/>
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
                    <span>考前设备自检</span>
                    <a class="btn btn-sm" href="${ctx}/student/exam/list">返回列表</a>
                </div>
                <div class="card-body">
                    <table class="table">
                        <tbody>
                        <tr><th style="width:140px;">考试标题</th><td><c:out value="${info.title}"/></td></tr>
                        <tr><th>班级</th><td><c:out value="${info.className}"/></td></tr>
                        <tr><th>考试时间</th>
                            <td class="nowrap"><c:out value="${info.startTime}"/> ~ <c:out value="${info.endTime}"/></td>
                        </tr>
                        <tr><th>作答时长</th><td><c:out value="${info.durationMinutes}"/> 分钟</td></tr>
                        <tr><th>考试地点</th>
                            <td><c:out value="${empty info.locationName ? '—' : info.locationName}"/>
                                <c:if test="${info.locationConfigured}">（半径 <c:out value="${info.radiusMeters}"/> 米）</c:if>
                            </td>
                        </tr>
                        <tr><th>切屏上限</th><td><c:out value="${info.maxSwitchCount}"/> 次</td></tr>
                        <tr><th>监考方式</th>
                            <td>
                                <c:out value="${info.needRecord ? '屏幕录制' : '不录屏'}"/>
                                <span> / </span>
                                <c:out value="${info.needCamera ? '人脸抓拍' : '不抓拍'}"/>
                            </td>
                        </tr>
                        </tbody>
                    </table>

                    <c:choose>
                        <c:when test="${info.needRecord or info.needCamera}">
                            <div class="alert alert-warning">
                                本场启用<c:if test="${info.needRecord}">屏幕录制</c:if><c:if test="${info.needRecord and info.needCamera}">与</c:if><c:if test="${info.needCamera}">摄像头抓拍</c:if>。监考资料仅供任课教师复核，并按系统设置清理。
                            </div>
                        </c:when>
                        <c:otherwise><div class="alert alert-info">本场不需要录屏或摄像头授权，作答时仍须保持全屏。</div></c:otherwise>
                    </c:choose>
                </div>
            </div>

            <%-- ================= 设备能力自检 ================= --%>
            <div class="card">
                <div class="card-header">
                    <span>第一步 · 设备能力自检</span>
                    <button class="btn btn-sm" id="btnRecheck"><c:out value="${info.needRecord or info.needCamera ? '开始检测' : '重新检测'}"/></button>
                </div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th style="width:160px;">检查项</th>
                                <th style="width:100px;">结果</th>
                                <th>说明 / 修复指引</th>
                            </tr>
                            </thead>
                            <tbody id="checkBody">
                            <tr><td colspan="3" class="empty"><c:out value="${info.needRecord or info.needCamera ? '请点击「开始检测」并按提示授权' : '正在检测，请稍候…'}"/></td></tr>
                            </tbody>
                        </table>
                    </div>
                    <div class="alert alert-danger hidden" id="checkFailed"></div>
                </div>
            </div>

            <%-- ================= 定位校验 ================= --%>
            <div class="card">
                <div class="card-header">
                    <span>第二步 · 定位校验</span>
                    <c:if test="${info.locationConfigured and not locationWaived}"><button class="btn btn-sm" id="btnRelocate">重新定位</button></c:if>
                </div>
                <div class="card-body">
                    <c:choose>
                        <c:when test="${!info.locationConfigured}">
                            <div class="alert alert-info">本场考试未设置考试地点，无需定位校验。</div>
                        </c:when>
                        <c:when test="${locationWaived}">
                            <div class="alert alert-success" role="status">教师已放行，无需定位。</div>
                        </c:when>
                        <c:otherwise>
                            <div id="locationStatus" class="alert alert-info" role="status">
                                <c:choose>
                                    <c:when test="${info.locationReady}">
                                        定位校验已通过
                                        <c:if test="${info.locationDistance != null}">
                                            （距离 <c:out value="${info.locationDistance}"/> 米，
                                            精度 <c:out value="${info.locationAccuracy}"/> 米）
                                        </c:if>
                                    </c:when>
                                    <c:otherwise>尚未完成定位校验，请点击「开始定位」</c:otherwise>
                                </c:choose>
                            </div>
                            <button class="btn btn-primary" id="btnLocate">开始定位</button>
                            <span class="text-muted">将连续采样 3 次，取精度最优的一次上报，由服务端判定是否在范围内。</span>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

            <%-- ================= 开始考试 ================= --%>
            <div class="card">
                <div class="card-header"><span>第三步 · 开始考试</span></div>
                <div class="card-body">
                    <label style="display:block;margin-bottom:12px;">
                        <input type="checkbox" id="chkAgree"/>
                        我已知悉本场监考要求：全程保持全屏并记录切屏次数<c:if test="${info.needRecord}">，启用屏幕录制</c:if><c:if test="${info.needCamera}">，启用摄像头抓拍</c:if>。
                    </label>
                    <button class="btn btn-lg btn-primary" id="btnStart" disabled>开始考试</button>
                    <span class="text-muted" id="startHint" role="status"><c:out value="${info.locationConfigured and not locationWaived ? '完成自检、定位并勾选同意后方可开始' : '完成自检并勾选同意后方可开始'}"/></span>
                </div>
            </div>

        </div>
    </div>
</div>

<script src="${ctx}/static/js/location-check.js"></script>
<script src="${ctx}/static/js/exam-guard.js"></script>
<script>
    $(function () {
        var examId = '<c:out value="${info.examId}"/>';
        var needRecord = ${info.needRecord ? 'true' : 'false'};
        var needCamera = ${info.needCamera ? 'true' : 'false'};
        var locationConfigured = ${info.locationConfigured ? 'true' : 'false'};
        var locationWaived = ${locationWaived ? 'true' : 'false'};
        var locationReady = ${info.locationReady ? 'true' : 'false'};
        var alreadySubmitted = ${info.alreadySubmitted ? 'true' : 'false'};
        var paperId = '<c:out value="${info.paperId}"/>';

        if (alreadySubmitted && paperId) {
            window.location.href = Exam.url('/student/exam/result?paperId=' + paperId);
            return;
        }

        var checkPassed = false;
        var checking = false;
        var locating = false;
        var starting = false;

        function refreshStartButton() {
            var ok = !checking && !locating && !starting && checkPassed && (!locationConfigured || locationReady) && $('#chkAgree').is(':checked');
            $('#btnStart').prop('disabled', !ok);
            $('#startHint').text(ok ? '' : (locationConfigured && !locationWaived ? '完成自检、定位并勾选同意后方可开始' : '完成自检并勾选同意后方可开始'));
        }

        // ---------- 设备自检 ----------
        function renderChecks(items) {
            var html = '';
            $.each(items, function (_, item) {
                html += '<tr>'
                    + '<td>' + Exam.escape(item.name) + '</td>'
                    + '<td>' + (item.passed
                        ? '<span class="tag tag-success">通过</span>'
                        : '<span class="tag tag-danger">未通过</span>') + '</td>'
                    + '<td>' + Exam.escape(item.passed ? (item.detail || '正常') : (item.fix || '请检查该项')) + '</td>'
                    + '</tr>';
            });
            $('#checkBody').html(html || '<tr><td colspan="3" class="empty">未获取到检测结果</td></tr>');
        }

        function runCheck() {
            if (checking || starting) return;
            checking = true;
            checkPassed = false;
            refreshStartButton();
            $('#checkFailed').addClass('hidden').text('');
            $('#btnRecheck').prop('disabled', true);
            $('#checkBody').html('<tr><td colspan="3" class="empty">正在检测，请稍候…</td></tr>');
            ExamGuard.runSelfCheck({ needRecord: needRecord, needCamera: needCamera, locationConfigured: locationConfigured })
                .then(function (res) {
                    renderChecks(res.items);
                    checkPassed = res.passed;
                    if (res.passed) {
                        $('#checkFailed').addClass('hidden').text('');
                    } else {
                        $('#checkFailed').removeClass('hidden')
                            .text('存在未通过项，禁止进入考试。请按修复指引处理后点击「重新检测」。');
                    }
                })
                .catch(function () {
                    $('#checkBody').empty();
                    $('#checkFailed').removeClass('hidden').text('设备检测未完成，请检查浏览器权限后重新检测。');
                })
                .finally(function () {
                    checking = false;
                    $('#btnRecheck').prop('disabled', false).text('重新检测');
                    refreshStartButton();
                });
        }

        $('#btnRecheck').on('click', runCheck);

        // ---------- 定位校验 ----------
        function finishLocation() {
            locating = false;
            $('#btnLocate, #btnRelocate').prop('disabled', false);
            refreshStartButton();
        }

        function runLocation() {
            if (!locationConfigured || locationWaived || locating || starting) return;
            locating = true;
            locationReady = false;
            $('#btnLocate, #btnRelocate').prop('disabled', true);
            refreshStartButton();
            $('#locationStatus').attr('class', 'alert alert-info').text('正在获取定位（连续采样 3 次）…');
            LocationCheck.sample(function (err, pos) {
                if (err) {
                    locationReady = false;
                    $('#locationStatus').attr('class', 'alert alert-danger')
                        .text('定位失败：' + err.message + '。请允许浏览器定位权限后重试，或联系教师放行。');
                    // 已有试卷实例时，把「定位授权被拒」留痕（无试卷时服务端无从关联）
                    if (paperId) {
                        Exam.postJson('/student/proctor/event', {
                            paperId: paperId,
                            eventType: 'LOCATION_DENIED',
                            detail: JSON.stringify({ reason: err.message }),
                            clientTime: Date.now()
                        }, { silent: true });
                    }
                    finishLocation();
                    return;
                }
                Exam.post('/student/exam/location', {
                    examId: examId,
                    latitude: pos.latitude,
                    longitude: pos.longitude,
                    accuracy: pos.accuracy
                }, { silent: true }).then(function (d) {
                    locationReady = !!(d && d.passed);
                    var text = (d && d.message) || '';
                    if (d && d.distance != null) {
                        text += '（距离 ' + d.distance + ' 米，允许半径 ' + d.radius + ' 米，精度 ' + d.accuracy + ' 米）';
                    }
                    $('#locationStatus')
                        .attr('class', 'alert ' + (locationReady ? 'alert-success' : 'alert-danger'))
                        .text(text);
                    finishLocation();
                }).fail(function (res) {
                    locationReady = false;
                    $('#locationStatus').attr('class', 'alert alert-danger')
                        .text((res && res.message) || '定位校验请求失败，请重试');
                    finishLocation();
                });
            });
        }

        $('#btnLocate').on('click', runLocation);
        $('#btnRelocate').on('click', runLocation);

        // ---------- 开始考试 ----------
        $('#chkAgree').on('change', refreshStartButton);

        $('#btnStart').on('click', function () {
            if (starting || checking || locating || !checkPassed ||
                    (locationConfigured && !locationReady) || !$('#chkAgree').is(':checked')) return;
            starting = true;
            refreshStartButton();
            // 必须在用户手势回调中申请全屏
            ExamGuard.enterFullscreen();
            Exam.post('/student/exam/start', { examId: examId }, { silent: true }).then(function (d) {
                if (d && d.finished) {
                    // 已交卷或已超时被强制交卷 → 结果页
                    window.location.href = Exam.url('/student/exam/result?paperId=' + d.paperId);
                    return;
                }
                // 交由作答页接管全屏、录屏、摄像头、水印
                sessionStorage.setItem('exam_start_' + d.paperId, JSON.stringify(d));
                window.location.href = Exam.url('/student/exam/paper-page?paperId=' + d.paperId);
            }).fail(function (res) {
                starting = false;
                refreshStartButton();
                Exam.error((res && res.message) || '开始考试失败');
                if (document.fullscreenElement && document.exitFullscreen) {
                    document.exitFullscreen();
                }
            });
        });

        // Media permission must be requested inside the user's click.
        if (!needRecord && !needCamera) runCheck();
        refreshStartButton();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
