package com.exam.service.message.impl;

import com.exam.common.BizException;
import com.exam.common.MsgType;
import com.exam.common.PageResult;
import com.exam.dto.message.MessageVO;
import com.exam.entity.Message;
import com.exam.entity.MessageRead;
import com.exam.mapper.ClassQueryMapper;
import com.exam.mapper.MessageMapper;
import com.exam.mapper.MessageReadMapper;
import com.exam.service.message.MessageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 消息服务实现。
 */
@Service
public class MessageServiceImpl implements MessageService {

    private static final Logger log = LoggerFactory.getLogger(MessageServiceImpl.class);

    private final MessageMapper messageMapper;
    private final MessageReadMapper messageReadMapper;
    private final ClassQueryMapper classQueryMapper;

    @Autowired
    public MessageServiceImpl(MessageMapper messageMapper,
                              MessageReadMapper messageReadMapper,
                              ClassQueryMapper classQueryMapper) {
        this.messageMapper = messageMapper;
        this.messageReadMapper = messageReadMapper;
        this.classQueryMapper = classQueryMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendToClass(Long senderId, Long classId, String msgType, String title, String content, Long refId) {
        if (classId == null) {
            throw BizException.badRequest("班级 ID 不能为空");
        }
        Message message = buildMessage(senderId, msgType, title, content, refId, MsgType.TARGET_CLASS, classId);
        messageMapper.insert(message);

        List<Long> studentIds = classQueryMapper.selectStudentIdsByClass(classId);
        insertReads(message.getId(), studentIds);
        log.info("班级消息已发送 messageId={} classId={} 接收人数={}", message.getId(), classId, studentIds.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendToUser(Long senderId, Long targetUserId, String msgType, String title, String content, Long refId) {
        if (targetUserId == null) {
            throw BizException.badRequest("接收人 ID 不能为空");
        }
        Message message = buildMessage(senderId, msgType, title, content, refId, MsgType.TARGET_USER, targetUserId);
        messageMapper.insert(message);
        insertReads(message.getId(), Collections.singletonList(targetUserId));
        log.info("个人消息已发送 messageId={} targetUserId={}", message.getId(), targetUserId);
    }

    @Override
    public PageResult<MessageVO> pageMyMessages(Long userId, Integer page, Integer size, Integer unreadOnly) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size);
        Integer only = (unreadOnly != null && unreadOnly == 1) ? 1 : null;
        long total = messageMapper.countByUser(userId, only);
        if (total <= 0) {
            return PageResult.empty(p, s);
        }
        List<Message> list = messageMapper.selectByUserPage(userId, only, PageResult.offset(p, s), s);
        List<MessageVO> vos = new ArrayList<>(list.size());
        for (Message m : list) {
            MessageVO vo = new MessageVO();
            vo.setId(m.getId());
            vo.setMsgType(m.getMsgType());
            vo.setMsgTypeLabel(MsgType.label(m.getMsgType()));
            vo.setTitle(m.getTitle());
            vo.setContent(m.getContent());
            vo.setRefId(m.getRefId());
            vo.setSenderName(m.getSenderName());
            vo.setIsRead(m.getIsRead() == null ? 0 : m.getIsRead());
            vo.setReadAt(m.getReadAt());
            vo.setCreatedAt(m.getCreatedAt());
            vos.add(vo);
        }
        return PageResult.of(vos, total, p, s);
    }

    @Override
    public int countUnread(Long userId) {
        return messageReadMapper.countUnread(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long userId, Long messageId) {
        if (messageId == null) {
            throw BizException.badRequest("消息 ID 不能为空");
        }
        // 防越权：只能标记投递给自己本人的消息
        if (messageReadMapper.countByMessageAndUser(messageId, userId) <= 0) {
            throw BizException.notFound("消息不存在或无权访问");
        }
        messageReadMapper.markRead(messageId, userId, LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markAllRead(Long userId) {
        return messageReadMapper.markAllRead(userId, LocalDateTime.now());
    }

    // ================= 内部方法 =================

    private Message buildMessage(Long senderId, String msgType, String title, String content,
                                 Long refId, String targetType, Long targetId) {
        if (senderId == null) {
            throw BizException.badRequest("发送人不能为空");
        }
        if (msgType == null || msgType.isBlank()) {
            throw BizException.badRequest("消息类型不能为空");
        }
        if (title == null || title.isBlank()) {
            throw BizException.badRequest("消息标题不能为空");
        }
        if (title.trim().length() > 150) {
            throw BizException.badRequest("消息标题不能超过 150 位");
        }
        if (content == null || content.isBlank()) {
            throw BizException.badRequest("消息内容不能为空");
        }
        if (content.trim().length() > 1000) {
            throw BizException.badRequest("消息内容不能超过 1000 位");
        }

        Message message = new Message();
        message.setSenderId(senderId);
        message.setMsgType(msgType.trim());
        message.setTitle(title.trim());
        message.setContent(content.trim());
        message.setRefId(refId);
        message.setTargetType(targetType);
        message.setTargetId(targetId);
        return message;
    }

    private void insertReads(Long messageId, List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        List<MessageRead> reads = new ArrayList<>(userIds.size());
        for (Long userId : userIds) {
            if (userId == null) {
                continue;
            }
            MessageRead read = new MessageRead();
            read.setMessageId(messageId);
            read.setUserId(userId);
            read.setIsRead(0);
            reads.add(read);
        }
        if (!reads.isEmpty()) {
            messageReadMapper.batchInsert(reads);
        }
    }
}
