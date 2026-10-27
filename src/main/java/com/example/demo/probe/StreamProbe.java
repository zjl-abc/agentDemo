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
       model.chat("今天盐城市盐都区的温度如何", new StreamingChatResponseHandler() {
            int n=0;
           @Override
           public void onPartialResponse(String p){
                //System.out.printf("[%02d]+%dms %s%n",++n,System.currentTimeMillis()-t0,Thread.currentThread().getName());//
               System.out.println(p);
           }


           @Override
           public void onCompleteResponse(ChatResponse r) {

           }

           @Override
           public void onError(Throwable throwable) {

           }
       });
        System.out.println("【2】chat 那一行执行完了");
        System.out.println("【3】run 方法结束了");
    }




}
