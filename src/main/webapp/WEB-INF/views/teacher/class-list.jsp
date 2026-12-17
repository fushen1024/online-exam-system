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
                    <span>我的班级</span>
                    <button class="btn btn-primary btn-sm" id="btnCreate">创建班级</button>
                </div>
                <div class="card-body">
                    <div class="form-inline mb-16">
                        <input type="text" id="keyword" placeholder="按班级名称 / 班级码搜索" style="width:260px;"/>
                        <button class="btn" id="btnSearch">查询</button>
                        <button class="btn btn-ghost" id="btnReset">重置</button>
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>班级名称</th>
                                <th>班级码</th>
                                <th class="num">学生数</th>
                                <th>描述</th>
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

<!-- 创建 / 编辑班级 -->
<div class="modal-mask" id="classModal">
    <div class="modal">
        <div class="modal-header">
            <span id="classModalTitle">创建班级</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <input type="hidden" id="f_id"/>
            <div class="form-row">
                <label for="f_name">班级名称</label>
                <input type="text" id="f_name" maxlength="100" placeholder="如：2023 级软件工程 1 班"/>
            </div>
            <div class="form-row">
                <label for="f_description">班级描述</label>
                <textarea id="f_description" maxlength="255" placeholder="选填，不超过 255 位"></textarea>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" onclick="Exam.closeModal('classModal')">取消</button>
            <button class="btn btn-primary" id="btnSave">保存</button>
        </div>
    </div>
</div>

<!-- 发送班级通知 -->
<div class="modal-mask" id="notifyModal">
    <div class="modal">
        <div class="modal-header">
            <span>发送班级通知</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <input type="hidden" id="n_classId"/>
            <div class="form-row">
                <label for="n_title">标题</label>
                <input type="text" id="n_title" maxlength="150" placeholder="不超过 150 位"/>
            </div>
            <div class="form-row">
                <label for="n_content">内容</label>
                <textarea id="n_content" maxlength="1000" placeholder="不超过 1000 位"></textarea>
            </div>
            <div class="hint">通知将推送到班级全体学生的消息中心</div>
        </div>
        <div class="modal-footer">
            <button class="btn" onclick="Exam.closeModal('notifyModal')">取消</button>
            <button class="btn btn-primary" id="btnNotify">发送</button>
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

            Exam.get('/teacher/class/page', params).then(function (d) {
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
                $tbody.html('<tr><td colspan="6" class="empty">暂无班级，点击右上角「创建班级」开始</td></tr>');
                return;
            }
            var html = '';
            $.each(list, function (_, c) {
                html += '<tr>'
                    + '<td><a href="' + Exam.url('/teacher/class/members?classId=' + c.id) + '">'
                    + Exam.escape(c.name) + '</a></td>'
                    + '<td class="mono nowrap">' + Exam.escape(c.classCode)
                    + ' <button class="btn btn-sm btn-ghost" data-act="copy" data-code="' + Exam.escape(c.classCode) + '">复制</button>'
                    + '</td>'
                    + '<td class="num">' + (c.studentCount || 0) + '</td>'
                    + '<td class="ellipsis">' + Exam.escape(c.description || '-') + '</td>'
                    + '<td class="nowrap">' + Exam.escape(Exam.formatTime(c.createdAt)) + '</td>'
                    + '<td class="nowrap">'
                    + '<button class="btn btn-sm" data-act="edit" data-id="' + c.id + '" data-name="' + Exam.escape(c.name) + '" data-desc="' + Exam.escape(c.description || '') + '">编辑</button> '
                    + '<button class="btn btn-sm" data-act="regen" data-id="' + c.id + '">重置班级码</button> '
                    + '<button class="btn btn-sm" data-act="notify" data-id="' + c.id + '">发通知</button> '
                    + '<button class="btn btn-sm btn-danger" data-act="delete" data-id="' + c.id + '" data-name="' + Exam.escape(c.name) + '">删除</button>'
                    + '</td></tr>';
            });
            $tbody.html(html);
        }

        $('#btnSearch').on('click', function () { state.page = 1; load(); });
        $('#btnReset').on('click', function () {
            $('#keyword').val('');
            state.page = 1;
            load();
        });
        $('#keyword').on('keydown', function (e) {
            if (e.keyCode === 13) { state.page = 1; load(); }
        });

        $('#btnCreate').on('click', function () {
            $('#classModalTitle').text('创建班级');
            $('#f_id').val('');
            $('#f_name').val('');
            $('#f_description').val('');
            Exam.openModal('classModal');
        });

        $('#btnSave').on('click', function () {
            var data = {
                name: $.trim($('#f_name').val()),
                description: $('#f_description').val()
            };
            if (!data.name) {
                Exam.warn('请填写班级名称');
                return;
            }
            var id = $('#f_id').val();
            var url = id ? '/teacher/class/update' : '/teacher/class/create';
            if (id) data.id = id;

            $('#btnSave').prop('disabled', true);
            Exam.post(url, data).then(function () {
                Exam.success(id ? '班级信息已保存' : '班级创建成功');
                Exam.closeModal('classModal');
                load();
            }).always(function () { $('#btnSave').prop('disabled', false); });
        });

        $('#tbody').on('click', 'button[data-act]', function () {
            var $btn = $(this);
            var act = $btn.data('act');
            var id = $btn.data('id');

            if (act === 'copy') {
                var code = $btn.data('code');
                if (navigator.clipboard && navigator.clipboard.writeText) {
                    navigator.clipboard.writeText(code).then(function () {
                        Exam.success('班级码已复制：' + code);
                    }, function () {
                        Exam.warn('复制失败，请手动复制：' + code);
                    });
                } else {
                    window.prompt('请手动复制班级码', code);
                }
            } else if (act === 'edit') {
                $('#classModalTitle').text('编辑班级');
                $('#f_id').val(id);
                $('#f_name').val($btn.data('name'));
                $('#f_description').val($btn.data('desc'));
                Exam.openModal('classModal');
            } else if (act === 'regen') {
                if (!Exam.confirm('重新生成班级码后，原班级码将立即失效，已加入的学生不受影响。确定继续吗？')) return;
                Exam.post('/teacher/class/regen-code', { id: id }).then(function (d) {
                    Exam.success('新班级码：' + (d && d.classCode));
                    load();
                });
            } else if (act === 'notify') {
                $('#n_classId').val(id);
                $('#n_title').val('');
                $('#n_content').val('');
                Exam.openModal('notifyModal');
            } else if (act === 'delete') {
                if (!Exam.confirm('确定删除班级「' + $btn.data('name') + '」吗？班级成员关系将一并清除，且不可恢复。')) return;
                Exam.post('/teacher/class/delete', { id: id }).then(function () {
                    Exam.success('班级已删除');
                    load();
                });
            }
        });

        $('#btnNotify').on('click', function () {
            var data = {
                classId: $('#n_classId').val(),
                title: $.trim($('#n_title').val()),
                content: $.trim($('#n_content').val())
            };
            if (!data.title || !data.content) {
                Exam.warn('请填写通知标题与内容');
                return;
            }
            $('#btnNotify').prop('disabled', true);
            Exam.post('/teacher/class/notify', data).then(function (d) {
                Exam.success('通知已发送给 ' + ((d && d.receiverCount) || 0) + ' 名学生');
                Exam.closeModal('notifyModal');
            }).always(function () { $('#btnNotify').prop('disabled', false); });
        });

        load();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
