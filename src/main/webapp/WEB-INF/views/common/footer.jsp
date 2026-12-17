<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:if test="${currentUser.role == 'STUDENT'}">
<script>
    // 学生端：每 30 秒刷新未读消息数
    (function () {
        if (!window.Exam || !window.jQuery) return;
        function refreshUnread() {
            Exam.get('/student/message/unread-count', null, { silent: true }).then(function (data) {
                if (!data) return;
                var count = data.unreadCount || 0;
                ['nav-unread', 'top-unread'].forEach(function (id) {
                    var el = document.getElementById(id);
                    if (!el) return;
                    el.textContent = count;
                    el.style.display = count > 0 ? 'inline-block' : 'none';
                });
            });
        }
        setInterval(refreshUnread, 30000);
    })();
</script>
</c:if>
</body>
</html>
