package com.mail.send.whatsapporderbot.controller;

import com.mail.send.whatsapporderbot.dto.MessageRequest;
import com.mail.send.whatsapporderbot.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping(value = "/message", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> handleMessage(@Valid @RequestBody MessageRequest request) {
        String response = messageService.processMessage(request.getPhone(), request.getMessage());
        return ResponseEntity.ok(response);
    }
}
