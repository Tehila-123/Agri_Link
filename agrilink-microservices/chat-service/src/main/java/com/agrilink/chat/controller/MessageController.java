package com.agrilink.chat.controller;

import com.agrilink.chat.model.Message;
import com.agrilink.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final ChatService chatService;

    /** Fetch chat history between two users */
    @GetMapping("/conversation/{otherUserId}")
    public Flux<Message> getConversation(
            @PathVariable String otherUserId,
            @RequestHeader("X-User-Id") String userId) {
        return chatService.getConversation(userId, otherUserId);
    }
}
