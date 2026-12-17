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
                    <span>考试详情</span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/exam/list">返回列表</a>
                        <button class="btn btn-sm" id="btnPreview">预览样卷</button>
                        <c:if test="${exam.editable}">
                            <a class="btn btn-sm" href="${ctx}/teacher/exam/create?id=<c:out value='${exam.id}'/>">编辑</a>
                            <button class="btn btn-sm btn-primary" id="btnPublish">发布</button>
                        </c:if>
                        <c:if test="${exam.withdrawable}">
                            <button class="btn btn-sm" id="btnWithdraw">撤回</button>
                        </c:if>
                        <c:if test="${exam.endable}">
                            <button class="btn btn-sm btn-danger" id="btnEnd">提前结束</button>
                        </c:if>
                    </span>
                </div>
                <div class="card-body">
                    <div class="stat-grid">
                        <div class="stat-card">
                            <div class="label">状态</div>
                            <div class="value" style="font-size:20px;"><c:out value="${exam.statusLabel}"/></div>
                            <div class="sub">成绩<c:out value="${exam.gradePublished == 1 ? '已发布' : '未发布'}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">已交卷 / 班级人数</div>
                            <div class="value">
                                <c:out value="${exam.submittedCount == null ? 0 : exam.submittedCount}"/>
                                /
                                <c:out value="${exam.studentCount == null ? 0 : exam.studentCount}"/>
                            </div>
                        </div>
                        <div class="stat-card">
                            <div class="label">规则总分</div>
                            <div class="value"><c:out value="${exam.totalScore == null ? '-' : exam.totalScore}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">作答时长</div>
                            <div class="value"><c:out value="${exam.durationMinutes}"/> 分钟</div>
                        </div>
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <tbody>
                            <tr>
                                <th style="width:140px;">考试标题</th>
                                <td><c:out value="${exam.title}"/></td>
                            </tr>
                            <tr>
                                <th>考试说明</th>
                                <td><c:out value="${empty exam.description ? '—' : exam.description}"/></td>
                            </tr>
                            <tr>
                                <th>班级</th>
                                <td><c:out value="${exam.className}"/></td>
                            </tr>
                            <tr>
                                <th>组卷规则</th>
                                <td><c:out value="${exam.ruleName}"/></td>
                            </tr>
                            <tr>
                                <th>开始时间</th>
                                <td><c:out value="${fn:replace(exam.startTime, 'T', ' ')}"/></td>
                            </tr>
                            <tr>
                                <th>结束时间</th>
                                <td><c:out value="${fn:replace(exam.endTime, 'T', ' ')}"/></td>
                            </tr>
                            <tr>
                                <th>考试地点</th>
                                <td><c:out value="${empty exam.locationName ? '—' : exam.locationName}"/></td>
                            </tr>
                            <tr>
                                <th>教师定位</th>
                                <td>
                                    <c:choose>
                                        <c:when test="${exam.latitude != null && exam.longitude != null}">
                                            <c:out value="${exam.latitude}"/>, <c:out value="${exam.longitude}"/>
                                            （半径 <c:out value="${exam.radiusMeters}"/> 米）
                                        </c:when>
                                        <c:otherwise>—</c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                            <tr>
                                <th>切屏次数上限</th>
                                <td><c:out value="${exam.maxSwitchCount}"/> 次</td>
                            </tr>
                            <tr>
                                <th>录屏</th>
                                <td><c:out value="${exam.needRecord == 1 ? '开启' : '关闭'}"/></td>
                            </tr>
                            <tr>
                                <th>摄像头抓拍</th>
                                <td><c:out value="${exam.needCamera == 1 ? '开启' : '关闭'}"/></td>
                            </tr>
                            <tr>
                                <th>创建时间</th>
                                <td><c:out value="${fn:replace(exam.createdAt, 'T', ' ')}"/></td>
                            </tr>
                            </tbody>
                        </table>
                    </div>

                    <div class="alert alert-info mt-16">
                        状态流转：草稿 → 已发布 → 进行中 → 已结束 → 批改中 → 批改完成。
                        到达开始时间后由定时任务自动置为「进行中」，到达结束时间自动置为「已结束」。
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
        var examId = '<c:out value="${exam.id}"/>';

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
            Exam.get('/teacher/exam/preview', { examId: examId }).then(function (p) {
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

        $('#btnPublish').on('click', function () {
            if (!Exam.confirm('发布后将向班级全体学生推送考试通知，确定发布吗？')) return;
            Exam.post('/teacher/exam/publish', { id: examId }).then(function (d) {
                Exam.success((d && d.message) || '考试已发布');
                window.location.reload();
            });
        });

        $('#btnWithdraw').on('click', function () {
            if (!Exam.confirm('撤回后学生将看不到该考试，确定撤回吗？')) return;
            Exam.post('/teacher/exam/withdraw', { id: examId }).then(function () {
                Exam.success('考试已撤回为草稿');
                window.location.reload();
            });
        });

        $('#btnEnd').on('click', function () {
            if (!Exam.confirm('提前结束后学生将无法继续作答，确定结束吗？')) return;
            Exam.post('/teacher/exam/end', { id: examId }).then(function () {
                Exam.success('考试已提前结束');
                window.location.reload();
            });
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
