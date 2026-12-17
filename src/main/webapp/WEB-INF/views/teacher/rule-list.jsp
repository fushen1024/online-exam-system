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
                    <span>组卷规则</span>
                    <span class="btn-group">
                        <a class="btn btn-primary btn-sm" href="${ctx}/teacher/rule/edit">新增规则</a>
                    </span>
                </div>
                <div class="card-body">
                    <div class="alert alert-info mb-16">
                        规则定义了每个题型抽取的数量、每题分值、难度区间与知识点过滤。
                        保存时会按明细条件<b>精确统计题库可用题量</b>，题量不足将拒绝保存。
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th style="width:60px;">ID</th>
                                <th style="width:200px;">规则名称</th>
                                <th style="width:80px;" class="num">总分</th>
                                <th style="width:90px;" class="num">建议时长</th>
                                <th>题型明细</th>
                                <th style="width:90px;" class="num">引用考试</th>
                                <th style="width:150px;">创建时间</th>
                                <th class="nowrap" style="width:190px;">操作</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty rules}">
                                    <tr><td colspan="8" class="empty">暂无组卷规则，点击右上角「新增规则」开始</td></tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="r" items="${rules}">
                                        <tr>
                                            <td class="num"><c:out value="${r.id}"/></td>
                                            <td>
                                                <a href="${ctx}/teacher/rule/edit?id=<c:out value='${r.id}'/>"><c:out value="${r.name}"/></a>
                                                <c:if test="${not empty r.description}">
                                                    <div class="text-muted"><c:out value="${r.description}"/></div>
                                                </c:if>
                                            </td>
                                            <td class="num"><c:out value="${r.totalScore}"/></td>
                                            <td class="num"><c:out value="${r.suggestDuration}"/> 分钟</td>
                                            <td>
                                                <c:forEach var="it" items="${r.items}">
                                                    <span class="tag">
                                                        <c:out value="${it.typeName}"/> × <c:out value="${it.questionCount}"/> 题 × <c:out value="${it.scorePerQuestion}"/> 分
                                                    </span>
                                                </c:forEach>
                                            </td>
                                            <td class="num"><c:out value="${r.examCount}"/></td>
                                            <td class="nowrap"><c:out value="${fn:replace(r.createdAt, 'T', ' ')}"/></td>
                                            <td class="nowrap">
                                                <a class="btn btn-sm" href="${ctx}/teacher/rule/edit?id=<c:out value='${r.id}'/>">编辑</a>
                                                <button class="btn btn-sm" data-act="copy" data-id="<c:out value='${r.id}'/>">复制</button>
                                                <button class="btn btn-sm btn-danger" data-act="delete" data-id="<c:out value='${r.id}'/>"
                                                        data-exams="<c:out value='${r.examCount}'/>">删除</button>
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

            if (act === 'copy') {
                if (!Exam.confirm('确定复制该规则吗？将生成一份「副本」规则。')) return;
                Exam.post('/teacher/rule/copy', { id: id }).then(function () {
                    Exam.success('规则已复制');
                    window.location.reload();
                });
            } else if (act === 'delete') {
                var exams = parseInt($btn.data('exams'), 10) || 0;
                if (exams > 0) {
                    Exam.warn('该规则已被 ' + exams + ' 场考试引用，不可删除');
                    return;
                }
                if (!Exam.confirm('确定删除该规则吗？删除后不可恢复。')) return;
                Exam.post('/teacher/rule/delete', { id: id }).then(function () {
                    Exam.success('规则已删除');
                    window.location.reload();
                });
            }
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
