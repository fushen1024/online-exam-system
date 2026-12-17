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
                    <span><c:out value="${empty questionId ? '新增题目' : '编辑题目'}"/></span>
                    <a class="btn btn-sm" href="${ctx}/teacher/question/list">返回列表</a>
                </div>
                <div class="card-body">
                    <input type="hidden" id="questionId" value="${questionId}"/>

                    <div class="form-row">
                        <label for="typeId">题型</label>
                        <select id="typeId">
                            <c:forEach var="t" items="${types}">
                                <option value="${t.id}" data-form="${t.answerForm}">
                                    <c:out value="${t.name}"/>（<c:out value="${t.answerForm}"/>）
                                </option>
                            </c:forEach>
                        </select>
                        <div class="hint" id="formHint"></div>
                    </div>

                    <div class="form-row">
                        <label for="stem">题干</label>
                        <textarea id="stem" maxlength="5000" placeholder="请输入题干，不超过 5000 字符"></textarea>
                    </div>

                    <div class="form-row" id="optionsRow">
                        <label>选项与正确答案</label>
                        <div id="optionList"></div>
                        <div class="mt-8">
                            <button class="btn btn-sm" id="btnAddOption">添加选项</button>
                            <span class="hint" id="optionHint"></span>
                        </div>
                    </div>

                    <div class="form-row" id="judgeRow">
                        <label>正确答案</label>
                        <label class="nowrap" style="display:inline-block;margin-right:16px;">
                            <input type="radio" name="judge" value="T"/> 正确（T）
                        </label>
                        <label class="nowrap" style="display:inline-block;">
                            <input type="radio" name="judge" value="F"/> 错误（F）
                        </label>
                    </div>

                    <div class="form-row" id="textRow">
                        <label for="referenceAnswer">参考答案</label>
                        <textarea id="referenceAnswer" maxlength="5000" placeholder="主观题参考答案，参考答案与评分标准至少填一项"></textarea>
                    </div>

                    <div class="form-row" id="rubricRow">
                        <label for="rubric">评分标准</label>
                        <textarea id="rubric" maxlength="5000" placeholder="如：答出控制反转概念得 4 分；说明容器管理对象生命周期得 3 分"></textarea>
                    </div>

                    <div class="form-grid">
                        <div class="form-row">
                            <label for="difficulty">难度</label>
                            <select id="difficulty">
                                <option value="1">1 - 很简单</option>
                                <option value="2">2 - 简单</option>
                                <option value="3" selected>3 - 中等</option>
                                <option value="4">4 - 困难</option>
                                <option value="5">5 - 很困难</option>
                            </select>
                        </div>
                        <div class="form-row">
                            <label for="defaultScore">默认分值</label>
                            <input type="number" id="defaultScore" min="0.1" step="0.5" value="1"/>
                        </div>
                        <div class="form-row">
                            <label for="knowledge">知识点</label>
                            <input type="text" id="knowledge" maxlength="100" placeholder="不超过 100 字符"/>
                        </div>
                    </div>

                    <div class="form-row">
                        <label for="analysis">解析</label>
                        <textarea id="analysis" maxlength="5000" placeholder="选填，不超过 5000 字符"></textarea>
                    </div>

                    <div class="mt-16">
                        <button class="btn btn-primary" id="btnSave">保存</button>
                        <a class="btn" href="${ctx}/teacher/question/list">取消</a>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
    $(function () {
        var questionId = $('#questionId').val();
        var MIN_SINGLE = 2, MIN_MULTI = 3, MAX_OPTIONS = 10;

        function currentForm() {
            return $('#typeId option:selected').data('form') || 'SINGLE';
        }

        function letterOf(index) {
            return String.fromCharCode(65 + index);
        }

        function rebuildLabels() {
            $('#optionList .option-row').each(function (i) {
                $(this).find('.opt-label').text(letterOf(i));
                $(this).find('.opt-correct').val(letterOf(i));
            });
        }

        function optionRowHtml(label, content, checked) {
            return '<div class="form-inline option-row mb-8">'
                + '<span class="opt-label tag tag-primary" style="min-width:28px;text-align:center;">' + label + '</span>'
                + '<input type="checkbox" class="opt-correct" value="' + label + '"' + (checked ? ' checked' : '') + '/>'
                + '<input type="text" class="opt-content" maxlength="1000" style="flex:1;" placeholder="选项内容" value="' + Exam.escape(content || '') + '"/>'
                + '<button class="btn btn-sm btn-ghost opt-remove">移除</button>'
                + '</div>';
        }

        function addOption(content, checked) {
            var $list = $('#optionList');
            var index = $list.find('.option-row').length;
            if (index >= MAX_OPTIONS) {
                Exam.warn('选项最多 ' + MAX_OPTIONS + ' 个');
                return;
            }
            $list.append(optionRowHtml(letterOf(index), content, checked));
        }

        function applyForm() {
            var form = currentForm();
            var isChoice = form === 'SINGLE' || form === 'MULTI';
            $('#optionsRow').toggle(isChoice);
            $('#judgeRow').toggle(form === 'JUDGE');
            $('#textRow, #rubricRow').toggle(form === 'TEXT');

            var hint = {
                SINGLE: '单选题：2–10 个选项，恰好勾选 1 个正确答案',
                MULTI: '多选题：3–10 个选项，至少勾选 2 个正确答案',
                JUDGE: '判断题：无需选项，选择正确或错误',
                TEXT: '主观题：无需选项与答案，参考答案与评分标准至少填一项'
            }[form] || '';
            $('#formHint').text(hint);

            if (isChoice) {
                var min = form === 'SINGLE' ? MIN_SINGLE : MIN_MULTI;
                var count = $('#optionList .option-row').length;
                while (count < min) {
                    addOption('', false);
                    count++;
                }
                $('#optionHint').text('当前 ' + count + ' 个选项');
            }
        }

        $('#btnAddOption').on('click', function () { addOption('', false); rebuildLabels(); applyForm(); });

        $('#optionList').on('click', '.opt-remove', function () {
            $(this).closest('.option-row').remove();
            rebuildLabels();
            applyForm();
        });

        $('#typeId').on('change', function () {
            $('#optionList').empty();
            applyForm();
        });

        function collect() {
            var form = currentForm();
            var data = {
                typeId: $('#typeId').val(),
                stem: $('#stem').val(),
                difficulty: parseInt($('#difficulty').val(), 10),
                defaultScore: parseFloat($('#defaultScore').val()),
                knowledge: $.trim($('#knowledge').val()),
                analysis: $('#analysis').val()
            };

            if (form === 'SINGLE' || form === 'MULTI') {
                var options = [];
                var answers = [];
                $('#optionList .option-row').each(function () {
                    var label = $(this).find('.opt-label').text();
                    options.push({ label: label, content: $(this).find('.opt-content').val() });
                    if ($(this).find('.opt-correct').is(':checked')) {
                        answers.push(label);
                    }
                });
                data.options = options;
                data.answer = answers.join(',');
            } else if (form === 'JUDGE') {
                data.answer = $('input[name="judge"]:checked').val() || '';
            } else {
                data.referenceAnswer = $('#referenceAnswer').val();
                data.rubric = $('#rubric').val();
            }
            return data;
        }

        $('#btnSave').on('click', function () {
            var data = collect();
            if (!$.trim(data.stem)) {
                Exam.warn('请填写题干');
                return;
            }
            var url = questionId ? '/teacher/question/update' : '/teacher/question/create';
            if (questionId) data.id = questionId;

            $('#btnSave').prop('disabled', true);
            Exam.post(url, data).then(function () {
                Exam.success(questionId ? '题目已保存' : '题目已创建');
                setTimeout(function () {
                    window.location.href = Exam.url('/teacher/question/list');
                }, 600);
            }).always(function () { $('#btnSave').prop('disabled', false); });
        });

        // 初始化
        if (questionId) {
            Exam.get('/teacher/question/detail', { id: questionId }).then(function (q) {
                $('#typeId').val(q.typeId);
                $('#stem').val(q.stem || '');
                $('#difficulty').val(q.difficulty || 3);
                $('#defaultScore').val(q.defaultScore == null ? 1 : q.defaultScore);
                $('#knowledge').val(q.knowledge || '');
                $('#analysis').val(q.analysis || '');
                $('#referenceAnswer').val(q.referenceAnswer || '');
                $('#rubric').val(q.rubric || '');

                var correct = (q.answer || '').split(',');
                $('#optionList').empty();
                $.each(q.options || [], function (_, o) {
                    addOption(o.content, correct.indexOf(o.label) >= 0);
                });
                if (q.answerForm === 'JUDGE') {
                    $('input[name="judge"][value="' + Exam.escape(q.answer || '') + '"]').prop('checked', true);
                }
                applyForm();
            });
        } else {
            applyForm();
        }
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
