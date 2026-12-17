<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><%@ include file="/WEB-INF/views/common/head.jsp" %>
    <style>
        .pre { white-space: pre-wrap; word-break: break-word; }
    </style>
</head>
<body>
<div class="layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jsp" %>
    <div class="main">
        <%@ include file="/WEB-INF/views/common/topbar.jsp" %>
        <div class="content">

            <c:choose>
                <c:when test="${not available}">
                    <div class="card">
                        <div class="card-header">成绩详情</div>
                        <div class="card-body">
                            <div class="alert alert-warning"><c:out value="${message}"/></div>
                            <a class="btn" href="${ctx}/student/grade/list">返回我的成绩</a>
                        </div>
                    </div>
                </c:when>

                <c:otherwise>
                    <div class="card">
                        <div class="card-header">
                            <span><c:out value="${detail.examTitle}"/></span>
                            <a class="btn btn-sm" href="${ctx}/student/grade/list">返回我的成绩</a>
                        </div>
                        <div class="card-body">
                            <div class="stat-grid">
                                <div class="stat-card">
                                    <div class="label">总分</div>
                                    <div class="value"><c:out value="${detail.totalScore}"/> / <c:out value="${detail.fullScore}"/></div>
                                </div>
                                <div class="stat-card">
                                    <div class="label">客观题得分</div>
                                    <div class="value"><c:out value="${detail.objectiveScore}"/></div>
                                </div>
                                <div class="stat-card">
                                    <div class="label">主观题得分</div>
                                    <div class="value"><c:out value="${detail.subjectiveScore}"/></div>
                                </div>
                                <div class="stat-card">
                                    <div class="label">交卷时间</div>
                                    <div class="value" style="font-size:16px;">
                                        <c:out value="${fn:replace(detail.submittedAt, 'T', ' ')}"/>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>

                    <c:forEach var="q" items="${detail.questions}">
                        <div class="card">
                            <div class="card-header">
                                <span>
                                    第 <c:out value="${q.sortOrder}"/> 题 · <c:out value="${q.typeName}"/>
                                    （满分 <c:out value="${q.score}"/>）
                                </span>
                                <span>
                                    <c:choose>
                                        <c:when test="${q.gotScore == null}">
                                            <span class="tag tag-warning">待批改</span>
                                        </c:when>
                                        <c:when test="${q.subjective}">
                                            <c:choose>
                                                <c:when test="${q.gotScore >= q.score}">
                                                    <span class="tag tag-success">满分</span>
                                                </c:when>
                                                <c:when test="${q.gotScore <= 0}">
                                                    <span class="tag tag-danger">错题</span>
                                                </c:when>
                                                <c:otherwise><span class="tag tag-warning">部分得分</span></c:otherwise>
                                            </c:choose>
                                        </c:when>
                                        <c:when test="${q.isCorrect == 1}">
                                            <span class="tag tag-success">正确</span>
                                        </c:when>
                                        <c:otherwise><span class="tag tag-danger">错题</span></c:otherwise>
                                    </c:choose>
                                </span>
                            </div>
                            <div class="card-body">
                                <div class="form-row">
                                    <label>题目</label>
                                    <div class="pre"><c:out value="${q.stem}"/></div>
                                </div>

                                <c:if test="${not empty q.optionsSnapshot}">
                                    <div class="form-row">
                                        <label>选项</label>
                                        <div class="options" data-options="<c:out value='${q.optionsSnapshot}'/>"></div>
                                    </div>
                                </c:if>

                                <div class="form-row">
                                    <label>我的作答</label>
                                    <div class="pre mono">
                                        <c:choose>
                                            <c:when test="${q.subjective}">
                                                <c:out value="${empty q.answerText ? '（未作答）' : q.answerText}"/>
                                            </c:when>
                                            <c:otherwise>
                                                <c:out value="${empty q.answerChoice ? '（未作答）' : q.answerChoice}"/>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                </div>

                                <div class="form-row">
                                    <label>得分</label>
                                    <div>
                                        <c:choose>
                                            <c:when test="${q.gotScore == null}">待批改</c:when>
                                            <c:otherwise><c:out value="${q.gotScore}"/> / <c:out value="${q.score}"/></c:otherwise>
                                        </c:choose>
                                    </div>
                                </div>

                                <c:if test="${q.subjective}">
                                    <div class="form-row">
                                        <label>参考答案</label>
                                        <div class="pre"><c:out value="${empty q.referenceSnapshot ? '（未提供参考答案）' : q.referenceSnapshot}"/></div>
                                    </div>
                                    <c:if test="${not empty q.aiComment}">
                                        <div class="form-row">
                                            <label>批改评语</label>
                                            <div class="pre"><c:out value="${q.aiComment}"/></div>
                                        </div>
                                    </c:if>
                                </c:if>

                                <c:if test="${not q.subjective}">
                                    <div class="form-row">
                                        <label>正确答案</label>
                                        <div class="pre mono"><c:out value="${q.answerSnapshot}"/></div>
                                    </div>
                                </c:if>

                                <c:if test="${not empty q.analysisSnapshot}">
                                    <div class="form-row">
                                        <label>解析</label>
                                        <div class="pre"><c:out value="${q.analysisSnapshot}"/></div>
                                    </div>
                                </c:if>
                            </div>
                        </div>
                    </c:forEach>
                </c:otherwise>
            </c:choose>

        </div>
    </div>
</div>

<script>
    $(function () {
        $('.options').each(function () {
            var raw = $(this).data('options');
            if (!raw) return;
            try {
                var list = typeof raw === 'string' ? JSON.parse(raw) : raw;
                var html = '';
                $.each(list, function (_, opt) {
                    html += '<div class="pre mono">' + Exam.escape(opt.label) + '. ' + Exam.escape(opt.content) + '</div>';
                });
                $(this).html(html);
            } catch (e) {
                $(this).text(String(raw));
            }
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
