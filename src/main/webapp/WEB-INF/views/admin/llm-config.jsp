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
                    <span>大模型配置（DMXAPI）</span>
                    <span class="text-muted">换模型只改「模型名」，无需改代码</span>
                </div>
                <div class="card-body">
                    <div class="alert alert-info">
                        API Key 使用 AES 加密存储，页面只显示掩码；请勿将 Key 提交到版本库。
                    </div>

                    <div class="form-grid">
                        <div class="form-row">
                            <label>厂商标识</label>
                            <input type="text" id="provider" maxlength="30" value="<c:out value='${config.provider}'/>"/>
                            <div class="hint">默认 dmxapi</div>
                        </div>
                        <div class="form-row">
                            <label>接口地址（Base URL）</label>
                            <input type="text" id="baseUrl" maxlength="255" value="<c:out value='${config.baseUrl}'/>"/>
                            <div class="hint">如 https://www.dmxapi.com/v1</div>
                        </div>
                        <div class="form-row">
                            <label>模型名</label>
                            <input type="text" id="model" maxlength="80" value="<c:out value='${config.model}'/>"/>
                            <div class="hint">默认 gpt-4o-mini，以 DMXAPI 模型价格页为准</div>
                        </div>
                        <div class="form-row">
                            <label>API Key</label>
                            <c:set var="apiKeyPlaceholder" value="${config.hasKey ? config.apiKeyMasked : 'sk-xxxxxxxx'}"/>
                            <input type="password" id="apiKey" maxlength="200" autocomplete="off"
                                   placeholder="<c:out value='${apiKeyPlaceholder}'/>"/>
                            <div class="hint">
                                <c:choose>
                                    <c:when test="${config.hasKey}">已配置：<c:out value="${config.apiKeyMasked}"/>（留空表示不修改）</c:when>
                                    <c:otherwise>尚未配置 Key</c:otherwise>
                                </c:choose>
                            </div>
                        </div>
                        <div class="form-row">
                            <label>temperature</label>
                            <input type="number" id="temperature" step="0.01" min="0" max="2"
                                   value="<c:out value='${config.temperature}'/>"/>
                            <div class="hint">批改需要稳定，建议 0.2</div>
                        </div>
                        <div class="form-row">
                            <label>max_tokens</label>
                            <input type="number" id="maxTokens" min="1" max="8000" value="<c:out value='${config.maxTokens}'/>"/>
                            <div class="hint">默认 800，避免长篇输出</div>
                        </div>
                        <div class="form-row">
                            <label>超时时间（秒）</label>
                            <input type="number" id="timeoutSeconds" min="5" max="300"
                                   value="<c:out value='${config.timeoutSeconds}'/>"/>
                            <div class="hint">默认 30</div>
                        </div>
                        <div class="form-row">
                            <label>并发上限</label>
                            <input type="number" id="maxConcurrency" min="1" max="10"
                                   value="<c:out value='${config.maxConcurrency}'/>"/>
                            <div class="hint">默认 3，避免触发厂商限速</div>
                        </div>
                    </div>

                    <div class="form-row mt-12">
                        <label><input type="checkbox" id="enabled" ${config.enabled == 1 ? 'checked' : ''}/> 启用大模型批改</label>
                        <div class="hint">未启用时，教师端批改按钮置灰，接口返回 400「未配置大模型服务」</div>
                    </div>

                    <div class="form-inline mt-16">
                        <button class="btn btn-primary" id="btnSave">保存配置</button>
                        <button class="btn" id="btnTest">测试连接</button>
                        <span class="text-muted" id="testResult"></span>
                    </div>
                </div>
            </div>

        </div>
    </div>
</div>

<script>
    $(function () {
        function payload() {
            return {
                provider: $.trim($('#provider').val()),
                baseUrl: $.trim($('#baseUrl').val()),
                apiKey: $.trim($('#apiKey').val()),
                model: $.trim($('#model').val()),
                temperature: $('#temperature').val(),
                maxTokens: $('#maxTokens').val(),
                timeoutSeconds: $('#timeoutSeconds').val(),
                maxConcurrency: $('#maxConcurrency').val(),
                enabled: $('#enabled').is(':checked') ? 1 : 0
            };
        }

        $('#btnSave').on('click', function () {
            var $btn = $(this);
            $btn.prop('disabled', true);
            Exam.post('/admin/llm/save', payload())
                .then(function (d) {
                    Exam.success('配置已保存');
                    if (d && d.apiKeyMasked) {
                        $('#apiKey').val('').attr('placeholder', d.apiKeyMasked);
                    }
                    setTimeout(function () { window.location.reload(); }, 800);
                })
                .always(function () { $btn.prop('disabled', false); });
        });

        $('#btnTest').on('click', function () {
            var $btn = $(this);
            $btn.prop('disabled', true).text('测试中…');
            $('#testResult').text('');
            Exam.post('/admin/llm/test', null, { timeout: 60000, silent: true })
                .then(function (d) {
                    var cost = d && d.costMs != null ? (d.costMs / 1000).toFixed(1) : '0.0';
                    $('#testResult').removeClass('text-danger').addClass('text-success')
                        .text('连接正常（模型 ' + (d.model || '') + ' → ' + (d.actualModel || '')
                            + '，耗时 ' + cost + 's，消耗 ' + (d.totalTokens || 0) + ' token）');
                })
                .fail(function (res) {
                    $('#testResult').removeClass('text-success').addClass('text-danger')
                        .text('连接失败：' + ((res && res.message) || '未知错误'));
                })
                .always(function () {
                    $btn.prop('disabled', false).text('测试连接');
                });
        });
    });
</script>
<%@ include file="/WEB-INF/views/common/footer.jsp" %>
