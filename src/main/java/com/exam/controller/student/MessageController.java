package com.exam.controller.student;

import com.exam.common.ApiResponse;
import com.exam.common.LoginUser;
import com.exam.common.PageResult;
import com.exam.common.WebUtil;
import com.exam.dto.message.MessageVO;
import com.exam.dto.message.UnreadCountVO;
import com.exam.service.message.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

/**
 * 学生端：消息中心（F-90）。
 * <p>
 * 所有查询与变更均带 {@code user_id} 条件。
 */
@Controller
@RequestMapping("/student/message")
public class MessageController {

    private final MessageService messageService;

    @Autowired
    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /** 消息列表页 */
    @GetMapping("/list")
    public String list(Model model) {
        LoginUser user = WebUtil.requireUser();
        model.addAttribute("pageTitle", "消息中心");
        model.addAttribute("unreadCount", messageService.countUnread(user.getUserId()));
        return "student/message-list";
    }

    /** 消息分页 JSON */
    @GetMapping("/page")
    @ResponseBody
    public ApiResponse<PageResult<MessageVO>> page(@RequestParam(value = "page", required = false) Integer page,
                                                   @RequestParam(value = "size", required = false) Integer size,
                                                   @RequestParam(value = "unreadOnly", required = false) Integer unreadOnly) {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(messageService.pageMyMessages(user.getUserId(), page, size, unreadOnly));
    }

    /** 未读数 JSON：{"unreadCount": n} */
    @GetMapping("/unread-count")
    @ResponseBody
    public ApiResponse<UnreadCountVO> unreadCount() {
        LoginUser user = WebUtil.requireUser();
        return ApiResponse.ok(UnreadCountVO.of(messageService.countUnread(user.getUserId())));
    }

    /** 标记单条已读 */
    @PostMapping("/read")
    @ResponseBody
    public ApiResponse<Map<String, Object>> read(@RequestParam("messageId") Long messageId) {
        LoginUser user = WebUtil.requireUser();
        messageService.markRead(user.getUserId(), messageId);
        Map<String, Object> data = new HashMap<>();
        data.put("unreadCount", messageService.countUnread(user.getUserId()));
        return ApiResponse.ok("已标记为已读", data);
    }

    /** 全部标记已读 */
    @PostMapping("/read-all")
    @ResponseBody
    public ApiResponse<Map<String, Object>> readAll() {
        LoginUser user = WebUtil.requireUser();
        int rows = messageService.markAllRead(user.getUserId());
        Map<String, Object> data = new HashMap<>();
        data.put("updated", rows);
        data.put("unreadCount", 0);
        return ApiResponse.ok("已全部标记为已读", data);
    }
}
