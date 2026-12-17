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
                    <span><c:out value="${empty examId ? '发起考试' : '编辑考试'}"/></span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/exam/list">返回列表</a>
                        <button class="btn btn-sm" id="btnPreview">预览样卷</button>
                        <button class="btn btn-primary btn-sm" id="btnSave">保存草稿</button>
                    </span>
                </div>
                <div class="card-body">
                    <div class="alert alert-info">
                        保存后为<b>草稿</b>状态，仅教师可见；在考试列表中点击「发布」后学生才可见并收到通知。
                        建议先「预览样卷」确认题目与分值无误再发布。
                    </div>

                    <div class="form-grid">
                        <div class="form-row">
                            <label for="f_classId">班级 <span class="text-danger">*</span></label>
                            <select id="f_classId">
                                <option value="">请选择班级</option>
                                <c:forEach var="cls" items="${classes}">
                                    <option value="<c:out value='${cls.id}'/>">
                                        <c:out value="${cls.name}"/>（<c:out value="${cls.studentCount == null ? 0 : cls.studentCount}"/> 人）
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="form-row">
                            <label for="f_ruleId">组卷规则 <span class="text-danger">*</span></label>
                            <select id="f_ruleId">
                                <option value="">请选择组卷规则</option>
                                <c:forEach var="r" items="${rules}">
                                    <option value="<c:out value='${r.id}'/>">
                                        <c:out value="${r.name}"/>（总分 <c:out value="${r.totalScore}"/>，建议 <c:out value="${r.suggestDuration}"/> 分钟）
                                    </option>
                                </c:forEach>
                            </select>
                            <div class="hint">没有合适的规则？<a href="${ctx}/teacher/rule/edit">先去创建</a></div>
                        </div>
                    </div>

                    <div class="form-row">
                        <label for="f_title">考试标题 <span class="text-danger">*</span></label>
                        <input type="text" id="f_title" maxlength="150" placeholder="如：2026 秋季学期《软件工程》期中考试"/>
                    </div>
                    <div class="form-row">
                        <label for="f_description">考试说明</label>
                        <textarea id="f_description" maxlength="500" placeholder="选填，≤500 位"></textarea>
                    </div>

                    <div class="form-grid">
                        <div class="form-row">
                            <label for="f_startTime">开始时间 <span class="text-danger">*</span></label>
                            <input type="datetime-local" id="f_startTime"/>
                        </div>
                        <div class="form-row">
                            <label for="f_endTime">结束时间 <span class="text-danger">*</span></label>
                            <input type="datetime-local" id="f_endTime"/>
                            <div class="hint">须晚于开始时间</div>
                        </div>
                        <div class="form-row">
                            <label for="f_durationMinutes">作答时长（分钟） <span class="text-danger">*</span></label>
                            <input type="number" id="f_durationMinutes" min="1" placeholder="如：90"/>
                            <div class="hint">个人截止时间 = min(进入时间 + 作答时长, 考试结束时间)</div>
                        </div>
                    </div>

                    <div class="card-header mt-16" style="border-bottom:1px solid var(--border);">
                        <span>考试地点与定位</span>
                        <button class="btn btn-sm" id="btnLocate">获取当前定位</button>
                    </div>
                    <div class="form-grid mt-8">
                        <div class="form-row">
                            <label for="f_locationName">地点名称</label>
                            <input type="text" id="f_locationName" maxlength="150" placeholder="如：教三 201"/>
                        </div>
                        <div class="form-row">
                            <label for="f_latitude">纬度</label>
                            <input type="text" id="f_latitude" placeholder="如：30.2741"/>
                        </div>
                        <div class="form-row">
                            <label for="f_longitude">经度</label>
                            <input type="text" id="f_longitude" placeholder="如：120.1551"/>
                        </div>
                        <div class="form-row">
                            <label for="f_radiusMeters">允许半径（米）</label>
                            <input type="number" id="f_radiusMeters" min="1" value="30"/>
                            <div class="hint">默认 30 米，学生进入考试时校验一次</div>
                        </div>
                    </div>
                    <div class="hint" id="locateHint">定位需在 HTTPS 环境下授权；也可手工填写经纬度。</div>

                    <div class="card-header mt-16" style="border-bottom:1px solid var(--border);">
                        <span>监考参数</span>
                    </div>
                    <div class="form-grid mt-8">
                        <div class="form-row">
                            <label for="f_maxSwitchCount">切屏次数上限</label>
                            <input type="number" id="f_maxSwitchCount" min="0" value="3"/>
                            <div class="hint">默认 3 次，达到上限强制交卷</div>
                        </div>
                        <div class="form-row">
                            <label for="f_needRecord">是否录屏</label>
                            <select id="f_needRecord">
                                <option value="1">是</option>
                                <option value="0">否</option>
                            </select>
                        </div>
                        <div class="form-row">
                            <label for="f_needCamera">是否摄像头抓拍</label>
                            <select id="f_needCamera">
                                <option value="1">是</option>
                                <option value="0">否</option>
                            </select>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- 样卷预览 -->
<div class="modal-mask" id="previewModal">
    <div class="modal modal-lg">
        <div class="modal-header">
            <span>样卷预览（抽样生成，不写库）</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <div id="previewSummary" class="alert alert-info"></div>
            <div id="previewBody"></div>
        </div>
        <div class="modal-footer">
            <button class="btn" id="btnResample">重新抽样</button>
            <button class="btn btn-primary" onclick="Exam.closeModal('previewModal')">关闭</button>
        </div>
    </div>
</div>

<script>
    $(function () {
        var examId = '<c:out value="${examId}"/>';

        function toFormTime(value) {
            if (!value) return '';
            // 'yyyy-MM-dd HH:mm:ss' → 'yyyy-MM-ddTHH:mm'
            return String(value).replace(' ', 'T').substring(0, 16);
        }

        function collect() {
            var data = {
                id: examId ? parseInt(examId, 10) : null,
                classId: $('#f_classId').val() ? parseInt($('#f_classId').val(), 10) : null,
                ruleId: $('#f_ruleId').val() ? parseInt($('#f_ruleId').val(), 10) : null,
                title: $.trim($('#f_title').val()),
                description: $.trim($('#f_description').val()),
                startTime: $('#f_startTime').val(),
                endTime: $('#f_endTime').val(),
                durationMinutes: $('#f_durationMinutes').val() === ''
                    ? null : parseInt($('#f_durationMinutes').val(), 10),
                locationName: $.trim($('#f_locationName').val()),
                latitude: $('#f_latitude').val() === '' ? null : parseFloat($('#f_latitude').val()),
                longitude: $('#f_longitude').val() === '' ? null : parseFloat($('#f_longitude').val()),
                radiusMeters: $('#f_radiusMeters').val() === ''
                    ? null : parseInt($('#f_radiusMeters').val(), 10),
                maxSwitchCount: $('#f_maxSwitchCount').val() === ''
                    ? null : parseInt($('#f_maxSwitchCount').val(), 10),
                needRecord: parseInt($('#f_needRecord').val(), 10),
                needCamera: parseInt($('#f_needCamera').val(), 10)
            };
            // 空值不提交，避免绑定歧义
            var cleaned = {};
            $.each(data, function (k, v) {
                if (v !== null && v !== undefined && v !== '') {
                    cleaned[k] = v;
                }
            });
            return cleaned;
        }

        function loadExam() {
            if (!examId) return;
            Exam.get('/teacher/exam/info', { id: examId }).then(function (e) {
                $('#f_classId').val(e.classId);
                $('#f_ruleId').val(e.ruleId);
                $('#f_title').val(e.title || '');
                $('#f_description').val(e.description || '');
                $('#f_startTime').val(toFormTime(e.startTime));
                $('#f_endTime').val(toFormTime(e.endTime));
                $('#f_durationMinutes').val(e.durationMinutes);
                $('#f_locationName').val(e.locationName || '');
                $('#f_latitude').val(e.latitude == null ? '' : e.latitude);
                $('#f_longitude').val(e.longitude == null ? '' : e.longitude);
                $('#f_radiusMeters').val(e.radiusMeters == null ? 30 : e.radiusMeters);
                $('#f_maxSwitchCount').val(e.maxSwitchCount == null ? 3 : e.maxSwitchCount);
                $('#f_needRecord').val(e.needRecord == null ? '1' : String(e.needRecord));
                $('#f_needCamera').val(e.needCamera == null ? '1' : String(e.needCamera));
            });
        }

        // ================= 定位 =================

        $('#btnLocate').on('click', function () {
            if (!navigator.geolocation) {
                Exam.warn('当前浏览器不支持定位，请手工填写经纬度');
                return;
            }
            $('#locateHint').text('正在获取定位…');
            navigator.geolocation.getCurrentPosition(function (pos) {
                $('#f_latitude').val(pos.coords.latitude.toFixed(7));
                $('#f_longitude').val(pos.coords.longitude.toFixed(7));
                $('#locateHint').text('定位成功，精度约 ' + Math.round(pos.coords.accuracy) + ' 米');
                Exam.success('定位已获取');
            }, function (err) {
                $('#locateHint').text('定位失败：' + (err && err.message ? err.message : '未授权') + '，可手工填写经纬度');
                Exam.warn('定位获取失败，请检查浏览器授权或手工填写');
            }, { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 });
        });

        // ================= 保存 =================

        $('#btnSave').on('click', function () {
            var data = collect();
            if (!data.classId) { Exam.warn('请选择班级'); return; }
            if (!data.ruleId) { Exam.warn('请选择组卷规则'); return; }
            if (!data.title) { Exam.warn('请填写考试标题'); return; }
            if (!data.startTime || !data.endTime) { Exam.warn('请填写开始时间与结束时间'); return; }

            $('#btnSave').prop('disabled', true);
            Exam.post('/teacher/exam/save', data).then(function (e) {
                Exam.success(examId ? '考试已保存' : '考试已创建（草稿）');
                window.location.href = Exam.url('/teacher/exam/detail?id=' + e.id);
            }).always(function () {
                $('#btnSave').prop('disabled', false);
            });
        });

        // ================= 样卷预览 =================

        function renderOptions(optionsSnapshot) {
            if (!optionsSnapshot) return '';
            var options;
            try {
                options = JSON.parse(optionsSnapshot);
            } catch (e) {
                return '';
            }
            if (!options || !options.length) return '';
            var html = '<ul style="margin:6px 0 0 18px;">';
            $.each(options, function (_, o) {
                html += '<li>' + Exam.escape(o.label) + '. ' + Exam.escape(o.content) + '</li>';
            });
            return html + '</ul>';
        }

        function loadPreview() {
            var ruleId = $('#f_ruleId').val();
            var params = { ruleId: ruleId };
            if (!ruleId) {
                Exam.warn('请先选择组卷规则');
                return;
            }
            Exam.get('/teacher/exam/preview', params).then(function (p) {
                $('#previewSummary').html('规则：' + Exam.escape(p.ruleName || '')
                    + '，题目数：' + (p.questionCount || 0)
                    + '，总分：' + (p.totalScore == null ? '-' : p.totalScore)
                    + '。每次抽样结果不同，仅供检查题目与分值。');
                var html = '';
                $.each(p.questions || [], function (_, q) {
                    html += '<div class="card" style="margin-bottom:10px;">'
                        + '<div class="card-body">'
                        + '<div><span class="tag tag-primary">' + Exam.escape(q.typeName) + '</span> '
                        + '<span class="text-muted">第 ' + q.sortOrder + ' 题 · ' + (q.score == null ? '-' : q.score) + ' 分</span></div>'
                        + '<div class="mt-8">' + Exam.escape(q.stemSnapshot || '') + '</div>'
                        + renderOptions(q.optionsSnapshot)
                        + '<div class="mt-8 text-muted">参考答案：'
                        + Exam.escape(q.answerSnapshot || q.referenceSnapshot || '—') + '</div>'
                        + '</div></div>';
                });
                if (!html) {
                    html = '<div class="empty">未能生成样卷</div>';
                }
                $('#previewBody').html(html);
                Exam.openModal('previewModal');
            });
        }

        $('#btnPreview').on('click', loadPreview);
        $('#btnResample').on('click', loadPreview);

        loadExam();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
