package com.example.demo.controller;

import com.example.demo.Service.ChatService;
import com.example.demo.pojo.entity.OrderInfo;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/demo/extra")
public class OrderController {
    private final ChatService chatService;
    public OrderController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public OrderInfo extract(@RequestParam String text) {
        return chatService.extra(text);
    }
}
