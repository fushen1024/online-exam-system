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
                    <span>考试结果</span>
                    <a class="btn btn-sm" href="${ctx}/student/exam/list">返回列表</a>
                </div>
                <div class="card-body">
                    <div class="stat-grid">
                        <div class="stat-card">
                            <div class="label">交卷状态</div>
                            <div class="value" style="font-size:20px;"><c:out value="${result.statusLabel}"/></div>
                            <div class="sub"><c:out value="${empty result.submitTypeLabel ? '—' : result.submitTypeLabel}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">已答 / 总题数</div>
                            <div class="value">
                                <c:out value="${result.answeredCount == null ? 0 : result.answeredCount}"/>
                                /
                                <c:out value="${result.totalCount == null ? 0 : result.totalCount}"/>
                            </div>
                        </div>
                        <div class="stat-card">
                            <div class="label">切屏次数 / 上限</div>
                            <div class="value">
                                <c:out value="${result.switchCount == null ? 0 : result.switchCount}"/>
                                /
                                <c:out value="${result.switchLimit == null ? '-' : result.switchLimit}"/>
                            </div>
                            <div class="sub">
                                全屏退出 <c:out value="${result.fullscreenExitCount == null ? 0 : result.fullscreenExitCount}"/> 次 ·
                                多开 <c:out value="${result.multiTabCount == null ? 0 : result.multiTabCount}"/> 次
                            </div>
                        </div>
                        <div class="stat-card">
                            <div class="label">定位</div>
                            <div class="value" style="font-size:18px;">
                                <c:choose>
                                    <c:when test="${result.locationBypass == 1}">教师放行</c:when>
                                    <c:when test="${result.locationPassed == 1}">通过</c:when>
                                    <c:when test="${result.locationPassed == 0}">未通过</c:when>
                                    <c:otherwise>未校验</c:otherwise>
                                </c:choose>
                            </div>
                            <c:if test="${result.locationDistance != null}">
                                <div class="sub">距离 <c:out value="${result.locationDistance}"/> 米</div>
                            </c:if>
                        </div>
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <tbody>
                            <tr><th style="width:140px;">考试标题</th><td><c:out value="${result.examTitle}"/></td></tr>
                            <tr><th>班级</th><td><c:out value="${result.className}"/></td></tr>
                            <tr><th>试卷编号</th><td class="mono"><c:out value="${result.paperNo}"/></td></tr>
                            <tr><th>开考时间</th><td class="nowrap">${fn:replace(result.startedAt, 'T', ' ')}</td></tr>
                            <tr><th>截止时间</th><td class="nowrap">${fn:replace(result.deadlineAt, 'T', ' ')}</td></tr>
                            <tr><th>交卷时间</th><td class="nowrap">${fn:replace(result.submittedAt, 'T', ' ')}</td></tr>
                            </tbody>
                        </table>
                    </div>

                    <c:choose>
                        <c:when test="${result.gradePublished}">
                            <div class="alert alert-success mt-16">
                                教师已发布成绩，可查看各题得分与解析。
                                <a class="btn btn-sm btn-primary" style="margin-left:12px;"
                                   href="${ctx}/student/grade/detail?paperId=${result.paperId}">查看成绩详情</a>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="alert alert-info mt-16">
                                成绩待教师发布后可见。客观题已自动判分，主观题需教师批改后统一发布。
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

        </div>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
