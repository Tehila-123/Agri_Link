package com.agrilink.controller;

import com.agrilink.dto.ContactDTO;
import com.agrilink.dto.MessageRequest;
import com.agrilink.model.Message;
import com.agrilink.service.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Message> sendMessage(@Valid @RequestBody MessageRequest request, Authentication auth) {
        return messageService.sendMessage(auth.getName(), request);
    }

    @GetMapping("/conversation/{otherUserId}")
    public Flux<Message> getConversation(@PathVariable String otherUserId, Authentication auth) {
        return messageService.getConversation(auth.getName(), otherUserId);
    }

    /** Returns all unique conversation partners with last message preview */
    @GetMapping("/contacts")
    public Flux<ContactDTO> getContacts(Authentication auth) {
        return messageService.getContacts(auth.getName());
    }
}
