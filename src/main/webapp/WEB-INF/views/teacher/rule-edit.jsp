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
                    <span><c:out value="${empty ruleId ? '新增组卷规则' : '编辑组卷规则'}"/></span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/rule/list">返回列表</a>
                        <button class="btn btn-sm" id="btnValidate">预检</button>
                        <button class="btn btn-primary btn-sm" id="btnSave">保存规则</button>
                    </span>
                </div>
                <div class="card-body">
                    <div id="problemBox" class="alert alert-danger hidden"></div>

                    <div class="form-grid">
                        <div class="form-row">
                            <label for="f_name">规则名称 <span class="text-danger">*</span></label>
                            <input type="text" id="f_name" maxlength="100" placeholder="如：期中考试卷 A"/>
                        </div>
                        <div class="form-row">
                            <label for="f_totalScore">总分 <span class="text-danger">*</span></label>
                            <input type="number" id="f_totalScore" step="0.5" min="0" placeholder="如：100"/>
                            <div class="hint">必须等于各题型「数量 × 分值」之和</div>
                        </div>
                        <div class="form-row">
                            <label for="f_suggestDuration">建议时长（分钟） <span class="text-danger">*</span></label>
                            <input type="number" id="f_suggestDuration" min="1" placeholder="如：90"/>
                        </div>
                    </div>
                    <div class="form-row">
                        <label for="f_description">规则描述</label>
                        <input type="text" id="f_description" maxlength="255" placeholder="选填，≤255 位"/>
                    </div>

                    <div class="card-header mt-16" style="border-bottom:1px solid var(--border);">
                        <span>题库可用题量（实时）</span>
                        <button class="btn btn-sm btn-ghost" id="btnRefreshStat">刷新</button>
                    </div>
                    <div class="stat-grid mt-8" id="statGroup">
                        <div class="stat-card">
                            <div class="label">选择题（单选 + 多选）</div>
                            <div class="value" id="g_choice">0</div>
                        </div>
                        <div class="stat-card">
                            <div class="label">判断题</div>
                            <div class="value" id="g_judge">0</div>
                        </div>
                        <div class="stat-card">
                            <div class="label">主观题</div>
                            <div class="value" id="g_subjective">0</div>
                        </div>
                        <div class="stat-card">
                            <div class="label">题库可用总数</div>
                            <div class="value" id="g_total">0</div>
                        </div>
                    </div>
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>题型</th>
                                <th>答案形态</th>
                                <th class="num">该题型可用题量</th>
                            </tr>
                            </thead>
                            <tbody id="typeStatBody">
                            <tr><td colspan="3" class="empty">加载中…</td></tr>
                            </tbody>
                        </table>
                    </div>

                    <div class="card-header mt-16" style="border-bottom:1px solid var(--border);">
                        <span>规则明细 <span class="text-danger">*</span></span>
                        <button class="btn btn-sm" id="btnAddItem">添加题型</button>
                    </div>
                    <div class="table-wrap mt-8">
                        <table class="table">
                            <thead>
                            <tr>
                                <th style="width:170px;">题型</th>
                                <th style="width:100px;">抽取数量</th>
                                <th style="width:100px;">每题分值</th>
                                <th style="width:90px;">难度下限</th>
                                <th style="width:90px;">难度上限</th>
                                <th style="width:190px;">知识点过滤</th>
                                <th class="num" style="width:100px;">可用题量</th>
                                <th class="num" style="width:90px;">小计</th>
                                <th style="width:70px;">操作</th>
                            </tr>
                            </thead>
                            <tbody id="itemBody">
                            </tbody>
                        </table>
                    </div>
                    <div class="mt-8 text-right">
                        各题型总分合计：<strong id="sumScore">0</strong>
                        <span class="text-muted">（须等于设定的总分）</span>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
    $(function () {
        var ruleId = '<c:out value="${ruleId}"/>';
        var typeOptions = [];

        var FORM_LABEL = { SINGLE: '单选', MULTI: '多选', JUDGE: '判断', TEXT: '文本' };

        function loadStat() {
            return Exam.get('/teacher/rule/bank-stat').then(function (stat) {
                if (!stat) return;
                var g = stat.group || {};
                $('#g_choice').text(g.choice || 0);
                $('#g_judge').text(g.judge || 0);
                $('#g_subjective').text(g.subjective || 0);
                $('#g_total').text(stat.total || 0);

                typeOptions = stat.types || [];
                var html = '';
                if (!typeOptions.length) {
                    html = '<tr><td colspan="3" class="empty">题库中暂无可用题目</td></tr>';
                } else {
                    $.each(typeOptions, function (_, t) {
                        html += '<tr>'
                            + '<td>' + Exam.escape(t.name) + '</td>'
                            + '<td class="mono">' + Exam.escape(t.answerForm)
                            + ' <span class="text-muted">' + Exam.escape(FORM_LABEL[t.answerForm] || '') + '</span></td>'
                            + '<td class="num">' + (t.available || 0) + '</td>'
                            + '</tr>';
                    });
                }
                $('#typeStatBody').html(html);
                refreshTypeSelects();
            });
        }

        function typeSelectHtml(selected) {
            var html = '<select class="i-type" style="width:100%;">';
            html += '<option value="">请选择题型</option>';
            $.each(typeOptions, function (_, t) {
                var sel = (String(t.typeId) === String(selected)) ? ' selected' : '';
                html += '<option value="' + t.typeId + '" data-available="' + (t.available || 0) + '"' + sel + '>'
                    + Exam.escape(t.name) + '（可用 ' + (t.available || 0) + '）</option>';
            });
            return html + '</select>';
        }

        function refreshTypeSelects() {
            $('#itemBody tr').each(function () {
                var $tr = $(this);
                var current = $tr.find('.i-type').val();
                $tr.find('.i-type').replaceWith(typeSelectHtml(current));
            });
        }

        function itemRow(item) {
            item = item || {};
            return '<tr>'
                + '<td>' + typeSelectHtml(item.typeId) + '</td>'
                + '<td><input type="number" class="i-count" min="1" step="1" value="'
                + (item.questionCount == null ? '' : item.questionCount) + '"/></td>'
                + '<td><input type="number" class="i-score" min="0.1" step="0.5" value="'
                + (item.scorePerQuestion == null ? '' : item.scorePerQuestion) + '"/></td>'
                + '<td><input type="number" class="i-min" min="1" max="5" value="'
                + (item.difficultyMin == null ? '' : item.difficultyMin) + '"/></td>'
                + '<td><input type="number" class="i-max" min="1" max="5" value="'
                + (item.difficultyMax == null ? '' : item.difficultyMax) + '"/></td>'
                + '<td><input type="text" class="i-knowledge" maxlength="255" placeholder="逗号分隔，可空" value="'
                + Exam.escape(item.knowledgeFilter || '') + '"/></td>'
                + '<td class="num i-available">-</td>'
                + '<td class="num i-subtotal">0</td>'
                + '<td><button class="btn btn-sm btn-danger" data-act="remove">移除</button></td>'
                + '</tr>';
        }

        function recalc() {
            var sum = 0;
            $('#itemBody tr').each(function () {
                var $tr = $(this);
                var count = parseFloat($tr.find('.i-count').val()) || 0;
                var score = parseFloat($tr.find('.i-score').val()) || 0;
                var sub = count * score;
                $tr.find('.i-subtotal').text(sub);
                sum += sub;
            });
            $('#sumScore').text(sum);
        }

        function collect() {
            var items = [];
            $('#itemBody tr').each(function () {
                var $tr = $(this);
                var typeId = $tr.find('.i-type').val();
                var count = $tr.find('.i-count').val();
                var score = $tr.find('.i-score').val();
                var dMin = $tr.find('.i-min').val();
                var dMax = $tr.find('.i-max').val();
                items.push({
                    typeId: typeId ? parseInt(typeId, 10) : null,
                    questionCount: count === '' ? null : parseInt(count, 10),
                    scorePerQuestion: score === '' ? null : parseFloat(score),
                    difficultyMin: dMin === '' ? null : parseInt(dMin, 10),
                    difficultyMax: dMax === '' ? null : parseInt(dMax, 10),
                    knowledgeFilter: $.trim($tr.find('.i-knowledge').val())
                });
            });
            return {
                id: ruleId ? parseInt(ruleId, 10) : null,
                name: $.trim($('#f_name').val()),
                totalScore: $('#f_totalScore').val() === '' ? null : parseFloat($('#f_totalScore').val()),
                suggestDuration: $('#f_suggestDuration').val() === ''
                    ? null : parseInt($('#f_suggestDuration').val(), 10),
                description: $.trim($('#f_description').val()),
                items: items
            };
        }

        function showProblems(res) {
            var $box = $('#problemBox');
            var msgs = (res && res.messages) || [];
            var problems = (res && res.problems) || [];
            if (!msgs.length && !problems.length) {
                $box.addClass('hidden').html('');
                return;
            }
            var html = '<strong>校验未通过：</strong><ul style="margin:6px 0 0 18px;">';
            $.each(msgs, function (_, m) {
                html += '<li>' + Exam.escape(m) + '</li>';
            });
            $.each(problems, function (_, p) {
                html += '<li>' + Exam.escape(p.typeName) + '：需要 ' + p.required
                    + ' 题，题库当前可用 ' + p.available + ' 题</li>';
            });
            html += '</ul>';
            $box.removeClass('hidden').html(html);
        }

        function applyAvailable(availableByIndex) {
            $('#itemBody tr').each(function (i) {
                var v = availableByIndex ? availableByIndex[i] : null;
                $(this).find('.i-available').text(v == null ? '-' : v);
            });
        }

        function validate(silent) {
            var data = collect();
            return Exam.postJson('/teacher/rule/validate', data, { silent: silent === true })
                .then(function (res) {
                    showProblems(res);
                    applyAvailable(res.availableByIndex);
                    return res;
                });
        }

        function loadDetail() {
            if (!ruleId) {
                $('#itemBody').append(itemRow());
                recalc();
                return;
            }
            Exam.get('/teacher/rule/detail', { id: ruleId }).then(function (rule) {
                $('#f_name').val(rule.name || '');
                $('#f_totalScore').val(rule.totalScore);
                $('#f_suggestDuration').val(rule.suggestDuration);
                $('#f_description').val(rule.description || '');
                var $body = $('#itemBody').empty();
                $.each(rule.items || [], function (_, it) {
                    $body.append(itemRow(it));
                });
                if (!rule.items || !rule.items.length) {
                    $body.append(itemRow());
                }
                recalc();
                $.each(rule.items || [], function (i, it) {
                    $('#itemBody tr').eq(i).find('.i-available').text(it.available == null ? '-' : it.available);
                });
            });
        }

        // ================= 事件 =================

        $('#btnAddItem').on('click', function () {
            $('#itemBody').append(itemRow());
            recalc();
        });

        $('#itemBody').on('click', 'button[data-act="remove"]', function () {
            var $tr = $(this).closest('tr');
            if ($('#itemBody tr').length <= 1) {
                Exam.warn('至少需要一个题型');
                return;
            }
            $tr.remove();
            recalc();
        });

        $('#itemBody').on('change keyup', 'input, select', recalc);

        $('#btnRefreshStat').on('click', function () { loadStat(); });

        $('#btnValidate').on('click', function () {
            validate(false).then(function (res) {
                if (res && res.valid) {
                    Exam.success('校验通过，可以保存');
                    $('#problemBox').addClass('hidden');
                }
            });
        });

        $('#btnSave').on('click', function () {
            var data = collect();
            if (!data.items.length) {
                Exam.warn('至少需要一个题型');
                return;
            }
            $('#btnSave').prop('disabled', true);
            var req = Exam.postJson('/teacher/rule/save', data, { silent: true });
            req.then(function () {
                Exam.success(ruleId ? '规则已保存' : '规则创建成功');
                window.location.href = Exam.url('/teacher/rule/list');
            }, function (res) {
                showProblems(res && res.data ? res.data : { messages: [res.message || '保存失败'] });
            });
            req.always(function () {
                $('#btnSave').prop('disabled', false);
            });
        });

        loadStat().then(loadDetail);
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
