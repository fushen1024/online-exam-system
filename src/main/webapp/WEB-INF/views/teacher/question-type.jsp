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
                    <span>题型管理</span>
                    <button class="btn btn-primary btn-sm" id="btnCreate">新增题型</button>
                </div>
                <div class="card-body">
                    <div class="alert alert-info mb-16">
                        答案形态决定该题型能否自动批改，<strong>创建后不可修改</strong>。
                        单选 / 多选 / 判断可自动批改；文本（主观题）走大模型批改 + 教师复核。
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th style="width:60px;">ID</th>
                                <th>题型名称</th>
                                <th style="width:110px;">答案形态</th>
                                <th style="width:110px;">自动批改</th>
                                <th style="width:90px;">来源</th>
                                <th class="num" style="width:80px;">排序</th>
                                <th class="num" style="width:90px;">题目数</th>
                                <th style="width:90px;">状态</th>
                                <th class="nowrap" style="width:170px;">操作</th>
                            </tr>
                            </thead>
                            <tbody id="tbody">
                            <tr><td colspan="9" class="empty">加载中…</td></tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- 新增 / 编辑题型 -->
<div class="modal-mask" id="typeModal">
    <div class="modal">
        <div class="modal-header">
            <span id="typeModalTitle">新增题型</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <input type="hidden" id="f_id"/>
            <div class="form-row">
                <label for="f_name">题型名称</label>
                <input type="text" id="f_name" maxlength="50" placeholder="2–50 位，不可与内置题型重名"/>
            </div>
            <div class="form-row" id="formRow">
                <label for="f_answerForm">答案形态</label>
                <select id="f_answerForm">
                    <option value="SINGLE">SINGLE - 单选（可自动批改）</option>
                    <option value="MULTI">MULTI - 多选（可自动批改）</option>
                    <option value="JUDGE">JUDGE - 判断（可自动批改）</option>
                    <option value="TEXT">TEXT - 文本 / 主观题（不可自动批改）</option>
                </select>
                <div class="hint">答案形态创建后不可修改</div>
            </div>
            <div class="form-row">
                <label for="f_sortOrder">排序值</label>
                <input type="number" id="f_sortOrder" value="0"/>
                <div class="hint">数值越小越靠前</div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" onclick="Exam.closeModal('typeModal')">取消</button>
            <button class="btn btn-primary" id="btnSave">保存</button>
        </div>
    </div>
</div>

<script>
    $(function () {
        var FORM_LABEL = { SINGLE: '单选', MULTI: '多选', JUDGE: '判断', TEXT: '文本' };

        function load() {
            Exam.get('/teacher/question-type/page').then(function (list) {
                render(list || []);
            });
        }

        function render(list) {
            var $tbody = $('#tbody');
            if (!list.length) {
                $tbody.html('<tr><td colspan="9" class="empty">暂无题型</td></tr>');
                return;
            }
            var html = '';
            $.each(list, function (_, t) {
                var builtin = !!t.builtin;
                html += '<tr>'
                    + '<td class="num">' + t.id + '</td>'
                    + '<td>' + Exam.escape(t.name) + '</td>'
                    + '<td class="mono">' + Exam.escape(t.answerForm)
                    + ' <span class="text-muted">' + Exam.escape(FORM_LABEL[t.answerForm] || '') + '</span></td>'
                    + '<td>' + (t.autoGradable
                        ? '<span class="tag tag-success">是</span>'
                        : '<span class="tag tag-warning">否</span>') + '</td>'
                    + '<td>' + (builtin
                        ? '<span class="tag tag-primary">内置</span>'
                        : '<span class="tag">自定义</span>') + '</td>'
                    + '<td class="num">' + (t.sortOrder == null ? 0 : t.sortOrder) + '</td>'
                    + '<td class="num">' + (t.questionCount || 0) + '</td>'
                    + '<td>' + (t.enabled === 1
                        ? '<span class="tag tag-success">启用</span>'
                        : '<span class="tag tag-danger">停用</span>') + '</td>'
                    + '<td class="nowrap">'
                    + '<button class="btn btn-sm" data-act="edit" data-id="' + t.id + '" data-name="'
                    + Exam.escape(t.name) + '" data-form="' + Exam.escape(t.answerForm)
                    + '" data-sort="' + (t.sortOrder == null ? 0 : t.sortOrder)
                    + '" data-builtin="' + (builtin ? 1 : 0) + '">编辑</button> '
                    + (builtin
                        ? '<button class="btn btn-sm" disabled>停用</button>'
                        : '<button class="btn btn-sm btn-danger" data-act="toggle" data-id="' + t.id
                          + '" data-enabled="' + t.enabled + '">' + (t.enabled === 1 ? '停用' : '启用') + '</button>')
                    + '</td></tr>';
            });
            $tbody.html(html);
        }

        $('#btnCreate').on('click', function () {
            $('#typeModalTitle').text('新增题型');
            $('#f_id').val('');
            $('#f_name').val('').prop('disabled', false);
            $('#f_answerForm').val('SINGLE').prop('disabled', false);
            $('#f_sortOrder').val(0);
            Exam.openModal('typeModal');
        });

        $('#tbody').on('click', 'button[data-act]', function () {
            var $btn = $(this);
            var act = $btn.data('act');
            var id = $btn.data('id');

            if (act === 'edit') {
                var builtin = $btn.data('builtin') === 1;
                $('#typeModalTitle').text(builtin ? '编辑内置题型（仅可改排序）' : '编辑题型');
                $('#f_id').val(id);
                $('#f_name').val($btn.data('name')).prop('disabled', builtin);
                $('#f_answerForm').val($btn.data('form')).prop('disabled', true);
                $('#f_sortOrder').val($btn.data('sort'));
                Exam.openModal('typeModal');
            } else if (act === 'toggle') {
                var currentlyEnabled = $btn.data('enabled') === 1;
                var target = !currentlyEnabled;
                if (!target && !Exam.confirm('停用后该题型将不再出现在新增题目的下拉中，已有的题目不受影响。确定停用吗？')) {
                    return;
                }
                Exam.post('/teacher/question-type/toggle', { id: id, enabled: target }).then(function () {
                    Exam.success(target ? '题型已启用' : '题型已停用');
                    load();
                });
            }
        });

        $('#btnSave').on('click', function () {
            var id = $('#f_id').val();
            var data = {
                name: $.trim($('#f_name').val()),
                sortOrder: parseInt($('#f_sortOrder').val(), 10) || 0
            };
            if (!data.name) {
                Exam.warn('请填写题型名称');
                return;
            }
            var url = id ? '/teacher/question-type/update' : '/teacher/question-type/create';
            if (id) {
                data.id = id;
            } else {
                data.answerForm = $('#f_answerForm').val();
            }

            $('#btnSave').prop('disabled', true);
            Exam.post(url, data).then(function () {
                Exam.success(id ? '题型信息已保存' : '题型创建成功');
                Exam.closeModal('typeModal');
                load();
            }).always(function () { $('#btnSave').prop('disabled', false); });
        });

        load();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
