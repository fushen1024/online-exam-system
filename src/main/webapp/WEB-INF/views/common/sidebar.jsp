<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="uri" value="${pageContext.request.requestURI}"/>
<c:set var="role" value="${currentUser.role}"/>

<aside class="sidebar">
    <div class="brand">
        在线考试系统
        <small>
            <c:choose>
                <c:when test="${role == 'ADMIN'}">管理员端</c:when>
                <c:when test="${role == 'TEACHER'}">教师端</c:when>
                <c:otherwise>学生端</c:otherwise>
            </c:choose>
        </small>
    </div>

    <nav>
        <c:choose>
            <%-- ================= 管理员 ================= --%>
            <c:when test="${role == 'ADMIN'}">
                <a href="${ctx}/admin/home" class="${fn:contains(uri, '/admin/home') ? 'active' : ''}">全局概览</a>
                <a href="${ctx}/admin/teacher/list" class="${fn:contains(uri, '/admin/teacher') ? 'active' : ''}">教师管理</a>
                <a href="${ctx}/admin/llm/config" class="${fn:contains(uri, '/admin/llm') ? 'active' : ''}">大模型配置</a>
            </c:when>

            <%-- ================= 教师 ================= --%>
            <c:when test="${role == 'TEACHER'}">
                <a href="${ctx}/teacher/home" class="${fn:contains(uri, '/teacher/home') ? 'active' : ''}">工作台</a>
                <a href="${ctx}/teacher/class/list" class="${fn:contains(uri, '/teacher/class') ? 'active' : ''}">班级管理</a>
                <a href="${ctx}/teacher/question/list" class="${fn:contains(uri, '/teacher/question/list') || fn:contains(uri, '/teacher/question/edit') ? 'active' : ''}">题库管理</a>
                <a href="${ctx}/teacher/question-type/list" class="${fn:contains(uri, '/teacher/question-type') ? 'active' : ''}">题型管理</a>
                <a href="${ctx}/teacher/rule/list" class="${fn:contains(uri, '/teacher/rule') ? 'active' : ''}">组卷规则</a>
                <a href="${ctx}/teacher/exam/list" class="${fn:contains(uri, '/teacher/exam') || fn:contains(uri, '/teacher/monitor') ? 'active' : ''}">考试管理</a>
                <a href="${ctx}/teacher/grade/list" class="${fn:contains(uri, '/teacher/grade') ? 'active' : ''}">批改与成绩</a>
            </c:when>

            <%-- ================= 学生 ================= --%>
            <c:otherwise>
                <a href="${ctx}/student/home" class="${fn:contains(uri, '/student/home') ? 'active' : ''}">我的首页</a>
                <a href="${ctx}/student/exam/list" class="${fn:contains(uri, '/student/exam') ? 'active' : ''}">我的考试</a>
                <a href="${ctx}/student/class/list" class="${fn:contains(uri, '/student/class') ? 'active' : ''}">我的班级</a>
                <a href="${ctx}/student/grade/list" class="${fn:contains(uri, '/student/grade') ? 'active' : ''}">我的成绩</a>
                <a href="${ctx}/student/message/list" class="${fn:contains(uri, '/student/message') ? 'active' : ''}">
                    消息中心
                    <c:if test="${unreadCount != null && unreadCount > 0}">
                        <span class="badge" id="nav-unread">${unreadCount}</span>
                    </c:if>
                </a>
            </c:otherwise>
        </c:choose>
    </nav>

    <div class="user-box">
        <strong><c:out value="${currentUser.realName}"/></strong>
        <c:choose>
            <c:when test="${role == 'STUDENT'}">学号：<c:out value="${currentUser.studentNo}"/></c:when>
            <c:otherwise>工号：<c:out value="${currentUser.username}"/></c:otherwise>
        </c:choose>
        <div class="mt-8">
            <a href="${ctx}/${fn:toLowerCase(role)}/change-password" style="color:#9ca3af;">修改密码</a>
            <span style="color:#4b5563;"> | </span>
            <a href="#" data-action="logout" style="color:#9ca3af;">退出</a>
        </div>
    </div>
</aside>
