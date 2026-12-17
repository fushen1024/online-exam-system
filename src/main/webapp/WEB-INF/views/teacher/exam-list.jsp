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
                    <span>考试管理</span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/rule/list">组卷规则</a>
                        <a class="btn btn-primary btn-sm" href="${ctx}/teacher/exam/create">发起考试</a>
                    </span>
                </div>
                <div class="card-body">
                    <div class="form-inline mb-16">
                        <a class="btn btn-sm ${empty status ? 'btn-primary' : ''}"
                           href="${ctx}/teacher/exam/list">全部</a>
                        <a class="btn btn-sm ${status == 'DRAFT' ? 'btn-primary' : ''}"
                           href="${ctx}/teacher/exam/list?status=DRAFT">草稿</a>
                        <a class="btn btn-sm ${status == 'PUBLISHED' ? 'btn-primary' : ''}"
                           href="${ctx}/teacher/exam/list?status=PUBLISHED">已发布</a>
                        <a class="btn btn-sm ${status == 'ONGOING' ? 'btn-primary' : ''}"
                           href="${ctx}/teacher/exam/list?status=ONGOING">进行中</a>
                        <a class="btn btn-sm ${status == 'ENDED' ? 'btn-primary' : ''}"
                           href="${ctx}/teacher/exam/list?status=ENDED">已结束</a>
                        <a class="btn btn-sm ${status == 'GRADING' ? 'btn-primary' : ''}"
                           href="${ctx}/teacher/exam/list?status=GRADING">批改中</a>
                        <a class="btn btn-sm ${status == 'GRADED' ? 'btn-primary' : ''}"
                           href="${ctx}/teacher/exam/list?status=GRADED">批改完成</a>
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th style="width:60px;">ID</th>
                                <th style="width:220px;">考试标题</th>
                                <th style="width:150px;">班级</th>
                                <th style="width:150px;">组卷规则</th>
                                <th style="width:150px;">开始时间</th>
                                <th style="width:150px;">结束时间</th>
                                <th class="num" style="width:80px;">时长</th>
                                <th class="num" style="width:90px;">已交/人数</th>
                                <th style="width:90px;">状态</th>
                                <th class="nowrap" style="width:230px;">操作</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty exams}">
                                    <tr><td colspan="10" class="empty">暂无考试，点击右上角「发起考试」开始</td></tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="e" items="${exams}">
                                        <tr>
                                            <td class="num"><c:out value="${e.id}"/></td>
                                            <td>
                                                <a href="${ctx}/teacher/exam/detail?id=<c:out value='${e.id}'/>"><c:out value="${e.title}"/></a>
                                            </td>
                                            <td><c:out value="${e.className}"/></td>
                                            <td><c:out value="${e.ruleName}"/></td>
                                            <td class="nowrap"><c:out value="${fn:replace(e.startTime, 'T', ' ')}"/></td>
                                            <td class="nowrap"><c:out value="${fn:replace(e.endTime, 'T', ' ')}"/></td>
                                            <td class="num"><c:out value="${e.durationMinutes}"/> 分钟</td>
                                            <td class="num">
                                                <c:out value="${e.submittedCount == null ? 0 : e.submittedCount}"/>
                                                /
                                                <c:out value="${e.studentCount == null ? 0 : e.studentCount}"/>
                                            </td>
                                            <td>
                                                <c:choose>
                                                    <c:when test="${e.status == 'DRAFT'}"><span class="tag">草稿</span></c:when>
                                                    <c:when test="${e.status == 'PUBLISHED'}"><span class="tag tag-primary">已发布</span></c:when>
                                                    <c:when test="${e.status == 'ONGOING'}"><span class="tag tag-warning">进行中</span></c:when>
                                                    <c:when test="${e.status == 'ENDED'}"><span class="tag">已结束</span></c:when>
                                                    <c:when test="${e.status == 'GRADING'}"><span class="tag tag-warning">批改中</span></c:when>
                                                    <c:otherwise><span class="tag tag-success"><c:out value="${e.statusLabel}"/></span></c:otherwise>
                                                </c:choose>
                                            </td>
                                            <td class="nowrap">
                                                <a class="btn btn-sm" href="${ctx}/teacher/exam/detail?id=<c:out value='${e.id}'/>">详情</a>
                                                <c:if test="${e.editable}">
                                                    <a class="btn btn-sm" href="${ctx}/teacher/exam/create?id=<c:out value='${e.id}'/>">编辑</a>
                                                    <button class="btn btn-sm btn-primary" data-act="publish" data-id="<c:out value='${e.id}'/>">发布</button>
                                                </c:if>
                                                <c:if test="${e.withdrawable}">
                                                    <button class="btn btn-sm" data-act="withdraw" data-id="<c:out value='${e.id}'/>">撤回</button>
                                                </c:if>
                                                <c:if test="${e.endable}">
                                                    <button class="btn btn-sm btn-danger" data-act="end" data-id="<c:out value='${e.id}'/>">提前结束</button>
                                                </c:if>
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
        </div>
    </div>
</div>

<script>
    $(function () {
        $('button[data-act]').on('click', function () {
            var $btn = $(this);
            var act = $btn.data('act');
            var id = $btn.data('id');

            if (act === 'publish') {
                if (!Exam.confirm('发布后将向班级全体学生推送考试通知，确定发布吗？')) return;
                Exam.post('/teacher/exam/publish', { id: id }).then(function (d) {
                    Exam.success((d && d.message) || '考试已发布');
                    window.location.reload();
                });
            } else if (act === 'withdraw') {
                if (!Exam.confirm('撤回后学生将看不到该考试，确定撤回吗？')) return;
                Exam.post('/teacher/exam/withdraw', { id: id }).then(function () {
                    Exam.success('考试已撤回为草稿');
                    window.location.reload();
                });
            } else if (act === 'end') {
                if (!Exam.confirm('提前结束后学生将无法继续作答，确定结束吗？')) return;
                Exam.post('/teacher/exam/end', { id: id }).then(function () {
                    Exam.success('考试已提前结束');
                    window.location.reload();
                });
            }
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
