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
                    <span>消息中心</span>
                    <span class="btn-group">
                        <span class="tag tag-danger">未读 <span id="unreadNum">${unreadCount}</span></span>
                        <button class="btn btn-sm" id="btnReadAll">全部标记已读</button>
                    </span>
                </div>
                <div class="card-body">
                    <div class="form-inline mb-16">
                        <label style="margin:0;">
                            <input type="checkbox" id="unreadOnly"/> 只看未读
                        </label>
                        <button class="btn btn-sm" id="btnRefresh">刷新</button>
                    </div>

                    <div id="list">
                        <div class="loading">加载中…</div>
                    </div>
                    <div class="pagination" id="pagination"></div>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- 消息详情 -->
<div class="modal-mask" id="detailModal">
    <div class="modal modal-lg">
        <div class="modal-header">
            <span id="d_title">消息详情</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <div class="text-muted mb-12" id="d_meta"></div>
            <div id="d_content" style="white-space:pre-wrap;"></div>
        </div>
        <div class="modal-footer">
            <button class="btn btn-primary" onclick="Exam.closeModal('detailModal')">关闭</button>
        </div>
    </div>
</div>

<script>
    $(function () {
        var state = { page: 1, size: 10, unreadOnly: 0 };

        function load() {
            var params = { page: state.page, size: state.size };
            if (state.unreadOnly) params.unreadOnly = 1;

            Exam.get('/student/message/page', params).then(function (d) {
                render(d.list || []);
                Exam.renderPagination($('#pagination'), d.page, d.size, d.total, function (p) {
                    state.page = p;
                    load();
                });
            });
        }

        function refreshUnread() {
            Exam.get('/student/message/unread-count', null, { silent: true }).then(function (d) {
                var n = (d && d.unreadCount) || 0;
                $('#unreadNum').text(n);
                ['nav-unread', 'top-unread'].forEach(function (id) {
                    var el = document.getElementById(id);
                    if (!el) return;
                    el.textContent = n;
                    el.style.display = n > 0 ? 'inline-block' : 'none';
                });
            });
        }

        function render(list) {
            var $list = $('#list');
            state.rows = list;
            if (!list.length) {
                $list.html('<div class="text-muted text-center" style="padding:32px 0;">暂无消息</div>');
                return;
            }
            var html = '<div class="table-wrap"><table class="table"><tbody>';
            $.each(list, function (_, m) {
                var unread = m.isRead !== 1;
                html += '<tr data-id="' + m.id + '" style="cursor:pointer;">'
                    + '<td style="width:110px;">'
                    + (unread ? '<span class="tag tag-danger">未读</span> ' : '<span class="tag">已读</span> ')
                    + '<span class="tag tag-primary">' + Exam.escape(m.msgTypeLabel || m.msgType) + '</span>'
                    + '</td>'
                    + '<td><strong' + (unread ? '' : ' class="text-secondary"') + '>' + Exam.escape(m.title) + '</strong>'
                    + '<div class="text-muted ellipsis">' + Exam.escape(m.content) + '</div></td>'
                    + '<td class="nowrap text-muted" style="width:180px;">'
                    + Exam.escape(m.senderName || '系统') + '<br/>' + Exam.escape(Exam.formatTime(m.createdAt))
                    + '</td></tr>';
            });
            html += '</tbody></table></div>';
            $list.html(html);
        }

        $('#list').on('click', 'tr[data-id]', function () {
            var id = $(this).data('id');
            var target = null;
            $.each(state.rows || [], function (_, m) {
                if (m.id === id) { target = m; }
            });
            if (!target) return;

            $('#d_title').text(target.title);
            $('#d_meta').text((target.msgTypeLabel || '') + ' · ' + (target.senderName || '系统')
                + ' · ' + Exam.formatTime(target.createdAt));
            $('#d_content').text(target.content);
            Exam.openModal('detailModal');

            if (target.isRead !== 1) {
                Exam.post('/student/message/read', { messageId: id }, { silent: true }).then(function () {
                    load();
                    refreshUnread();
                });
            }
        });

        $('#btnReadAll').on('click', function () {
            if (!Exam.confirm('确定将全部消息标记为已读吗？')) return;
            Exam.post('/student/message/read-all', {}).then(function () {
                Exam.success('已全部标记为已读');
                state.page = 1;
                load();
                refreshUnread();
            });
        });

        $('#unreadOnly').on('change', function () {
            state.unreadOnly = this.checked ? 1 : 0;
            state.page = 1;
            load();
        });

        $('#btnRefresh').on('click', function () {
            load();
            refreshUnread();
        });

        load();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
