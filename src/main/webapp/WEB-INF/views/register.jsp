<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><%@ include file="/WEB-INF/views/common/head.jsp" %></head>
<body>
<div class="auth-page">
    <div class="auth-card">
        <h2>学生注册</h2>
        <p class="sub">学号与姓名将用于考试页面水印，请如实填写</p>

        <form id="registerForm" onsubmit="return false;">
            <div class="form-row">
                <label for="studentNo">学号</label>
                <input type="text" id="studentNo" maxlength="30" autocomplete="username" placeholder="4–30 位字母或数字"/>
                <div class="hint">学号全局唯一，注册后将作为登录账号</div>
            </div>
            <div class="form-row">
                <label for="realName">姓名</label>
                <input type="text" id="realName" maxlength="50" placeholder="2–50 位真实姓名"/>
            </div>
            <div class="form-row">
                <label for="password">密码</label>
                <input type="password" id="password" maxlength="64" autocomplete="new-password" placeholder="不少于 6 位"/>
            </div>
            <div class="form-row">
                <label for="confirmPassword">确认密码</label>
                <input type="password" id="confirmPassword" maxlength="64" autocomplete="new-password" placeholder="再次输入密码"/>
            </div>
            <button type="button" class="btn btn-primary btn-lg w-full" id="submitBtn">注 册</button>
        </form>

        <div class="mt-16 text-center">
            <span class="text-muted">已有账号？</span>
            <a href="${ctx}/login">返回登录</a>
        </div>
    </div>
</div>

<script>
    $(function () {
        function doRegister() {
            var data = {
                studentNo: $.trim($('#studentNo').val()),
                realName: $.trim($('#realName').val()),
                password: $('#password').val(),
                confirmPassword: $('#confirmPassword').val()
            };
            if (!data.studentNo || !data.realName || !data.password) {
                Exam.warn('请填写完整的注册信息');
                return;
            }
            if (data.password.length < 6) {
                Exam.warn('密码长度不能少于 6 位');
                return;
            }
            if (data.password !== data.confirmPassword) {
                Exam.warn('两次输入的密码不一致');
                return;
            }
            $('#submitBtn').prop('disabled', true);
            Exam.post('/auth/register', data).then(function (d) {
                Exam.success('注册成功，请登录');
                var no = encodeURIComponent(data.studentNo);
                setTimeout(function () {
                    window.location.href = Exam.url('/login?username=' + no);
                }, 600);
            }).always(function () {
                $('#submitBtn').prop('disabled', false);
            });
        }

        $('#submitBtn').on('click', doRegister);
        $('#registerForm').on('keydown', function (e) {
            if (e.keyCode === 13) {
                e.preventDefault();
                doRegister();
            }
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
