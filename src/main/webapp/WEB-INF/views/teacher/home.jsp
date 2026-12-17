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
            <section class="workspace-intro" aria-label="教师工作台">
                <div><span class="workspace-kicker">教师工作台</span><h2>组织考试，跟进教学</h2><p>从题库和组卷到监考、批改与发布成绩，常用操作都在这里。</p></div>
                <a class="btn workspace-cta" href="${ctx}/teacher/exam/list">进入考试管理 <span aria-hidden="true">↗</span></a>
            </section>
            <div class="stat-grid">
                <div class="stat-card">
                    <div class="label">我的班级</div>
                    <div class="value">${classCount}</div>
                    <div class="sub">已创建的班级数</div>
                </div>
                <div class="stat-card">
                    <div class="label">班级学生</div>
                    <div class="value">${studentCount}</div>
                    <div class="sub">去重后的学生人数</div>
                </div>
                <div class="stat-card">
                    <div class="label">我的考试</div>
                    <div class="value">${examCount}</div>
                    <div class="sub">含草稿与已结束</div>
                </div>
                <div class="stat-card">
                    <div class="label">进行中考试</div>
                    <div class="value">${ongoingExamCount}</div>
                    <div class="sub">可进入监考看板</div>
                </div>
            </div>

            <section aria-label="常用操作">
                <div class="workspace-section-title"><h2>常用操作</h2><p>按任务进入，不必先找菜单。</p></div>
                <div class="action-grid">
                <a class="action-tile" href="${ctx}/teacher/class/list"><strong>班级管理</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">创建班级与维护学生名单</small></a>
                <a class="action-tile" href="${ctx}/teacher/question/list"><strong>题库管理</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">编辑、导入或导出试题</small></a>
                <a class="action-tile" href="${ctx}/teacher/rule/list"><strong>组卷规则</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">设置题型、题量和分值</small></a>
                <a class="action-tile" href="${ctx}/teacher/exam/list"><strong>考试管理</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">发布考试、查看进度与监考</small></a>
                <a class="action-tile" href="${ctx}/teacher/grade/list"><strong>批改与成绩</strong><span class="action-arrow" aria-hidden="true">↗</span><small class="action-hint">复核作答与发布成绩</small></a>
                </div>
            </section>

        </main>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
