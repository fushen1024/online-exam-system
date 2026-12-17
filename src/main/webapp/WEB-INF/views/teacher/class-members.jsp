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
                    <span>班级成员</span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/class/list">返回列表</a>
                        <button class="btn btn-sm btn-primary" id="btnImport">批量导入名单</button>
                    </span>
                </div>
                <div class="card-body">
                    <div class="form-inline mb-16">
                        <span>班级：<strong><c:out value="${classInfo.name}"/></strong></span>
                        <span class="text-muted">班级码：<span class="mono"><c:out value="${classInfo.classCode}"/></span></span>
                        <span class="text-muted">学生数：<span id="memberTotal">-</span></span>
                    </div>

                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>学号</th>
                                <th>姓名</th>
                                <th>加入时间</th>
                                <th class="nowrap">操作</th>
                            </tr>
                            </thead>
                            <tbody id="tbody">
                            <tr><td colspan="4" class="empty">加载中…</td></tr>
                            </tbody>
                        </table>
                    </div>
                    <div class="pagination" id="pagination"></div>
                </div>
            </div>
        </div>
    </div>
</div>

<!-- 批量导入学生名单 -->
<div class="modal-mask" id="importModal">
    <div class="modal modal-lg">
        <div class="modal-header">
            <span>批量导入学生名单</span>
            <button class="modal-close">&times;</button>
        </div>
        <div class="modal-body">
            <div class="form-row">
                <label for="importFile">CSV 文件</label>
                <input type="file" id="importFile" accept=".csv,text/csv"/>
                <div class="hint">每行格式：学号,姓名（UTF-8 或 GBK 编码均可）。仅可导入已注册的学生账号；未注册的行会单独提示。</div>
            </div>
            <div id="importResult" class="hidden"></div>
        </div>
        <div class="modal-footer">
            <button class="btn" onclick="Exam.closeModal('importModal')">关闭</button>
            <button class="btn btn-primary" id="btnDoImport">开始导入</button>
        </div>
    </div>
</div>

<script>
    $(function () {
        var classId = '${classInfo.id}';
        var state = { page: 1, size: 10 };

        function load() {
            Exam.get('/teacher/class/members/page', { classId: classId, page: state.page, size: state.size })
                .then(function (d) {
                    $('#memberTotal').text(d.total || 0);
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
                $tbody.html('<tr><td colspan="4" class="empty">班级暂无学生，可点击「批量导入名单」或让学生凭班级码加入</td></tr>');
                return;
            }
            var html = '';
            $.each(list, function (_, m) {
                html += '<tr>'
                    + '<td class="mono">' + Exam.escape(m.studentNo || m.username || '') + '</td>'
                    + '<td>' + Exam.escape(m.realName || '') + '</td>'
                    + '<td class="nowrap">' + Exam.escape(Exam.formatTime(m.joinedAt)) + '</td>'
                    + '<td class="nowrap">'
                    + '<button class="btn btn-sm btn-danger" data-act="remove" data-sid="' + m.studentId + '" data-name="' + Exam.escape(m.realName || '') + '">移除</button>'
                    + '</td></tr>';
            });
            $tbody.html(html);
        }

        $('#tbody').on('click', 'button[data-act="remove"]', function () {
            var $btn = $(this);
            if (!Exam.confirm('确定将「' + $btn.data('name') + '」移出本班级吗？')) return;
            Exam.post('/teacher/class/remove-member', {
                classId: classId,
                studentId: $btn.data('sid')
            }).then(function () {
                Exam.success('已移除该成员');
                load();
            });
        });

        $('#btnImport').on('click', function () {
            $('#importFile').val('');
            $('#importResult').addClass('hidden').empty();
            Exam.openModal('importModal');
        });

        $('#btnDoImport').on('click', function () {
            var fileInput = document.getElementById('importFile');
            if (!fileInput.files || !fileInput.files.length) {
                Exam.warn('请选择 CSV 文件');
                return;
            }
            var fd = new FormData();
            fd.append('classId', classId);
            fd.append('file', fileInput.files[0]);

            $('#btnDoImport').prop('disabled', true);
            Exam.post('/teacher/class/import-students', fd).then(function (r) {
                renderReport(r);
                load();
            }).always(function () { $('#btnDoImport').prop('disabled', false); });
        });

        function renderReport(r) {
            if (!r) return;
            var html = '<div class="alert alert-success">'
                + '共解析 ' + (r.total || 0) + ' 行：新建账号 ' + (r.createdCount || 0)
                + ' 个，账号已存在 ' + (r.existedCount || 0)
                + ' 个，成功加入班级 ' + (r.joinedCount || 0)
                + ' 人，已在班级中跳过 ' + (r.skippedCount || 0)
                + ' 人，失败 ' + (r.failedCount || 0) + ' 行。'
                + '</div>';
            if (r.failedRows && r.failedRows.length) {
                html += '<div class="table-wrap"><table class="table">'
                    + '<thead><tr><th class="num">行号</th><th>学号</th><th>失败原因</th></tr></thead><tbody>';
                $.each(r.failedRows, function (_, f) {
                    html += '<tr><td class="num">' + f.row + '</td>'
                        + '<td class="mono">' + Exam.escape(f.studentNo || '') + '</td>'
                        + '<td class="text-danger">' + Exam.escape(f.reason || '') + '</td></tr>';
                });
                html += '</tbody></table></div>';
            }
            $('#importResult').html(html).removeClass('hidden');
        }

        load();
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
