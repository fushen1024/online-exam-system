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
                    <span>成绩统计 — <c:out value="${stat.examTitle}"/></span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/grade/list?examId=${stat.examId}">返回成绩列表</a>
                        <a class="btn btn-sm" href="${ctx}/teacher/grade/export?examId=${stat.examId}">导出 Excel</a>
                    </span>
                </div>
                <div class="card-body">
                    <div class="stat-grid">
                        <div class="stat-card">
                            <div class="label">已交卷份数</div>
                            <div class="value"><c:out value="${stat.paperCount}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">平均分</div>
                            <div class="value"><c:out value="${stat.avgScore}"/></div>
                            <div class="sub">满分 <c:out value="${stat.fullScore}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">最高分</div>
                            <div class="value"><c:out value="${stat.maxScore}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">最低分</div>
                            <div class="value"><c:out value="${stat.minScore}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">及格率</div>
                            <div class="value"><c:out value="${stat.passRate}"/>%</div>
                            <div class="sub">及格线 <c:out value="${stat.passLine}"/>（满分 60%），及格 <c:out value="${stat.passCount}"/> 人</div>
                        </div>
                    </div>
                </div>
            </div>

            <div class="card">
                <div class="card-header">各题正确率（客观题）</div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th style="width:70px;">题号</th>
                                <th style="width:110px;">题型</th>
                                <th>题干</th>
                                <th class="num" style="width:80px;">分值</th>
                                <th class="num" style="width:90px;">作答人数</th>
                                <th class="num" style="width:90px;">答对人数</th>
                                <th class="num" style="width:90px;">正确率</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty stat.questionAccuracy}">
                                    <tr><td colspan="7" class="empty">暂无客观题统计数据</td></tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="a" items="${stat.questionAccuracy}">
                                        <tr>
                                            <td class="num"><c:out value="${a.sortOrder}"/></td>
                                            <td><c:out value="${a.typeName}"/></td>
                                            <td><div class="ellipsis" title="<c:out value='${a.stem}'/>"><c:out value="${a.stem}"/></div></td>
                                            <td class="num"><c:out value="${a.score}"/></td>
                                            <td class="num"><c:out value="${a.totalCount}"/></td>
                                            <td class="num"><c:out value="${a.correctCount}"/></td>
                                            <td class="num"><c:out value="${a.accuracy}"/>%</td>
                                        </tr>
                                    </c:forEach>
                                </c:otherwise>
                            </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <div class="card">
                <div class="card-header">错题榜（错误次数前 10）</div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th style="width:70px;">排名</th>
                                <th style="width:70px;">题号</th>
                                <th style="width:110px;">题型</th>
                                <th>题干</th>
                                <th class="num" style="width:100px;">错误次数</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty stat.wrongRank}">
                                    <tr><td colspan="5" class="empty">暂无错题记录</td></tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="w" items="${stat.wrongRank}" varStatus="s">
                                        <tr>
                                            <td class="num"><c:out value="${s.index + 1}"/></td>
                                            <td class="num"><c:out value="${w.sortOrder}"/></td>
                                            <td><c:out value="${w.typeName}"/></td>
                                            <td><div class="ellipsis" title="<c:out value='${w.stem}'/>"><c:out value="${w.stem}"/></div></td>
                                            <td class="num"><c:out value="${w.wrongCount}"/></td>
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
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
