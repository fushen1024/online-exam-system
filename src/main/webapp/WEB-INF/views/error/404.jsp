<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>404 页面不存在 - 在线考试系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/main.css?v=workspace-2">
</head>
<body>
<div class="auth-page">
    <div class="auth-card text-center">
        <h2 style="font-size:40px;margin-bottom:8px;">404</h2>
        <p class="sub">请求的页面不存在或已被移除</p>
        <div class="mt-16">
            <a class="btn btn-primary" href="${ctx}/">返回首页</a>
        </div>
    </div>
</div>
</body>
</html>
