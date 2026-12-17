package com.exam.controller.admin;

import com.exam.common.ApiResponse;
import com.exam.common.ErrorCode;
import com.exam.common.LoginUser;
import com.exam.common.WebUtil;
import com.exam.dto.llm.LlmConfigSaveRequest;
import com.exam.dto.llm.LlmConfigVO;
import com.exam.dto.llm.LlmTestResult;
import com.exam.service.llm.LlmClient;
import com.exam.service.llm.LlmConfigService;
import com.exam.service.llm.LlmException;
import com.exam.service.llm.LlmRequest;
import com.exam.service.llm.LlmResponse;
import com.exam.service.llm.LlmRuntimeConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 管理员端：大模型配置（docs/07 3）。
 * <p>
 * API Key 加密存储，页面只回显掩码；「测试连接」发一次最小请求，
 * 失败时给出具体原因（401 鉴权失败 / 模型名无效 / 余额不足 / 网络不可达）。
 * <p>
 * 显式指定 bean 名，避免与其他模块同名 Controller 冲突。
 */
@Controller("adminLlmController")
@RequestMapping("/admin/llm")
public class LlmController {

    private static final Logger log = LoggerFactory.getLogger(LlmController.class);

    /** 测试连接的最小输出长度 */
    private static final int TEST_MAX_TOKENS = 5;

    private final LlmConfigService llmConfigService;
    private final LlmClient llmClient;

    @Autowired
    public LlmController(LlmConfigService llmConfigService, LlmClient llmClient) {
        this.llmConfigService = llmConfigService;
        this.llmClient = llmClient;
    }

    /** 配置页 */
    @GetMapping("/config")
    public String config(Model model) {
        WebUtil.requireUser();
        model.addAttribute("pageTitle", "大模型配置");
        model.addAttribute("config", llmConfigService.getConfigForPage());
        return "admin/llm-config";
    }

    /** 保存配置（API Key 加密存储；apiKey 为空表示不修改） */
    @PostMapping("/save")
    @ResponseBody
    public ApiResponse<LlmConfigVO> save(LlmConfigSaveRequest request) {
        WebUtil.requireUser();
        LlmConfigVO saved = llmConfigService.save(request);
        return ApiResponse.ok("配置已保存", saved);
    }

    /** 测试连通性：发一次最小请求 {model, messages:[{role:user,content:"ping"}], max_tokens:5} */
    @PostMapping("/test")
    @ResponseBody
    public ApiResponse<LlmTestResult> test() {
        LoginUser user = WebUtil.requireUser();
        LlmRuntimeConfig config = llmConfigService.requireForTest();

        LlmRequest request = new LlmRequest();
        request.setModel(config.getModel());
        request.setTemperature(config.getTemperature());
        request.setMaxTokens(TEST_MAX_TOKENS);
        request.setTimeoutSeconds(config.getTimeoutSeconds());
        request.addMessage("user", "ping");

        try {
            LlmResponse response = llmClient.chat(request);
            LlmTestResult result = LlmTestResult.success(config.getModel(), response.getActualModel(),
                    response.getCostMs(), response.getTotalTokens());
            log.info("大模型连通性测试成功 adminId={} model={} costMs={}",
                    user.getUserId(), config.getModel(), response.getCostMs());
            return ApiResponse.ok("连接正常", result);
        } catch (LlmException e) {
            String reason = describe(e);
            log.warn("大模型连通性测试失败 adminId={} model={} type={} reason={}",
                    user.getUserId(), config.getModel(), e.getType(), reason);
            return ApiResponse.fail(ErrorCode.SERVER_ERROR, reason,
                    LlmTestResult.fail(config.getModel(), reason));
        }
    }

    /** 把异常翻译成面向管理员的具体原因 */
    private String describe(LlmException e) {
        switch (e.getType()) {
            case AUTH:
                return "401 鉴权失败：API Key 无效或已过期";
            case BAD_REQUEST:
                return e.getMessage();
            case INSUFFICIENT_BALANCE:
                return "大模型账户余额不足，请充值";
            case RATE_LIMIT:
                return "接口被限流（429），请稍后重试";
            case TIMEOUT:
                return "请求超时：" + e.getMessage();
            case NETWORK:
                return "网络不可达：" + e.getMessage();
            case SERVER:
                return "大模型服务异常：" + e.getMessage();
            default:
                return e.getMessage();
        }
    }
}
