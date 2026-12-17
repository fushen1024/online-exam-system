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
                    <span>题库管理</span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/question-type/list">题型管理</a>
                        <a class="btn btn-sm" href="${ctx}/teacher/question/import">JSON 导入</a>
                        <button class="btn btn-sm" id="btnExport">导出当前筛选</button>
                        <a class="btn btn-primary btn-sm" href="${ctx}/teacher/question/edit">新增题目</a>
                    </span>
                </div>
                <div class="card-body">
                    <div class="form-inline mb-16">
                        <select id="typeId" style="width:160px;">
                            <option value="">全部题型</option>
                            <c:forEach var="t" items="${types}">
                                <option value="${t.id}"><c:out value="${t.name}"/></option>
                            </c:forEach>
                        </select>
                        <select id="difficultyMin" style="width:110px;">
                            <option value="">难度下限</option>
                            <option value="1">1</option>
                            <option value="2">2</option>
                            <option value="3">3</option>
                            <option value="4">4</option>
                            <option value="5">5</option>
                        </select>
                        <select id="difficultyMax" style="width:110px;">
                            <option value="">难度上限</option>
                            <option value="1">1</option>
                            <option value="2">2</option>
                            <option value="3">3</option>
                            <option value="4">4</option>
                            <option value="5">5</option>
                        </select>
                        <input type="text" id="knowledge" placeholder="知识点（多个用逗号分隔）" style="width:200px;"/>
                        <input type="text" id="keyword" placeholder="题干关键字" style="width:220px;"/>
                        <button class="btn" id="btnSearch">查询</button>
                        <button class="btn btn-ghost" id="btnReset">重置</button>
                        <button class="btn btn-danger btn-sm" id="btnBatchDelete">批量删除</button>
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th style="width:36px;"><input type="checkbox" id="checkAll"/></th>
                                <th style="width:60px;">ID</th>
                                <th style="width:110px;">题型</th>
                                <th>题干</th>
                                <th style="width:90px;">答案</th>
                                <th class="num" style="width:70px;">难度</th>
                                <th style="width:120px;">知识点</th>
                                <th class="num" style="width:80px;">分值</th>
                                <th class="nowrap" style="width:150px;">创建时间</th>
                                <th class="nowrap" style="width:150px;">操作</th>
                            </tr>
                            </thead>
                            <tbody id="tbody">
                            <tr><td colspan="10" class="empty">加载中…</td></tr>
                            </tbody>
                        </table>
                    </div>
                    <div class="pagination" id="pagination"></div>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
    $(function () {
        var state = { page: 1, size: 10 };

        function filters() {
            var p = {};
            var typeId = $('#typeId').val();
            var dMin = $('#difficultyMin').val();
            var dMax = $('#difficultyMax').val();
            var knowledge = $.trim($('#knowledge').val());
            var keyword = $.trim($('#keyword').val());
            if (typeId) p.typeId = typeId;
            if (dMin) p.difficultyMin = dMin;
            if (dMax) p.difficultyMax = dMax;
            if (knowledge) p.knowledge = knowledge;
            if (keyword) p.keyword = keyword;
            return p;
        }

        var listRequest = 0;

        function load(clampRetried) {
            var request = ++listRequest;
            var params = $.extend({ page: state.page, size: state.size }, filters());
            Exam.get('/teacher/question/page', params).then(function (d) {
                if (request !== listRequest) return;
                var lastPage = Math.max(1, Math.ceil(d.total / d.size));
                if (d.page > lastPage) {
                    state.page = lastPage;
                    if (d.total > 0) {
                        if (!clampRetried) load(true);
                        else Exam.warn('题库内容已变化，请重新查询');
                        return;
                    }
                }
                render(d.list || []);
                Exam.renderPagination($('#pagination'), Math.min(d.page, lastPage), d.size, d.total, function (p) {
                    state.page = p;
                    load();
                });
            });
        }

        function render(list) {
            var $tbody = $('#tbody');
            $('#checkAll').prop('checked', false);
            if (!list.length) {
                $tbody.html('<tr><td colspan="10" class="empty">暂无题目，点击右上角「新增题目」开始</td></tr>');
                return;
            }
            var html = '';
            $.each(list, function (_, q) {
                html += '<tr>'
                    + '<td><input type="checkbox" class="row-check" value="' + q.id + '"/></td>'
                    + '<td class="num">' + q.id + '</td>'
                    + '<td class="nowrap">' + Exam.escape(q.typeName || '-') + '</td>'
                    + '<td class="ellipsis" title="' + Exam.escape(q.stem || '') + '">'
                    + Exam.escape(q.stem || '') + '</td>'
                    + '<td class="mono nowrap">' + Exam.escape(q.answer || '—') + '</td>'
                    + '<td class="num">' + (q.difficulty == null ? '-' : q.difficulty) + '</td>'
                    + '<td class="ellipsis">' + Exam.escape(q.knowledge || '-') + '</td>'
                    + '<td class="num">' + (q.defaultScore == null ? '-' : q.defaultScore) + '</td>'
                    + '<td class="nowrap">' + Exam.escape(Exam.formatTime(q.createdAt)) + '</td>'
                    + '<td class="nowrap">'
                    + '<a class="btn btn-sm" href="' + Exam.url('/teacher/question/edit?id=' + q.id) + '">编辑</a> '
                    + '<button class="btn btn-sm btn-danger" data-act="delete" data-id="' + q.id + '">删除</button>'
                    + '</td></tr>';
            });
            $tbody.html(html);
        }

        $('#btnSearch').on('click', function () { state.page = 1; load(); });
        $('#btnReset').on('click', function () {
            $('#typeId, #difficultyMin, #difficultyMax').val('');
            $('#knowledge, #keyword').val('');
            state.page = 1;
            load();
        });
        $('#keyword').on('keydown', function (e) {
            if (e.keyCode === 13) { state.page = 1; load(); }
        });

        $('#checkAll').on('change', function () {
            $('.row-check').prop('checked', $(this).is(':checked'));
        });

        $('#tbody').on('click', 'button[data-act="delete"]', function () {
            var id = $(this).data('id');
            if (!Exam.confirm('确定删除该题目吗？删除后题库中不再显示，已用于试卷的题目不受影响。')) return;
            Exam.post('/teacher/question/delete', { ids: [id] }).then(showDeleteResult);
        });

        function showDeleteResult(data) {
            var deleted = data && data.deleted;
            if (typeof deleted !== 'number' || !Number.isInteger(deleted) || deleted < 0) {
                Exam.warn('未能确认删除数量，请查看刷新后的题库');
            } else if (deleted === 0) {
                Exam.warn('没有删除任何题目');
            } else {
                Exam.success('已删除 ' + deleted + ' 道题目');
            }
            load();
        }

        $('#btnBatchDelete').on('click', function () {
            var ids = $('.row-check:checked').map(function () { return $(this).val(); }).get();
            if (!ids.length) {
                Exam.warn('请先勾选要删除的题目');
                return;
            }
            if (!Exam.confirm('确定删除选中的 ' + ids.length + ' 道题目吗？已用于试卷的题目不受影响。')) return;
            Exam.post('/teacher/question/delete', { ids: ids }).then(showDeleteResult);
        });

        $('#btnExport').on('click', function () {
            var p = filters();
            var qs = $.param(p);
            window.location.href = Exam.url('/teacher/question/export' + (qs ? '?' + qs : ''));
        });

        load();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
