package com.example.demo.Interface;

import com.example.demo.pojo.entity.OrderInfo;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

public interface Assisant {
    @SystemMessage(fromResource = "prompts/yard-manual.txt")
    TokenStream chatStream(@MemoryId String sid, @UserMessage String msg);

    OrderInfo extra(@UserMessage String text);



}
