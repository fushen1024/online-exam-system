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
                    <span>我的成绩</span>
                    <span class="text-muted">共 ${fn:length(grades)} 场</span>
                </div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>考试</th>
                                <th class="num" style="width:90px;">客观分</th>
                                <th class="num" style="width:90px;">主观分</th>
                                <th class="num" style="width:90px;">总分</th>
                                <th class="num" style="width:90px;">满分</th>
                                <th style="width:160px;">交卷时间</th>
                                <th class="nowrap" style="width:110px;">操作</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty grades}">
                                    <tr>
                                        <td colspan="7" class="empty">暂无已发布的成绩，教师发布成绩后将在此显示</td>
                                    </tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach var="g" items="${grades}">
                                        <tr>
                                            <td><c:out value="${g.examTitle}"/></td>
                                            <td class="num"><c:out value="${g.objectiveScore}"/></td>
                                            <td class="num"><c:out value="${g.subjectiveScore}"/></td>
                                            <td class="num text-bold"><c:out value="${g.totalScore}"/></td>
                                            <td class="num"><c:out value="${g.fullScore}"/></td>
                                            <td class="nowrap"><c:out value="${fn:replace(g.submittedAt, 'T', ' ')}"/></td>
                                            <td class="nowrap">
                                                <a class="btn btn-sm btn-primary"
                                                   href="${ctx}/student/grade/detail?examId=${g.examId}">查看详情</a>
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
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
