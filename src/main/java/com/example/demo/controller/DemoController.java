package com.example.demo.controller;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/demo/stream")
public class DemoController {
    private final HandlerMapping resourceHandlerMapping;

    public DemoController(@Qualifier("resourceHandlerMapping") HandlerMapping resourceHandlerMapping) {
        this.resourceHandlerMapping = resourceHandlerMapping;
    }

    @GetMapping("/plain")
    public void plain(HttpServletResponse response) throws IOException {
        response.setContentType("text/plain;charset=UTF-8");
        var out = response.getOutputStream();
        for(int i=1;i<=5;i++){
            {
               out.write((i + "\n").getBytes(StandardCharsets.UTF_8));
               out.flush();
               try {
                   Thread.sleep(10);
               } catch (InterruptedException e) {
                   Thread.currentThread().interrupt();
                   break;
               }
           }
       }

   }

    @GetMapping(value = "/sse/good",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter bad() throws IOException,InterruptedException {

       SseEmitter sseEmitter = new SseEmitter();

       new Thread(()->{try{
           for(int i=1;i<=5;i++){
               sseEmitter.send(SseEmitter.event().name("abc").data("内容"));
               Thread.sleep(10);
               System.out.println(sseEmitter.getTimeout());

           }
           sseEmitter.complete();
       }catch (Exception e){
           sseEmitter.completeWithError(e);
       }}).start();

       return sseEmitter;


    }



    // ================= 实验组：内容完全相同，只换 Content-Type 标签 =================

    /** 对照组 1：标签 = 纯文本 */
    @GetMapping(value = "/lab/text", produces = MediaType.TEXT_PLAIN_VALUE + ";charset=UTF-8")
    public StreamingResponseBody labText() {
        return numbers();
    }

    /** 对照组 2：标签 = 未知二进制（浏览器会当"文件下载"） */
    @GetMapping(value = "/lab/octet", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public StreamingResponseBody labOctet() {
        return numbers();
    }

    /** 对照组 3：标签 = JSON（但内容其实不是 JSON） */
    @GetMapping(value = "/lab/json", produces = MediaType.APPLICATION_JSON_VALUE)
    public StreamingResponseBody labJson() {
        return numbers();
    }

    /** 对照组 4：根本不写 produces，看 Spring 会给什么标签 */
    @GetMapping("/lab/none")
    public StreamingResponseBody labNone() {
        return numbers();
    }

    /** 四组共用的"内容"，和你现在的 plain() 一模一样 */
    private StreamingResponseBody numbers() {
        return out -> {
            for (int i = 1; i <= 5; i++) {
                out.write((i + "\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        };
    }

}
