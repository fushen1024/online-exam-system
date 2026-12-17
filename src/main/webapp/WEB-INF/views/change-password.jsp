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
            <div class="card" style="max-width:520px;">
                <div class="card-header">修改本人密码</div>
                <div class="card-body">
                    <form id="pwdForm" data-endpoint="/${fn:toLowerCase(currentUser.role)}/change-password" onsubmit="return false;">
                        <div class="form-row">
                            <label for="oldPassword">原密码</label>
                            <input type="password" id="oldPassword" maxlength="64" autocomplete="current-password"/>
                        </div>
                        <div class="form-row">
                            <label for="newPassword">新密码</label>
                            <input type="password" id="newPassword" maxlength="64" autocomplete="new-password"/>
                            <div class="hint">新密码长度不少于 6 位</div>
                        </div>
                        <div class="form-row">
                            <label for="confirmPassword">确认新密码</label>
                            <input type="password" id="confirmPassword" maxlength="64" autocomplete="new-password"/>
                        </div>
                        <button type="button" class="btn btn-primary" id="submitBtn">保存修改</button>
                        <a class="btn" href="javascript:history.back();">返回</a>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>

<script>
    $(function () {
        $('#submitBtn').on('click', function () {
            var data = {
                oldPassword: $('#oldPassword').val(),
                newPassword: $('#newPassword').val(),
                confirmPassword: $('#confirmPassword').val()
            };
            if (!data.oldPassword || !data.newPassword) {
                Exam.warn('请填写原密码与新密码');
                return;
            }
            if (data.newPassword.length < 6) {
                Exam.warn('新密码长度不能少于 6 位');
                return;
            }
            if (data.newPassword !== data.confirmPassword) {
                Exam.warn('两次输入的新密码不一致');
                return;
            }
            $('#submitBtn').prop('disabled', true);
            Exam.post($('#pwdForm').attr('data-endpoint'), data).then(function () {
                Exam.success('密码修改成功，请重新登录');
                setTimeout(function () {
                    window.location.href = Exam.url('/login');
                }, 800);
            }).always(function () {
                $('#submitBtn').prop('disabled', false);
            });
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
