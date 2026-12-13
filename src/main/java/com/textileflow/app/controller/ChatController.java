package com.textileflow.app.controller;

import com.textileflow.app.domain.ChatMessage;
import com.textileflow.app.domain.ChatThread;
import com.textileflow.app.domain.UserAccount;
import com.textileflow.app.dto.PortalDtos.*;
import com.textileflow.app.repository.ChatMessageRepository;
import com.textileflow.app.repository.ChatThreadRepository;
import com.textileflow.app.service.CurrentUserService;
import com.textileflow.app.service.TimeFormat;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/chats")
public class ChatController {

    private final ChatThreadRepository threadRepo;
    private final ChatMessageRepository messageRepo;
    private final CurrentUserService currentUserService;

    public ChatController(
            ChatThreadRepository threadRepo,
            ChatMessageRepository messageRepo,
            CurrentUserService currentUserService) {
        this.threadRepo = threadRepo;
        this.messageRepo = messageRepo;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/threads")
    public List<ChatThreadDto> listThreads() {
        return threadRepo.findAllByOrderByLastMessageAtDesc().stream()
                .map(t -> new ChatThreadDto(
                        t.getId(), t.getTitle(), t.getSubtitle(), t.isGroupThread(),
                        t.getLastMessagePreview(), t.getLastMessageAt(), TimeFormat.shortRelative(t.getLastMessageAt())
                ))
                .toList();
    }

    @PostMapping("/threads")
    public ChatThreadDto createThread(@Valid @RequestBody CreateThreadRequest req) {
        ChatThread t = new ChatThread();
        t.setTitle(req.title().trim());
        t.setSubtitle(req.subtitle() != null && !req.subtitle().isBlank()
                ? req.subtitle().trim()
                : (req.groupThread() ? "Group chat" : "Direct"));
        t.setGroupThread(req.groupThread());
        t.setLastMessagePreview("Conversation started");
        t.setLastMessageAt(LocalDateTime.now());
        t = threadRepo.save(t);
        return new ChatThreadDto(
                t.getId(), t.getTitle(), t.getSubtitle(), t.isGroupThread(),
                t.getLastMessagePreview(), t.getLastMessageAt(), "now"
        );
    }

    @GetMapping("/threads/{threadId}/messages")
    public List<ChatMessageDto> listMessages(@PathVariable Long threadId) {
        UserAccount current = currentUserService.requireCurrentUser();
        return messageRepo.findByThreadIdWithSender(threadId).stream()
                .map(m -> toMessageDto(m, current.getId()))
                .toList();
    }

    @PostMapping("/threads/{threadId}/messages")
    public ChatMessageDto sendMessage(
            @PathVariable Long threadId,
            @Valid @RequestBody SendMessageRequest req) {
        UserAccount sender = currentUserService.requireCurrentUser();
        ChatThread thread = threadRepo.findById(threadId)
                .orElseThrow(() -> new IllegalArgumentException("Chat thread not found"));

        ChatMessage msg = new ChatMessage();
        msg.setThread(thread);
        msg.setSender(sender);
        msg.setSenderNameSnapshot(sender.getName());
        msg.setContent(req.content().trim());
        msg.setSentAt(LocalDateTime.now());
        msg = messageRepo.save(msg);

        thread.setLastMessagePreview(msg.getContent());
        thread.setLastMessageAt(msg.getSentAt());
        threadRepo.save(thread);

        return toMessageDto(msg, sender.getId());
    }

    private ChatMessageDto toMessageDto(ChatMessage m, Long currentUserId) {
        Long senderId = m.getSender() != null ? m.getSender().getId() : null;
        return new ChatMessageDto(
                m.getId(), m.getThread().getId(), senderId, m.getSenderNameSnapshot(),
                senderId != null && Objects.equals(senderId, currentUserId),
                m.getContent(), m.getSentAt(), TimeFormat.timeOnly(m.getSentAt())
        );
    }
}
