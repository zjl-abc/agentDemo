package com.example.demo.controller;
import com.example.demo.Service.ChatService;
import com.example.demo.Service.ManualRagService;
import com.example.demo.Service.TokenUsageService;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.service.TokenStream;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static dev.langchain4j.model.LambdaStreamingResponseHandler.onPartialResponse;

@RestController
@RequestMapping("/demo/stream")
public class DemoController {
    private final HandlerMapping resourceHandlerMapping;
    private final StreamingChatModel model;
    private final ChatService chatService;
    private final TokenUsageService usageService;
    private final ManualRagService ragService;
    public DemoController(@Qualifier("resourceHandlerMapping") HandlerMapping resourceHandlerMapping, StreamingChatModel model, ChatService chatService, TokenUsageService usageService, ManualRagService ragService) {
        this.resourceHandlerMapping = resourceHandlerMapping;
        this.model = model;
        this.usageService = usageService;
        this.chatService = chatService;
        this.ragService = ragService;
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
               sseEmitter.send(SseEmitter.event().data("内容"));
               System.out.println(i);
               Thread.sleep(10);
               System.out.println(sseEmitter.getTimeout());
           }
           sseEmitter.complete();
       }catch (Exception e){
           sseEmitter.completeWithError(e);
       }}).start();

       return sseEmitter;


    }

    @GetMapping(value = "/sse/bad",produces = "text/event-stream;charset=GBK" )
    public SseEmitter bad2() throws IOException,InterruptedException {
        SseEmitter sseEmitter=  new SseEmitter();
        new Thread(()->{try{
        for(int i=1;i<=40;i++){
        sseEmitter.send(SseEmitter.event().data("第"+i+"条"));
        Thread.sleep(1000);

        System.out.println(sseEmitter.getTimeout());
        }
        sseEmitter.complete();
        }catch (Exception e){
            sseEmitter.completeWithError(e);
        }
        }).start();
        return sseEmitter;
    }


    @GetMapping(value = "/chat",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestParam("msg") String msg) throws IOException,InterruptedException {

        SseEmitter sseEmitter = new SseEmitter(120000L);
        sseEmitter.onCompletion(()->System.out.println("SSE 正常结束"));
        sseEmitter.onTimeout(()->System.out.println("SSE 超时"));
        sseEmitter.onError(e -> System.out.println("Sse出错："+e));

        model.chat(msg, new StreamingChatResponseHandler() {

            private volatile boolean clientGone = false;
            @Override
            public void onPartialResponse(String p){
                if(clientGone) return;
                try{
                    sseEmitter.send(SseEmitter.event().data(p));
                }catch(IllegalStateException e){
                    clientGone = true;
                    System.out.println("服务端已结束，丢弃后续分片");
                }
                catch (Exception e){
                    clientGone = true;
                    System.out.println("推送失败：" + e.getClass().getSimpleName()+"-"+e.getMessage());
                    sseEmitter.completeWithError(e);
                }
            }


            @Override
            public void onCompleteResponse(ChatResponse chatResponse) {
                       if(clientGone) return;

                       sseEmitter.complete();
            }

            @Override
            public void onError(Throwable throwable) {
                   if(clientGone) return;
                   sseEmitter.completeWithError(throwable);
            }
        });
        return sseEmitter;
    }


    @GetMapping(value = "/chat2", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat2(@RequestParam("sid") String sid, @RequestParam("msg") String msg, @RequestParam(value = "rag", defaultValue = "false") boolean rag) {

        SseEmitter sseEmitter = new SseEmitter(120000L);
        sseEmitter.onCompletion(() -> System.out.println("SSE 正常结束"));
        sseEmitter.onTimeout(() -> System.out.println("SSE 超时"));

        // lambda 没有自己的字段，用 AtomicBoolean 才能被三个回调共享并且能改
        AtomicBoolean clientGone = new AtomicBoolean(false);


        TokenStream stream = rag
                ? chatService.chatStreamWithRag(sid, msg)
                : chatService.chatStream(sid, msg);

               stream.onPartialResponse(p -> {
                    if (clientGone.get()) return;
                    try {
                        sseEmitter.send(SseEmitter.event().data(p));
                    } catch (IllegalStateException e) {
                        clientGone.set(true);
                        System.out.println("服务端已结束，丢弃后续分片");
                    } catch (Exception e) {
                        clientGone.set(true);
                        System.out.println("推送失败：" + e.getClass().getSimpleName() + "-" + e.getMessage());
                        sseEmitter.completeWithError(e);
                    }
                })
                .onCompleteResponse(r -> {
                    // 先打日志：不管客户端还在不在，模型说完了这件事都要记下来
                    System.out.println("[模型说完] " + r.aiMessage().text().length() + " 字");
                    usageService.record(sid, r.tokenUsage());
                    if (clientGone.get()) return;
                    sseEmitter.complete();
                })
                .onError(e -> {
                    if (clientGone.get()) return;
                    sseEmitter.completeWithError(e);
                })
                .start();

        return sseEmitter;
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(@RequestParam("q") String q) {
        return ragService.search(q, 3, 0.5).stream()
                .map(m -> Map.<String, Object>of(
                        "score", m.score(),
                        "text",  m.embedded().text()
                ))
                .toList();
    }


    @GetMapping("/chunks")
    public Map<String, Object> chunks() throws IOException {
        String text = new String(
                new ClassPathResource("prompts/yard-manual.txt").getInputStream().readAllBytes(),
                StandardCharsets.UTF_8);
        // 按 "## " 切
        String[] parts = text.split("\\n## ");

        List<Map<String, Object>> result = new ArrayList<>();
        for (String p : parts) {
            String firstLine = p.lines().findFirst().orElse("");
            result.add(Map.of(
                    "length", p.length(),
                    "title", firstLine.substring(0, Math.min(30, firstLine.length()))
            ));
        }
        return Map.of("count", parts.length, "chunks", result);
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
