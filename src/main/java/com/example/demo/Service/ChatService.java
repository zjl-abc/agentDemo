package com.example.demo.Service;


import com.example.demo.Interface.Assisant;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final Assisant assistant;
    private final StreamingChatModel streamingChatModel;

    public ChatService(ChatModel model,  StreamingChatModel streamingChatModel1) {
        this.streamingChatModel = streamingChatModel1;

        MessageWindowChatMemory messageWindowChatMemory = MessageWindowChatMemory.withMaxMessages(20);

        this.assistant = AiServices.builder(Assisant.class)
                .chatModel(model)
                .chatMemory(messageWindowChatMemory)
                .build();
        System.out.println(assistant.getClass().getName());


    }






    public String chat(String question) {
        // 调用 assistant.chat，记忆自动累积，实现多轮对话


        return assistant.chat(question);
    }

}
