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
                    <span>教师账号</span>
                    <button class="btn btn-primary btn-sm" id="btnCreate">新增教师</button>
                </div>
                <div class="card-body">
                    <div class="form-inline mb-16">
                        <input type="text" id="keyword" placeholder="按姓名 / 工号搜索" style="width:240px;"/>
                        <select id="enabled" style="width:140px;">
                            <option value="">全部状态</option>
                            <option value="1">启用</option>
                            <option value="0">停用</option>
                        </select>
                        <button class="btn" id="btnSearch">查询</button>
                        <button class="btn btn-ghost" id="btnReset">重置</button>
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>工号</th>
                                <th>姓名</th>
                                <th>状态</th>
                                <th>最近登录</th>
                                <th>创建时间</th>
                                <th class="nowrap">操作</th>
                            </tr>
                            </thead>
                            <tbody id="tbody">
                            <tr><td colspan="6" class="empty">加载中…</td></tr>
                            </tbody>
                        </table>
                    </div>
                    <div class="pagination" id="pagination"></div>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- 新增教师 -->
<div class="modal-mask" id="createModal">
    <div class="modal">
        <div class="modal-header">
            <span>新增教师</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <div class="form-row">
                <label for="c_username">工号</label>
                <input type="text" id="c_username" maxlength="50" placeholder="2–50 位字母或数字"/>
            </div>
            <div class="form-row">
                <label for="c_realName">姓名</label>
                <input type="text" id="c_realName" maxlength="50" placeholder="2–50 位真实姓名"/>
            </div>
            <div class="form-row">
                <label for="c_password">初始密码</label>
                <input type="text" id="c_password" maxlength="64" placeholder="不少于 6 位"/>
                <div class="hint">教师首次登录后可自行修改密码</div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" onclick="Exam.closeModal('createModal')">取消</button>
            <button class="btn btn-primary" id="btnSave">保存</button>
        </div>
    </div>
</div>

<script>
    $(function () {
        var state = { page: 1, size: 10 };

        function load() {
            var params = { page: state.page, size: state.size };
            var kw = $.trim($('#keyword').val());
            if (kw) params.keyword = kw;
            var en = $('#enabled').val();
            if (en !== '') params.enabled = en;

            Exam.get('/admin/teacher/page', params).then(function (d) {
                render(d.list || []);
                Exam.renderPagination($('#pagination'), d.page, d.size, d.total, function (p) {
                    state.page = p;
                    load();
                });
            });
        }

        function render(list) {
            var $tbody = $('#tbody');
            if (!list.length) {
                $tbody.html('<tr><td colspan="6" class="empty">暂无教师账号</td></tr>');
                return;
            }
            var html = '';
            $.each(list, function (_, t) {
                var enabled = t.enabled === 1;
                html += '<tr>'
                    + '<td class="mono">' + Exam.escape(t.username) + '</td>'
                    + '<td>' + Exam.escape(t.realName) + '</td>'
                    + '<td>' + (enabled
                        ? '<span class="tag tag-success">启用</span>'
                        : '<span class="tag tag-danger">停用</span>') + '</td>'
                    + '<td class="nowrap">' + Exam.escape(Exam.formatTime(t.lastLoginAt) || '从未登录') + '</td>'
                    + '<td class="nowrap">' + Exam.escape(Exam.formatTime(t.createdAt)) + '</td>'
                    + '<td class="nowrap">'
                    + '<button class="btn btn-sm" data-act="toggle" data-id="' + t.id + '" data-enabled="' + (enabled ? 1 : 0) + '">'
                    + (enabled ? '停用' : '启用') + '</button> '
                    + '<button class="btn btn-sm" data-act="reset" data-id="' + t.id + '" data-name="' + Exam.escape(t.realName) + '">重置密码</button>'
                    + '</td></tr>';
            });
            $tbody.html(html);
        }

        $('#btnSearch').on('click', function () { state.page = 1; load(); });
        $('#btnReset').on('click', function () {
            $('#keyword').val('');
            $('#enabled').val('');
            state.page = 1;
            load();
        });
        $('#keyword').on('keydown', function (e) {
            if (e.keyCode === 13) { state.page = 1; load(); }
        });

        $('#btnCreate').on('click', function () {
            $('#c_username').val('');
            $('#c_realName').val('');
            $('#c_password').val('');
            Exam.openModal('createModal');
        });

        $('#btnSave').on('click', function () {
            var data = {
                username: $.trim($('#c_username').val()),
                realName: $.trim($('#c_realName').val()),
                password: $('#c_password').val()
            };
            if (!data.username || !data.realName || !data.password) {
                Exam.warn('请填写完整的教师信息');
                return;
            }
            $('#btnSave').prop('disabled', true);
            Exam.post('/admin/teacher/create', data).then(function () {
                Exam.success('教师账号创建成功');
                Exam.closeModal('createModal');
                load();
            }).always(function () { $('#btnSave').prop('disabled', false); });
        });

        $('#tbody').on('click', 'button[data-act]', function () {
            var $btn = $(this);
            var act = $btn.data('act');
            var id = $btn.data('id');

            if (act === 'toggle') {
                var enabled = $btn.data('enabled');
                var tip = enabled === 1 ? '停用后该教师将无法登录，其班级与考试数据会保留。确定停用吗？' : '确定启用该教师账号吗？';
                if (!Exam.confirm(tip)) return;
                Exam.post('/admin/teacher/toggle', { id: id, enabled: enabled === 1 ? 0 : 1 }).then(function (d) {
                    Exam.success(d && d.enabled === 1 ? '已启用该教师账号' : '已停用该教师账号');
                    load();
                });
            } else if (act === 'reset') {
                if (!Exam.confirm('确定将「' + $btn.data('name') + '」的密码重置为初始值吗？')) return;
                Exam.post('/admin/teacher/reset-password', { id: id }).then(function (d) {
                    Exam.success('密码已重置为：' + (d && d.initialPassword ? d.initialPassword : '初始值'));
                    load();
                });
            }
        });

        load();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
