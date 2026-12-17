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
                <div class="card-header">加入班级</div>
                <div class="card-body">
                    <div class="form-inline">
                        <input type="text" id="classCode" maxlength="6" placeholder="请输入 6 位班级码"
                               style="width:220px;text-transform:uppercase;"/>
                        <button class="btn btn-primary" id="btnJoin">加入</button>
                        <span class="text-muted">班级码由任课教师提供</span>
                    </div>
                </div>
            </div>

            <div class="card">
                <div class="card-header">
                    <span>我的班级</span>
                    <span class="text-muted">共 ${fn:length(classes)} 个</span>
                </div>
                <div class="card-body">
                    <div class="table-wrap">
                        <table class="table">
                            <thead>
                            <tr>
                                <th>班级名称</th>
                                <th>班级码</th>
                                <th>任课教师</th>
                                <th class="num">班级人数</th>
                                <th>加入时间</th>
                                <th class="nowrap">操作</th>
                            </tr>
                            </thead>
                            <tbody>
                            <c:choose>
                                <c:when test="${empty classes}">
                                    <tr>
                                        <td colspan="6" class="empty">您还没有加入任何班级</td>
                                    </tr>
                                </c:when>
                                <c:otherwise>
                                    <c:forEach items="${classes}" var="c">
                                        <tr>
                                            <td><c:out value="${c.name}"/></td>
                                            <td class="mono"><c:out value="${c.classCode}"/></td>
                                            <td><c:out value="${c.teacherName}"/></td>
                                            <td class="num">${c.studentCount}</td>
                                            <td class="nowrap">${fn:replace(c.joinedAt, 'T', ' ')}</td>
                                            <td class="nowrap">
                                                <button class="btn btn-sm btn-danger" data-act="quit"
                                                        data-id="${c.id}" data-name="<c:out value='${c.name}'/>">退出班级</button>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                </c:otherwise>
                            </c:choose>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
    $(function () {
        $('#btnJoin').on('click', function () {
            var code = $.trim($('#classCode').val()).toUpperCase();
            if (!code) {
                Exam.warn('请输入班级码');
                return;
            }
            $('#btnJoin').prop('disabled', true);
            Exam.post('/student/class/join', { classCode: code }).then(function (d) {
                if (d && d.joined) {
                    Exam.success('成功加入班级「' + d.className + '」');
                } else {
                    Exam.warn('您已在班级「' + (d ? d.className : '') + '」中，无需重复加入');
                }
                setTimeout(function () { window.location.reload(); }, 700);
            }).always(function () { $('#btnJoin').prop('disabled', false); });
        });

        $('#classCode').on('keydown', function (e) {
            if (e.keyCode === 13) { e.preventDefault(); $('#btnJoin').click(); }
        });

        $('button[data-act="quit"]').on('click', function () {
            var $btn = $(this);
            if (!Exam.confirm('确定退出班级「' + $btn.data('name') + '」吗？退出后需重新凭班级码加入。')) return;
            Exam.post('/student/class/quit', { classId: $btn.data('id') }).then(function () {
                Exam.success('已退出该班级');
                setTimeout(function () { window.location.reload(); }, 600);
            });
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
