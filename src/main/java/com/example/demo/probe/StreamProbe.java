package com.example.demo.probe;

import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import static dev.langchain4j.model.LambdaStreamingResponseHandler.onPartialResponse;

@Component
public class StreamProbe implements ApplicationRunner {

    private final StreamingChatModel model;


    public StreamProbe(StreamingChatModel model) {
        this.model = model;
    }
    @Override
    public void run(ApplicationArguments args) throws Exception {
        System.out.println("1. 准备发请求");
        final long t0 = System.currentTimeMillis();
        System.out.println(">>> StreamProbe.run()进来了");
       model.chat("给我讲100字的故事", new StreamingChatResponseHandler() {
            int n=0;

           @Override
           public void onPartialResponse(String p){
                 n++;
                System.out.print(p);

           }


           @Override
           public void onCompleteResponse(ChatResponse r) {
               System.out.println("\n[完] 共" +n+"片");
               System.out.println("token用量："+r.tokenUsage());
           }

           @Override
           public void onError(Throwable e) {
               System.out.println("[错]" + e);

           }
       });

    }




}
