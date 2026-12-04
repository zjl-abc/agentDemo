
package com.example.demo.config;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageJsonCodec;
import dev.langchain4j.data.message.JacksonChatMessageJsonCodec;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
@Component
public class RedisChatMemoryStore implements ChatMemoryStore {

    private static final String PREFIX = "chat:memory:";
    private static final Duration TTL = Duration.ofDays(7);

    private final StringRedisTemplate redis;

    private final ChatMessageJsonCodec codec = new JacksonChatMessageJsonCodec();

    public RedisChatMemoryStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
       String key = keyOf(memoryId);
       String json = redis.opsForValue().get(key);

       if(json == null) {
           return new ArrayList<>();

       }
       return new ArrayList<>(codec.messagesFromJson(json));
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
           String key = keyOf(memoryId);
           String json = codec.messagesToJson(messages);
           redis.opsForValue().set(key, json,TTL);
    }

    @Override
    public void deleteMessages(Object memoryId) {
           String key = keyOf(memoryId);
           redis.delete(key);

    }
    public String keyOf(Object memoryId) {
        return PREFIX + memoryId;
    }

}
