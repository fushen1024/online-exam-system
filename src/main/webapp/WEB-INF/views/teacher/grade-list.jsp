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
                    <span>选择考试</span>
                </div>
                <div class="card-body">
                    <div class="form-inline">
                        <select id="examSelect" style="width:360px;">
                            <option value="">-- 请选择考试 --</option>
                            <c:forEach var="e" items="${exams}">
                                <option value="${e.id}" ${e.id == examId ? 'selected' : ''}>
                                    <c:out value="${e.title}"/>（<c:out value="${e.className}"/>）
                                </option>
                            </c:forEach>
                        </select>
                        <button class="btn btn-primary" id="btnGo">查询成绩</button>
                        <span class="text-muted">仅显示已交卷学生的成绩</span>
                    </div>
                </div>
            </div>

            <c:if test="${not empty llmAvailable and not llmAvailable}">
                <div class="alert alert-warning">
                    未配置大模型服务：一键批改不可用，请联系管理员在「大模型配置」中启用。
                </div>
            </c:if>

            <c:if test="${examId != null}">
                <div class="card">
                    <div class="card-header">
                        <span>成绩列表 — <c:out value="${exam.title}"/></span>
                        <span class="btn-group">
                            <button class="btn btn-sm btn-primary" id="btnBatch"
                                    <c:if test="${empty llmAvailable or not llmAvailable}">disabled</c:if>>一键批改主观题</button>
                            <a class="btn btn-sm" href="${ctx}/teacher/grade/stat-page?examId=${examId}">成绩统计</a>
                            <a class="btn btn-sm" href="${ctx}/teacher/grade/export?examId=${examId}">导出 Excel</a>
                            <button class="btn btn-sm btn-danger" id="btnPublish">发布成绩</button>
                        </span>
                    </div>
                    <div class="card-body">
                        <c:if test="${exam.gradePublished == 1}">
                            <div class="alert alert-success">
                                成绩已发布（<c:out value="${fn:replace(exam.gradePublishedAt, 'T', ' ')}"/>）。
                                发布后仍可改分，修改后需重新发布并再次通知学生。
                            </div>
                        </c:if>

                        <div class="table-wrap">
                            <table class="table">
                                <thead>
                                <tr>
                                    <th style="width:40px;"><input type="checkbox" id="chkAll"/></th>
                                    <th style="width:120px;">学号</th>
                                    <th style="width:120px;">姓名</th>
                                    <th class="num" style="width:90px;">客观分</th>
                                    <th class="num" style="width:90px;">主观分</th>
                                    <th class="num" style="width:90px;">总分</th>
                                    <th class="num" style="width:90px;">满分</th>
                                    <th class="num" style="width:90px;">切屏次数</th>
                                    <th style="width:130px;">批改状态</th>
                                    <th style="width:150px;">交卷时间</th>
                                    <th class="nowrap" style="width:100px;">操作</th>
                                </tr>
                                </thead>
                                <tbody>
                                <c:choose>
                                    <c:when test="${empty rows}">
                                        <tr><td colspan="11" class="empty">暂无已交卷的学生成绩</td></tr>
                                    </c:when>
                                    <c:otherwise>
                                        <c:forEach var="r" items="${rows}">
                                            <tr>
                                                <td><input type="checkbox" class="chk-paper" value="${r.paperId}"/></td>
                                                <td class="mono"><c:out value="${r.studentNo}"/></td>
                                                <td><c:out value="${r.realName}"/></td>
                                                <td class="num"><c:out value="${r.objectiveScore}"/></td>
                                                <td class="num"><c:out value="${r.subjectiveScore}"/></td>
                                                <td class="num text-bold"><c:out value="${r.totalScore}"/></td>
                                                <td class="num"><c:out value="${r.fullScore}"/></td>
                                                <td class="num"><c:out value="${r.switchCount}"/></td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${r.llmStatus == 'PARTIAL_FAILED'}">
                                                            <span class="tag tag-danger">待人工批改</span>
                                                        </c:when>
                                                        <c:when test="${r.needManualGrade}">
                                                            <span class="tag tag-warning">待批改 <c:out value="${r.ungradedCount}"/> 题</span>
                                                        </c:when>
                                                        <c:when test="${r.llmStatus == 'DONE'}">
                                                            <span class="tag tag-success">已批改</span>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <span class="tag">无主观题</span>
                                                        </c:otherwise>
                                                    </c:choose>
                                                    <c:if test="${r.teacherReviewed == 1}">
                                                        <span class="tag tag-primary">已复核</span>
                                                    </c:if>
                                                </td>
                                                <td class="nowrap"><c:out value="${fn:replace(r.submittedAt, 'T', ' ')}"/></td>
                                                <td class="nowrap">
                                                    <a class="btn btn-sm btn-primary"
                                                       href="${ctx}/teacher/grade/detail?paperId=${r.paperId}">复核</a>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </c:otherwise>
                                </c:choose>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </c:if>

        </div>
    </div>
</div>

<!-- 批量批改结果 -->
<div class="modal-mask" id="batchModal">
    <div class="modal modal-lg">
        <div class="modal-header">
            <span>批量批改结果</span>
            <button class="modal-close" type="button" onclick="Exam.closeModal('batchModal')">&times;</button>
        </div>
        <div class="modal-body">
            <div id="batchSummary"></div>
            <div class="table-wrap mt-12">
                <table class="table">
                    <thead>
                    <tr>
                        <th style="width:120px;">题目 ID</th>
                        <th style="width:140px;">学号</th>
                        <th>失败原因</th>
                    </tr>
                    </thead>
                    <tbody id="batchFailedBody"></tbody>
                </table>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" onclick="Exam.closeModal('batchModal')">关闭</button>
        </div>
    </div>
</div>

<script>
    $(function () {
        var examId = '<c:out value="${examId}"/>';

        $('#btnGo').on('click', function () {
            var id = $('#examSelect').val();
            if (!id) {
                Exam.warn('请先选择考试');
                return;
            }
            window.location.href = Exam.url('/teacher/grade/list?examId=' + id);
        });

        $('#chkAll').on('change', function () {
            $('.chk-paper').prop('checked', $(this).is(':checked'));
        });

        // 一键批改
        $('#btnBatch').on('click', function () {
            var ids = [];
            $('.chk-paper:checked').each(function () { ids.push($(this).val()); });
            var tip = ids.length > 0
                ? '将批改所选 ' + ids.length + ' 份试卷中未复核的主观题，确定继续吗？'
                : '将批改全班未复核的主观题，确定继续吗？';
            if (!Exam.confirm(tip)) return;

            var $btn = $(this);
            $btn.prop('disabled', true).text('批改中…');
            var payload = { examId: examId };
            // 不指定试卷时传空，后端按全班处理
            if (ids.length > 0) {
                payload.paperIds = ids.join(',');
            }
            Exam.post('/teacher/grade/llm-batch', payload, { timeout: 600000 })
                .then(function (d) {
                    renderBatchResult(d);
                    Exam.openModal('batchModal');
                })
                .always(function () {
                    $btn.prop('disabled', false).text('一键批改主观题');
                });
        });

        function renderBatchResult(d) {
            if (!d) return;
            var usage = d.tokenUsage || { prompt: 0, completion: 0, total: 0 };
            var html = '<div class="stat-grid">'
                + statCard('批改题目', d.total)
                + statCard('成功', d.success)
                + statCard('失败', d.failed)
                + statCard('跳过', d.skipped || 0)
                + statCard('模型', Exam.escape(d.model || ''))
                + statCard('Token 消耗', usage.total)
                + '</div>';
            $('#batchSummary').html(html);

            var rows = '';
            if (d.failedList && d.failedList.length) {
                $.each(d.failedList, function (_, item) {
                    rows += '<tr><td class="num">' + Exam.escape(item.paperQuestionId) + '</td>'
                        + '<td class="mono">' + Exam.escape(item.studentNo || '') + '</td>'
                        + '<td>' + Exam.escape(item.reason || '') + '</td></tr>';
                });
            } else {
                rows = '<tr><td colspan="3" class="empty">没有失败项</td></tr>';
            }
            $('#batchFailedBody').html(rows);
        }

        function statCard(label, value) {
            return '<div class="stat-card"><div class="label">' + Exam.escape(label) + '</div>'
                + '<div class="value">' + Exam.escape(value) + '</div></div>';
        }

        // 发布成绩
        $('#btnPublish').on('click', function () {
            var $button = $(this);
            if ($button.prop('disabled')) return;
            if (!Exam.confirm('发布后将向班级全体学生推送成绩通知，确定发布吗？')) return;
            $button.prop('disabled', true);
            Exam.post('/teacher/grade/publish', { examId: examId }).then(function (d) {
                Exam.success((d && d.message) || '成绩已发布');
                setTimeout(function () { window.location.reload(); }, 800);
            }, function () {
                // Exam.post reports the actual failure; restore the ability to retry.
                $button.prop('disabled', false);
            });
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
