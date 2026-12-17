<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><%@ include file="/WEB-INF/views/common/head.jsp" %>
    <style>
        .pre { white-space: pre-wrap; word-break: break-word; }
        .ai-box { background: #f8fafd; border: 1px dashed #c6ccd4; border-radius: 6px; padding: 10px 12px; }
    </style>
</head>
<body>
<div class="layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jsp" %>
    <div class="main">
        <%@ include file="/WEB-INF/views/common/topbar.jsp" %>
        <div class="content">

            <div class="card">
                <div class="card-header">
                    <span>答卷复核</span>
                    <span class="btn-group">
                        <a class="btn btn-sm" href="${ctx}/teacher/grade/list?examId=${detail.examId}">返回成绩列表</a>
                    </span>
                </div>
                <div class="card-body">
                    <div class="stat-grid">
                        <div class="stat-card">
                            <div class="label">考试</div>
                            <div class="value" style="font-size:16px;"><c:out value="${detail.examTitle}"/></div>
                            <div class="sub">试卷编号：<c:out value="${detail.paperNo}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">学生</div>
                            <div class="value" style="font-size:16px;"><c:out value="${detail.realName}"/></div>
                            <div class="sub">学号：<c:out value="${detail.studentNo}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">客观分</div>
                            <div class="value"><c:out value="${detail.objectiveScore}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">主观分</div>
                            <div class="value"><c:out value="${detail.subjectiveScore}"/></div>
                        </div>
                        <div class="stat-card">
                            <div class="label">总分 / 满分</div>
                            <div class="value"><c:out value="${detail.totalScore}"/> / <c:out value="${detail.fullScore}"/></div>
                            <div class="sub">切屏次数：<c:out value="${detail.switchCount}"/></div>
                        </div>
                    </div>

                    <c:if test="${not empty llmAvailable and not llmAvailable}">
                        <div class="alert alert-warning">
                            未配置大模型服务：「重新批改」不可用，可直接人工评分并复核。
                        </div>
                    </c:if>
                    <c:if test="${detail.ungradedCount > 0}">
                        <div class="alert alert-info">
                            仍有 <c:out value="${detail.ungradedCount}"/> 道主观题未给出最终分。
                        </div>
                    </c:if>
                </div>
            </div>

            <c:forEach var="q" items="${detail.questions}">
                <div class="card question-card" data-id="${q.paperQuestionId}">
                    <div class="card-header">
                        <span>
                            第 <c:out value="${q.sortOrder}"/> 题 · <c:out value="${q.typeName}"/>
                            （满分 <c:out value="${q.score}"/>）
                        </span>
                        <span>
                            <c:if test="${q.subjective}">
                                <c:choose>
                                    <c:when test="${q.teacherReviewed == 1}"><span class="tag tag-primary">已复核</span></c:when>
                                    <c:when test="${q.pending}"><span class="tag tag-warning">待人工批改</span></c:when>
                                    <c:otherwise><span class="tag tag-success">已批改</span></c:otherwise>
                                </c:choose>
                            </c:if>
                            <c:if test="${not q.subjective}">
                                <c:choose>
                                    <c:when test="${q.isCorrect == 1}"><span class="tag tag-success">正确</span></c:when>
                                    <c:otherwise><span class="tag tag-danger">错误</span></c:otherwise>
                                </c:choose>
                            </c:if>
                        </span>
                    </div>
                    <div class="card-body">
                        <div class="form-row">
                            <label>题干</label>
                            <div class="pre"><c:out value="${q.stem}"/></div>
                        </div>

                        <c:if test="${not empty q.optionsSnapshot}">
                            <div class="form-row">
                                <label>选项</label>
                                <div class="options" data-options="<c:out value='${q.optionsSnapshot}'/>"></div>
                            </div>
                        </c:if>

                        <c:choose>
                            <%-- ================= 客观题 ================= --%>
                            <c:when test="${not q.subjective}">
                                <div class="form-row">
                                    <label>学生作答</label>
                                    <div class="pre mono"><c:out value="${empty q.answerChoice ? '（未作答）' : q.answerChoice}"/></div>
                                </div>
                                <div class="form-row">
                                    <label>正确答案</label>
                                    <div class="pre mono"><c:out value="${q.answerSnapshot}"/></div>
                                </div>
                                <div class="form-row">
                                    <label>得分</label>
                                    <div><c:out value="${q.gotScore}"/> / <c:out value="${q.score}"/></div>
                                </div>
                                <c:if test="${not empty q.analysisSnapshot}">
                                    <div class="form-row">
                                        <label>解析</label>
                                        <div class="pre"><c:out value="${q.analysisSnapshot}"/></div>
                                    </div>
                                </c:if>
                            </c:when>

                            <%-- ================= 主观题 ================= --%>
                            <c:otherwise>
                                <div class="form-row">
                                    <label>参考答案</label>
                                    <div class="pre"><c:out value="${empty q.referenceSnapshot ? '（未提供参考答案）' : q.referenceSnapshot}"/></div>
                                </div>
                                <div class="form-row">
                                    <label>评分标准</label>
                                    <div class="pre"><c:out value="${empty q.rubricSnapshot ? '按要点完整性与表述准确性评分' : q.rubricSnapshot}"/></div>
                                </div>
                                <div class="form-row">
                                    <label>学生作答</label>
                                    <div class="pre"><c:out value="${empty q.answerText ? '（未作答）' : q.answerText}"/></div>
                                </div>

                                <div class="form-row">
                                    <label>模型建议 <span class="tag tag-primary">AI 建议</span></label>
                                    <div class="ai-box">
                                        <c:choose>
                                            <c:when test="${q.aiScore != null}">
                                                <div>建议分：<strong><c:out value="${q.aiScore}"/></strong>
                                                    / <c:out value="${q.score}"/></div>
                                                <div class="pre"><c:out value="${q.aiComment}"/></div>
                                            </c:when>
                                            <c:otherwise>
                                                <div class="text-muted">模型尚未给出建议分</div>
                                            </c:otherwise>
                                        </c:choose>
                                    </div>
                                </div>

                                <div class="form-row">
                                    <label>最终分（0 ~ <c:out value="${q.score}"/>）</label>
                                    <input type="number" class="got-score" step="0.1" min="0"
                                           max="<c:out value='${q.score}'/>"
                                           value="<c:out value='${q.defaultScore}'/>"
                                           style="width:160px;"/>
                                </div>
                                <div class="form-row">
                                    <label>教师评语</label>
                                    <textarea class="teacher-comment" maxlength="500"><c:out value="${q.defaultComment}"/></textarea>
                                </div>

                                <div class="form-inline">
                                    <button class="btn btn-primary btn-act" data-act="save">保存复核</button>
                                    <button class="btn btn-act" data-act="adopt"
                                            <c:if test="${q.aiScore == null}">disabled</c:if>>采纳 AI 建议</button>
                                    <button class="btn btn-act" data-act="zero">清零</button>
                                    <button class="btn btn-act" data-act="regrade"
                                            <c:if test="${q.teacherReviewed == 1}">disabled</c:if>
                                            <c:if test="${empty llmAvailable or not llmAvailable}">disabled</c:if>>重新批改</button>
                                    <button class="btn btn-danger btn-act" data-act="cancel"
                                            <c:if test="${q.teacherReviewed != 1}">disabled</c:if>>撤销复核</button>
                                    <span class="text-muted status-text"></span>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </c:forEach>

        </div>
    </div>
</div>

<script>
    $(function () {
        // 渲染选项快照
        $('.options').each(function () {
            var raw = $(this).data('options');
            if (!raw) return;
            try {
                var list = typeof raw === 'string' ? JSON.parse(raw) : raw;
                var html = '';
                $.each(list, function (_, opt) {
                    html += '<div class="pre mono">' + Exam.escape(opt.label) + '. ' + Exam.escape(opt.content) + '</div>';
                });
                $(this).html(html);
            } catch (e) {
                $(this).text(String(raw));
            }
        });

        var draftChecks = [];
        var requestsPending = 0;
        var refreshNeeded = false;

        function hasDrafts() {
            return draftChecks.some(function (check) { return check(); });
        }

        function refreshWhenSafe() {
            if (!refreshNeeded || requestsPending || hasDrafts()) return;
            refreshNeeded = false;
            window.location.reload();
        }

        window.addEventListener('beforeunload', function (event) {
            if (requestsPending || hasDrafts()) {
                event.preventDefault();
                event.returnValue = '';
            }
        });

        $('.question-card').each(function () {
            var $card = $(this);
            var paperQuestionId = $card.data('id');
            var $score = $card.find('.got-score');
            var $comment = $card.find('.teacher-comment');
            var $status = $card.find('.status-text');
            var savedScore = $score.val();
            var savedComment = $comment.val();
            var pending = false;
            var updated = false;

            function isDirty() {
                return $score.val() !== savedScore || $comment.val() !== savedComment;
            }
            draftChecks.push(isDirty);

            function draftChanged() {
                $status.text(isDirty() ? '有未保存改动' : '');
                refreshWhenSafe();
            }
            $score.on('input change', draftChanged);
            $comment.on('input change', draftChanged);

            function postAction(path, payload, options, onSuccess) {
                pending = true;
                requestsPending++;
                var $buttons = $card.find('.btn-act:not(:disabled)').prop('disabled', true);
                $score.prop('disabled', true);
                $comment.prop('disabled', true);
                $status.text('处理中…');
                Exam.post(path, payload, options).then(function (result) {
                    onSuccess(result);
                    updated = true;
                    refreshNeeded = true;
                    $status.text('操作完成，保存其他未保存的题目后会刷新页面。');
                }).always(function () {
                    pending = false;
                    requestsPending--;
                    if (!updated) {
                        $buttons.prop('disabled', false);
                        $score.prop('disabled', false);
                        $comment.prop('disabled', false);
                        $status.text(isDirty() ? '有未保存改动' : '');
                    }
                    refreshWhenSafe();
                });
            }

            $card.find('.btn-act').on('click', function () {
                if (pending || updated) return;
                var act = $(this).data('act');
                var payload = { paperQuestionId: paperQuestionId };
                if (act === 'zero') {
                    $score.val('0');
                    draftChanged();
                    return;
                }
                if (act === 'save' || act === 'adopt') {
                    var score = $.trim(act === 'adopt' ? $card.find('.ai-box strong').text() : $score.val());
                    if (score === '') {
                        Exam.warn(act === 'adopt' ? '没有可采纳的 AI 建议分' : '请填写最终分');
                        return;
                    }
                    payload.gotScore = score;
                    payload.comment = $.trim($comment.val());
                    postAction('/teacher/grade/review', payload, {}, function () {
                        $score.val(score);
                        savedScore = $score.val();
                        savedComment = $comment.val();
                        Exam.success(act === 'adopt' ? '已采纳 AI 建议并复核' : '已保存复核结果');
                    });
                    return;
                }
                if (isDirty()) {
                    Exam.warn('本题有未保存的改动，请先保存或恢复原值，再执行其他操作。');
                    return;
                }
                if (act === 'regrade' && Exam.confirm('将重新调用大模型批改该题，确定继续吗？')) {
                    postAction('/teacher/grade/llm-one', payload, { timeout: 120000 }, function (result) {
                        Exam.success('重新批改完成，AI 建议分：' + (result ? result.aiScore : ''));
                    });
                } else if (act === 'cancel' && Exam.confirm('撤销复核后该题可重新批改，确定撤销吗？')) {
                    postAction('/teacher/grade/review/cancel', payload, {}, function () {
                        Exam.success('已撤销复核');
                    });
                }
            });
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
