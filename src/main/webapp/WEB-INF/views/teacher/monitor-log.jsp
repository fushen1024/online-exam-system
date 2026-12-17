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
                    <span>监考日志时间线</span>
                    <span class="btn-group">
                        <button class="btn btn-sm" id="btnRefresh">刷新</button>
                        <a class="btn btn-sm" href="javascript:history.back();">返回</a>
                    </span>
                </div>
                <div class="card-body">
                    <div class="text-muted mb-8">
                        时间以<b>服务端接收时间</b>为准（created_at），同时保留前端上报时间用于比对时钟异常。
                        日志只追加，不修改不删除。
                    </div>
                    <div id="logTimeline">
                        <div class="empty">正在加载…</div>
                    </div>
                </div>
            </div>

        </div>
    </div>
</div>

<script>
    $(function () {
        var paperId = '<c:out value="${paperId}"/>';

        function renderLogs(list) {
            if (!list || !list.length) {
                $('#logTimeline').html('<div class="empty">该学生暂无监考日志</div>');
                return;
            }
            var html = '<div style="border-left:2px solid #e5e7eb;margin-left:12px;padding-left:16px;">';
            $.each(list, function (_, l) {
                var color = l.abnormal ? '#b91c1c' : '#374151';
                html += '<div style="margin-bottom:14px;">'
                    + '<div style="font-family:monospace;color:#6b7280;">' + Exam.formatTime(l.createdAt) + '</div>'
                    + '<div style="color:' + color + ';font-weight:' + (l.abnormal ? '600' : '400') + ';">'
                    + (l.abnormal ? '⚠ ' : '') + Exam.escape(l.eventLabel || l.eventType)
                    + '<span class="text-muted" style="font-weight:400;"> (' + Exam.escape(l.eventType) + ')</span>'
                    + '</div>';
                if (l.detail) {
                    html += '<div class="text-muted" style="font-size:12px;word-break:break-all;">'
                        + Exam.escape(l.detail) + '</div>';
                }
                if (l.clientTime) {
                    html += '<div class="text-muted" style="font-size:12px;">前端上报时间：'
                        + Exam.formatTime(l.clientTime) + '</div>';
                }
                html += '</div>';
            });
            html += '</div>';
            $('#logTimeline').html(html);
        }

        function loadLogs() {
            return Exam.get('/teacher/monitor/logs', { paperId: paperId }, { silent: true })
                .then(renderLogs);
        }

        $('#btnRefresh').on('click', loadLogs);
        loadLogs();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
