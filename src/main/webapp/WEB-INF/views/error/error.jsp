<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>出错了 - 在线考试系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/main.css?v=workspace-2">
</head>
<body>
<div class="auth-page">
    <div class="auth-card text-center">
        <h2 style="font-size:40px;margin-bottom:8px;">${empty code ? '出错了' : code}</h2>
        <p class="sub"><c:out value="${empty message ? '请求无法完成，请稍后重试' : message}"/></p>
        <div class="mt-16">
            <a class="btn btn-primary" href="javascript:history.back();">返回上一页</a>
            <a class="btn" href="${ctx}/">返回首页</a>
        </div>
    </div>
</div>
</body>
</html>
