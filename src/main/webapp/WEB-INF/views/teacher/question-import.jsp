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
                    <span>题库 JSON 导入</span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/question/list">返回题库</a>
                        <a class="btn btn-sm" href="${ctx}/teacher/question/export">下载示例模板</a>
                    </span>
                </div>
                <div class="card-body">
                    <div class="alert alert-info mb-16">
                        上传 UTF-8 编码的 <code>.json</code> 文件（不超过 20MB），系统先解析校验并生成预览，
                        <strong>确认后才会入库</strong>。与已有题目重复的题目会被跳过，不算失败。
                    </div>

                    <div class="form-row">
                        <label for="file">选择文件</label>
                        <input type="file" id="file" accept=".json,application/json"/>
                        <div class="hint">格式版本 schemaVersion 必须为 1.0；可先导出题库作为模板</div>
                    </div>

                    <div>
                        <button class="btn btn-primary" id="btnUpload">上传并校验</button>
                    </div>

                    <div id="report" class="hidden mt-24">
                        <div class="stat-grid" id="statGrid"></div>
                        <div class="alert" id="summary"></div>

                        <div class="card mb-16">
                            <div class="card-header"><span>涉及的题型</span></div>
                            <div class="card-body">
                                <div class="table-wrap">
                                    <table class="table">
                                        <thead>
                                        <tr>
                                            <th>题型名称</th>
                                            <th style="width:110px;">答案形态</th>
                                            <th class="num" style="width:90px;">题目数</th>
                                            <th style="width:120px;">是否已存在</th>
                                            <th style="width:120px;">确认时新建</th>
                                        </tr>
                                        </thead>
                                        <tbody id="typesBody"></tbody>
                                    </table>
                                </div>
                            </div>
                        </div>

                        <div class="card mb-16 hidden" id="errorCard">
                            <div class="card-header"><span>校验失败明细</span></div>
                            <div class="card-body">
                                <div class="table-wrap">
                                    <table class="table">
                                        <thead>
                                        <tr>
                                            <th class="num" style="width:70px;">行号</th>
                                            <th style="width:120px;">字段</th>
                                            <th>原因</th>
                                            <th style="width:240px;">题干</th>
                                        </tr>
                                        </thead>
                                        <tbody id="errorBody"></tbody>
                                    </table>
                                </div>
                            </div>
                        </div>

                        <div class="card mb-16 hidden" id="dupCard">
                            <div class="card-header"><span>重复题目（将被跳过）</span></div>
                            <div class="card-body">
                                <div class="table-wrap">
                                    <table class="table">
                                        <thead>
                                        <tr>
                                            <th class="num" style="width:70px;">行号</th>
                                            <th>题干</th>
                                            <th style="width:150px;">已有题目 ID</th>
                                            <th style="width:110px;">来源</th>
                                        </tr>
                                        </thead>
                                        <tbody id="dupBody"></tbody>
                                    </table>
                                </div>
                            </div>
                        </div>

                        <div class="card mb-16 hidden" id="previewCard">
                            <div class="card-header"><span>可导入题目预览（前 20 条）</span></div>
                            <div class="card-body">
                                <div class="table-wrap">
                                    <table class="table">
                                        <thead>
                                        <tr>
                                            <th class="num" style="width:70px;">行号</th>
                                            <th style="width:130px;">题型</th>
                                            <th>题干</th>
                                            <th style="width:110px;">答案</th>
                                            <th class="num" style="width:70px;">难度</th>
                                        </tr>
                                        </thead>
                                        <tbody id="previewBody"></tbody>
                                    </table>
                                </div>
                            </div>
                        </div>

                        <div class="mt-16">
                            <button class="btn btn-primary" id="btnConfirm">确认入库</button>
                            <button class="btn" id="btnCancel">重新选择文件</button>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
    $(function () {
        var currentImportId = null;

        function statCard(label, value, cls) {
            return '<div class="stat-card"><div class="label">' + label + '</div>'
                + '<div class="value ' + (cls || '') + '">' + value + '</div></div>';
        }

        function renderReport(d) {
            currentImportId = d.importId;
            $('#report').removeClass('hidden');

            $('#statGrid').html(
                statCard('题目总数', d.total || 0)
                + statCard('可导入', d.valid || 0, 'text-success')
                + statCard('重复跳过', d.duplicate || 0, 'text-warning')
                + statCard('校验失败', d.invalid || 0, 'text-danger')
            );

            var $summary = $('#summary');
            $summary.removeClass('alert-success alert-warning alert-danger');
            if (d.invalid > 0) {
                $summary.addClass('alert-danger');
            } else if (d.duplicate > 0) {
                $summary.addClass('alert-warning');
            } else {
                $summary.addClass('alert-success');
            }
            $summary.text((d.summary || '') + '。预览结果 ' + (d.expireAt ? '有效期至 ' + Exam.formatTime(d.expireAt) : '') + '。');

            // 题型
            var typeHtml = '';
            $.each(d.types || [], function (_, t) {
                typeHtml += '<tr>'
                    + '<td>' + Exam.escape(t.typeName) + '</td>'
                    + '<td class="mono">' + Exam.escape(t.answerForm || '-') + '</td>'
                    + '<td class="num">' + (t.count || 0) + '</td>'
                    + '<td>' + (t.existing ? '<span class="tag tag-success">已存在</span>' : '<span class="tag">不存在</span>') + '</td>'
                    + '<td>' + (t.willCreate ? '<span class="tag tag-warning">将新建</span>' : '<span class="tag">否</span>') + '</td>'
                    + '</tr>';
            });
            $('#typesBody').html(typeHtml || '<tr><td colspan="5" class="empty">没有可导入的题目</td></tr>');

            // 错误
            var errors = d.errors || [];
            $('#errorCard').toggleClass('hidden', errors.length === 0);
            var errHtml = '';
            $.each(errors, function (_, e) {
                errHtml += '<tr>'
                    + '<td class="num">' + e.row + '</td>'
                    + '<td class="mono">' + Exam.escape(e.field || '-') + '</td>'
                    + '<td class="text-danger">' + Exam.escape(e.reason || '') + '</td>'
                    + '<td class="ellipsis">' + Exam.escape(e.stem || '-') + '</td>'
                    + '</tr>';
            });
            if (d.errorsTruncated) {
                errHtml += '<tr><td colspan="4" class="text-muted">仅显示前 200 条错误</td></tr>';
            }
            $('#errorBody').html(errHtml);

            // 重复
            var dups = d.duplicates || [];
            $('#dupCard').toggleClass('hidden', dups.length === 0);
            var dupHtml = '';
            $.each(dups, function (_, x) {
                dupHtml += '<tr>'
                    + '<td class="num">' + x.row + '</td>'
                    + '<td class="ellipsis">' + Exam.escape(x.stem || '') + '</td>'
                    + '<td class="num">' + (x.existingQuestionId == null ? '—' : x.existingQuestionId) + '</td>'
                    + '<td>' + (x.source === 'FILE' ? '<span class="tag tag-warning">文件内重复</span>'
                        : '<span class="tag">题库已有</span>') + '</td>'
                    + '</tr>';
            });
            if (d.duplicatesTruncated) {
                dupHtml += '<tr><td colspan="4" class="text-muted">仅显示前 200 条重复题目</td></tr>';
            }
            $('#dupBody').html(dupHtml);

            // 预览
            var preview = d.preview || [];
            $('#previewCard').toggleClass('hidden', preview.length === 0);
            var pvHtml = '';
            $.each(preview, function (_, p) {
                pvHtml += '<tr>'
                    + '<td class="num">' + p.row + '</td>'
                    + '<td class="nowrap">' + Exam.escape(p.typeName || '') + '</td>'
                    + '<td class="ellipsis">' + Exam.escape(p.stem || '') + '</td>'
                    + '<td class="mono nowrap">' + Exam.escape(p.answer || '—') + '</td>'
                    + '<td class="num">' + (p.difficulty == null ? '-' : p.difficulty) + '</td>'
                    + '</tr>';
            });
            $('#previewBody').html(pvHtml);

            $('#btnConfirm').prop('disabled', (d.valid || 0) === 0);
        }

        $('#btnUpload').on('click', function () {
            var fileEl = document.getElementById('file');
            if (!fileEl.files || !fileEl.files.length) {
                Exam.warn('请选择要导入的 JSON 文件');
                return;
            }
            var form = new FormData();
            form.append('file', fileEl.files[0]);

            $('#btnUpload').prop('disabled', true).text('校验中…');
            Exam.post('/teacher/question/import', form).then(function (d) {
                renderReport(d);
            }).always(function () {
                $('#btnUpload').prop('disabled', false).text('上传并校验');
            });
        });

        $('#btnConfirm').on('click', function () {
            if (!currentImportId) return;
            if (!Exam.confirm('确认将可导入的题目入库吗？入库后不可撤销。')) return;
            $('#btnConfirm').prop('disabled', true);
            Exam.post('/teacher/question/import/confirm', { importId: currentImportId }).then(function (r) {
                var msg = '成功入库 ' + (r.inserted || 0) + ' 道题目';
                if (r.skippedDuplicate) msg += '，跳过重复 ' + r.skippedDuplicate + ' 道';
                if (r.createdTypes && r.createdTypes.length) {
                    msg += '，新建题型：' + r.createdTypes.join('、');
                }
                Exam.success(msg);
                currentImportId = null;
                $('#report').addClass('hidden');
                $('#file').val('');
                setTimeout(function () {
                    window.location.href = Exam.url('/teacher/question/list');
                }, 1200);
            }).always(function () { $('#btnConfirm').prop('disabled', false); });
        });

        $('#btnCancel').on('click', function () {
            currentImportId = null;
            $('#report').addClass('hidden');
            $('#file').val('');
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
