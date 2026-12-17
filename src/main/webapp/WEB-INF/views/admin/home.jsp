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
        <main class="content workspace">
            <section class="workspace-intro" aria-label="系统管理">
                <div><span class="workspace-kicker">系统管理</span><h2>账号与系统概览</h2><p>查看账号和监考存储情况，管理教师账号与批改服务配置。</p></div>
                <a class="btn workspace-cta" href="${ctx}/admin/teacher/list">管理教师账号 <span aria-hidden="true">↗</span></a>
            </section>
            <div class="stat-grid">
                <div class="stat-card">
                    <div class="label">教师数</div>
                    <div class="value">${overview.teacherCount}</div>
                    <div class="sub">已创建教师账号</div>
                </div>
                <div class="stat-card">
                    <div class="label">学生数</div>
                    <div class="value">${overview.studentCount}</div>
                    <div class="sub">已注册学生账号</div>
                </div>
                <div class="stat-card">
                    <div class="label">班级数</div>
                    <div class="value">${overview.classCount}</div>
                    <div class="sub">教师创建的班级</div>
                </div>
                <div class="stat-card">
                    <div class="label">考试数</div>
                    <div class="value">${overview.examCount}</div>
                    <div class="sub">含草稿与已结束</div>
                </div>
                <div class="stat-card">
                    <div class="label">录屏存储占用</div>
                    <div class="value" id="recordStorage">-</div>
                    <div class="sub">录屏与抓拍文件</div>
                </div>
            </div>

            <section aria-label="常用操作">
                <div class="workspace-section-title"><h2>常用操作</h2><p>仅面向系统管理，不涉及具体试卷。</p></div>
                <div class="action-grid">
                <a class="action-tile" href="${ctx}/admin/teacher/list"><strong>教师管理</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">创建或维护教师账号</small></a>
                <a class="action-tile" href="${ctx}/admin/llm/config"><strong>批改服务</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">管理模型和连接设置</small></a>
                <a class="action-tile" href="${ctx}/admin/change-password"><strong>修改密码</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">只更改当前管理员账号</small></a>
                </div>
            </section>

        </main>
    </div>
</div>

<script>
    $(function () {
        // 录屏存储占用由监考模块统计，此处仅做展示
        var bytes = ${empty overview.recordStorageBytes ? 0 : overview.recordStorageBytes};
        function formatSize(n) {
            if (!n) return '0 B';
            var units = ['B', 'KB', 'MB', 'GB', 'TB'];
            var i = 0;
            while (n >= 1024 && i < units.length - 1) { n /= 1024; i++; }
            return n.toFixed(i === 0 ? 0 : 2) + ' ' + units[i];
        }
        $('#recordStorage').text(formatSize(bytes));
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
