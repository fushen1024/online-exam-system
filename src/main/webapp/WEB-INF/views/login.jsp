<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head><%@ include file="/WEB-INF/views/common/head.jsp" %></head>
<body>
<div class="auth-page">
    <div class="auth-card">
        <h2>在线考试系统</h2>
        <p class="sub">请选择登录角色</p>

        <div class="role-tabs" id="roleTabs">
            <button type="button" data-role="STUDENT" class="active">学生</button>
            <button type="button" data-role="TEACHER">教师</button>
            <button type="button" data-role="ADMIN">管理员</button>
        </div>

        <form id="loginForm" onsubmit="return false;">
            <input type="hidden" id="role" value="STUDENT"/>
            <div class="form-row">
                <label for="username" id="accountLabel">学号</label>
                <input type="text" id="username" maxlength="50" autocomplete="username"
                       value="<c:out value='${username}'/>" placeholder="请输入学号"/>
            </div>
            <div class="form-row">
                <label for="password">密码</label>
                <input type="password" id="password" maxlength="64" autocomplete="current-password"
                       placeholder="请输入密码"/>
                <div class="hint">连续登录失败 5 次，账号将被锁定 10 分钟</div>
            </div>
            <button type="button" class="btn btn-primary btn-lg w-full" id="submitBtn">登 录</button>
        </form>

        <div class="mt-16 text-center" id="registerTip">
            <span class="text-muted">还没有账号？</span>
            <a href="${ctx}/register" id="registerLink">学生注册</a>
        </div>
        <div class="mt-16 text-center hidden" id="noRegisterTip">
            <span class="text-muted" id="noRegisterText">教师账号由管理员统一分配，请联系管理员开通</span>
        </div>
    </div>
</div>

<script>
    $(function () {
        var $role = $('#role');

        // 各角色对应的底部提示：仅学生可自助注册，教师与管理员账号由管理员统一分配
        var TIP = {
            TEACHER: '教师账号由管理员统一分配，请联系管理员开通',
            ADMIN: '管理员账号由系统初始化生成，不支持自助注册'
        };

        function applyRoleTip(role) {
            if (role === 'STUDENT') {
                // 学生：显示「还没有账号？学生注册」入口
                $('#registerTip').removeClass('hidden');
                $('#noRegisterTip').addClass('hidden');
            } else {
                // 教师 / 管理员：不提供注册入口，改为说明文字
                $('#registerTip').addClass('hidden');
                $('#noRegisterTip').removeClass('hidden');
                $('#noRegisterText').text(TIP[role] || TIP.TEACHER);
            }
        }

        $('#roleTabs button').on('click', function () {
            var role = $(this).data('role');
            $role.val(role);
            $('#roleTabs button').removeClass('active');
            $(this).addClass('active');
            $('#accountLabel').text(role === 'STUDENT' ? '学号' : '工号');
            $('#username').attr('placeholder', role === 'STUDENT' ? '请输入学号' : '请输入工号');
            applyRoleTip(role);
        });

        // 页面初始化时按当前选中的角色同步一次提示
        applyRoleTip($role.val());

        function doLogin() {
            var data = {
                username: $.trim($('#username').val()),
                password: $('#password').val(),
                role: $role.val()
            };
            if (!data.username || !data.password) {
                Exam.warn('请输入账号与密码');
                return;
            }
            $('#submitBtn').prop('disabled', true);
            Exam.post('/auth/login', data).then(function (d) {
                Exam.success('登录成功，正在跳转');
                window.location.href = Exam.url((d && d.redirect) || '/');
            }).always(function () {
                $('#submitBtn').prop('disabled', false);
            });
        }

        $('#submitBtn').on('click', doLogin);
        $('#loginForm').on('keydown', function (e) {
            if (e.keyCode === 13) {
                e.preventDefault();
                doLogin();
            }
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
