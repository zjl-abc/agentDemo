package com.example.demo.config;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MyChatMemoryStore implements ChatMemoryStore {
    private final Map<Object, List<ChatMessage>> map = new ConcurrentHashMap<>();

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        return map.computeIfAbsent(memoryId,k->new ArrayList<>());
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
           map.put(memoryId,new ArrayList<>(messages));
    }

    @Override
    public void deleteMessages(Object memoryId) {
           map.remove(memoryId);
    }
}
