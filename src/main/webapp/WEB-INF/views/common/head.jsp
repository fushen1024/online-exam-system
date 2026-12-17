<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<meta charset="UTF-8">
<meta http-equiv="X-UA-Compatible" content="IE=edge">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="csrf-token" content="${csrfToken}">
<title><c:out value="${empty pageTitle ? '在线考试系统' : pageTitle}"/></title>
<link rel="stylesheet" href="${ctx}/static/css/main.css?v=workspace-2">
<script src="${ctx}/static/lib/jquery-3.7.1.min.js"></script>
<script src="${ctx}/static/js/common.js"></script>
