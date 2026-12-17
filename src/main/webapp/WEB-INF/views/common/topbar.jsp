<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<header class="topbar">
    <h1><c:out value="${empty pageTitle ? '在线考试系统' : pageTitle}"/></h1>
    <div class="actions">
        <c:if test="${currentUser.role == 'STUDENT'}">
            <a href="${ctx}/student/message/list" style="position:relative;">
                消息
                <c:if test="${unreadCount != null && unreadCount > 0}">
                    <span class="badge" id="top-unread">${unreadCount}</span>
                </c:if>
            </a>
        </c:if>
        <span class="text-secondary"><c:out value="${currentUser.realName}"/></span>
    </div>
</header>
