package com.example.demo.Interface;

import dev.langchain4j.model.chat.response.*;

public interface StreamingChatResponseHandler {
    void onPartialResponse(String response);

    default void onPartialThinking(PartialThinking partialThinking){}

    default void onPartialToolCall(PartialToolCall partialToolCall){}

    default void onCompleteToolCall(CompleteToolCall completeToolCall){}

    void onCompleteResponse(ChatResponse completeResponse);

    void onError(Throwable error);
}
