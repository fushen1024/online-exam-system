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
        <main class="content workspace">
            <section class="workspace-intro" aria-label="学生工作台">
                <div><span class="workspace-kicker">学生工作台</span><h2>考试与学习进度</h2><p>查看待参加和进行中的考试。开考前记得完成本场要求的设备检测。</p></div>
                <a class="btn workspace-cta" href="${ctx}/student/exam/list">查看我的考试 <span aria-hidden="true">↗</span></a>
            </section>
            <div class="stat-grid">
                <div class="stat-card">
                    <div class="label">未读消息</div>
                    <div class="value">${unreadCount}</div>
                    <div class="sub"><a href="${ctx}/student/message/list">进入消息中心</a></div>
                </div>
                <div class="stat-card">
                    <div class="label">我的班级</div>
                    <div class="value">${classCount}</div>
                    <div class="sub"><a href="${ctx}/student/class/list">查看班级</a></div>
                </div>
                <div class="stat-card">
                    <div class="label">学号</div>
                    <div class="value" style="font-size:18px;"><c:out value="${currentUser.studentNo}"/></div>
                    <div class="sub">姓名：<c:out value="${currentUser.realName}"/></div>
                </div>
            </div>

            <section aria-label="常用入口">
                <div class="workspace-section-title"><h2>常用入口</h2><p>从这里回到考试、成绩和班级。</p></div>
                <div class="action-grid">
                <a class="action-tile" href="${ctx}/student/exam/list"><strong>我的考试</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">参加考试或继续已有作答</small></a>
                <a class="action-tile" href="${ctx}/student/grade/list"><strong>我的成绩</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">查看教师已发布的成绩</small></a>
                <a class="action-tile" href="${ctx}/student/message/list"><strong>消息中心</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">查看课程和考试通知</small></a>
                <a class="action-tile" href="${ctx}/student/class/list"><strong>我的班级</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">查看班级或凭班级码加入</small></a>
                </div>
            </section>

            <div class="card">
                <div class="card-header">
                    <span>我的班级</span>
                    <a class="btn btn-sm" href="${ctx}/student/class/list">全部班级</a>
                </div>
                <div class="card-body">
                    <c:choose>
                        <c:when test="${empty classes}">
                            <div class="text-muted text-center" style="padding:24px 0;">
                                您还没有加入任何班级，请前往「我的班级」输入 6 位班级码加入。
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="table-wrap">
                                <table class="table">
                                    <thead>
                                    <tr>
                                        <th>班级名称</th>
                                        <th>任课教师</th>
                                        <th class="num">班级人数</th>
                                    </tr>
                                    </thead>
                                    <tbody>
                                    <c:forEach items="${classes}" var="c" varStatus="st">
                                        <c:if test="${st.index < 5}">
                                            <tr>
                                                <td><c:out value="${c.name}"/></td>
                                                <td><c:out value="${c.teacherName}"/></td>
                                                <td class="num">${c.studentCount}</td>
                                            </tr>
                                        </c:if>
                                    </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

        </main>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
