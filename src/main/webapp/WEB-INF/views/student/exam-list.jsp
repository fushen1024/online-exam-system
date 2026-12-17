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

            <div class="alert alert-info">
                考试须知：进入考试前需完成<b>设备能力自检</b>与<b>定位校验</b>；
                本场考试将进行<b>屏幕录制与人脸抓拍</b>，全程强制全屏并记录切屏次数。
            </div>

            <%-- ================= 进行中 ================= --%>
            <div class="card">
                <div class="card-header">
                    <span>进行中</span>
                    <span class="text-muted">共 ${exams.ongoingCount} 场</span>
                </div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>考试标题</th>
                                <th>班级</th>
                                <th>考试时间</th>
                                <th>时长</th>
                                <th>地点</th>
                                <th>我的状态</th>
                                <th class="nowrap">操作</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty exams.ongoing}">
                                    <tr><td colspan="7" class="empty">当前没有进行中的考试</td></tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach items="${exams.ongoing}" var="e">
                                        <tr>
                                            <td><c:out value="${e.title}"/></td>
                                            <td><c:out value="${e.className}"/></td>
                                            <td class="nowrap">${fn:replace(e.startTime, 'T', ' ')}</td>
                                            <td class="nowrap"><c:out value="${e.durationMinutes}"/> 分钟</td>
                                            <td><c:out value="${empty e.locationName ? '—' : e.locationName}"/></td>
                                            <td class="nowrap">
                                                <span class="tag tag-warning">作答中</span>
                                                <c:if test="${e.switchCount != null && e.switchCount > 0}">
                                                    <span class="tag tag-danger">切屏 ${e.switchCount} 次</span>
                                                </c:if>
                                            </td>
                                            <td class="nowrap">
                                                <a class="btn btn-sm btn-primary"
                                                   href="${ctx}/student/exam/check?examId=${e.examId}">继续作答</a>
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

            <%-- ================= 待参加 ================= --%>
            <div class="card">
                <div class="card-header">
                    <span>待参加</span>
                    <span class="text-muted">共 ${exams.pendingCount} 场</span>
                </div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>考试标题</th>
                                <th>班级</th>
                                <th>考试时间</th>
                                <th>时长</th>
                                <th>地点</th>
                                <th>状态</th>
                                <th class="nowrap">操作</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty exams.pending}">
                                    <tr><td colspan="7" class="empty">暂无待参加的考试</td></tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach items="${exams.pending}" var="e">
                                        <tr>
                                            <td>
                                                <c:out value="${e.title}"/>
                                                <c:if test="${e.needRecord == 1}"><span class="tag">录屏</span></c:if>
                                                <c:if test="${e.needCamera == 1}"><span class="tag">抓拍</span></c:if>
                                            </td>
                                            <td><c:out value="${e.className}"/></td>
                                            <td class="nowrap">${fn:replace(e.startTime, 'T', ' ')}</td>
                                            <td class="nowrap"><c:out value="${e.durationMinutes}"/> 分钟</td>
                                            <td><c:out value="${empty e.locationName ? '—' : e.locationName}"/></td>
                                            <td class="nowrap"><span class="tag tag-primary"><c:out value="${e.statusLabel}"/></span></td>
                                            <td class="nowrap">
                                                <c:choose>
                                                    <c:when test="${e.canEnter}">
                                                        <a class="btn btn-sm btn-primary"
                                                           href="${ctx}/student/exam/check?examId=${e.examId}">进入考试</a>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="text-muted">未到开考时间</span>
                                                    </c:otherwise>
                                                </c:choose>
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

            <%-- ================= 已结束 ================= --%>
            <div class="card">
                <div class="card-header">
                    <span>已结束</span>
                    <span class="text-muted">共 ${exams.finishedCount} 场</span>
                </div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>考试标题</th>
                                <th>班级</th>
                                <th>考试时间</th>
                                <th>我的状态</th>
                                <th>交卷方式</th>
                                <th class="nowrap">操作</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty exams.finished}">
                                    <tr><td colspan="6" class="empty">暂无已结束的考试</td></tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach items="${exams.finished}" var="e">
                                        <tr>
                                            <td><c:out value="${e.title}"/></td>
                                            <td><c:out value="${e.className}"/></td>
                                            <td class="nowrap">${fn:replace(e.startTime, 'T', ' ')}</td>
                                            <td class="nowrap">
                                                <c:choose>
                                                    <c:when test="${e.submitted}">
                                                        <span class="tag tag-success"><c:out value="${e.paperStatusLabel}"/></span>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <span class="tag">未参加</span>
                                                    </c:otherwise>
                                                </c:choose>
                                            </td>
                                            <td class="nowrap"><c:out value="${empty e.submitTypeLabel ? '—' : e.submitTypeLabel}"/></td>
                                            <td class="nowrap">
                                                <c:if test="${e.submitted}">
                                                    <a class="btn btn-sm"
                                                       href="${ctx}/student/exam/result?paperId=${e.paperId}">查看结果</a>
                                                </c:if>
                                                <c:if test="${e.gradePublished}">
                                                    <a class="btn btn-sm btn-ghost"
                                                       href="${ctx}/student/grade/detail?paperId=${e.paperId}">查看成绩</a>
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
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
