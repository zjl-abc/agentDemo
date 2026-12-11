package com.example.demo.Service;


import com.example.demo.Interface.Assisant;
import com.example.demo.config.MyChatMemoryStore;
import com.example.demo.config.RedisChatMemoryStore;
import com.example.demo.pojo.entity.OrderInfo;
import com.example.demo.tool.YardTools;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import dev.langchain4j.model.chat.ChatModel;

import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.TokenStream;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

@Service
public class ChatService {
    private final ManualRagService ragService;
    private final Assisant assistant;
    private final StreamingChatModel streamingChatModel;
    private final RedisChatMemoryStore redisChatMemoryStore;
    public ChatService(ManualRagService ragService, ChatModel model, StreamingChatModel streamingChatModel, RedisChatMemoryStore redisChatMemoryStore) {
        this.ragService = ragService;
        this.streamingChatModel = streamingChatModel;
        this.redisChatMemoryStore = redisChatMemoryStore;
        this.assistant = AiServices.builder(Assisant.class)
                        .chatModel(model)
                        .streamingChatModel(streamingChatModel)
                        .tools(new YardTools())
                                .chatMemoryProvider(id -> MessageWindowChatMemory.builder()
                                        .id(id).maxMessages(20).chatMemoryStore(redisChatMemoryStore).build()).build();
        System.out.println(assistant.getClass().getName());


    }



    public TokenStream chatStreamWithRag(String sid,String msg){
        var matches = ragService.search(msg,3,0.72);

        String context = matches.stream()
                .map(m-> m.embedded().text())
                .collect(Collectors.joining("\n\n---\n\n"));

        String prompt = "参考资料:\n" + context + "\n\n用户问题：" +msg;

        return assistant.chatStream(sid,prompt);
    }

    public TokenStream chatStream(String sid, String msg) {
        //这里面assistant首先是上面构造函数里面的对象然后呢这个方法是框架重写的，因为重名所以可能会有误会..//
        return assistant.chatStream(sid,msg);
    }


    public OrderInfo   extra(String text) { return assistant.extra(text);}

}
