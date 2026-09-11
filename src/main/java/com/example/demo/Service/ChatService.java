package com.example.demo.Service;

import com.example.demo.Interface.Assisant;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.service.AiServices;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final Assisant assistant;

    public ChatService(ChatLanguageModel model) {
        MessageWindowChatMemory messageWindowChatMemory = MessageWindowChatMemory.withMaxMessages(20);

        this.assistant = AiServices.builder(Assisant.class)
                .chatLanguageModel(model)
                .chatMemory(messageWindowChatMemory)
                .build();
        System.out.println(assistant.getClass().getName());


    }

    public String chat(String question) {
        // 调用 assistant.chat，记忆自动累积，实现多轮对话
        return assistant.chat(question);
    }

}
