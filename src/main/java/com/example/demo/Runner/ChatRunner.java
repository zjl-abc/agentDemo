package com.example.demo.Runner;

import com.example.demo.Service.ChatService;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.Scanner;

//@Component
public class ChatRunner {

    private final ChatService chatService;

    public ChatRunner(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostConstruct
    public void init() {
        // 多轮对话测试
        System.out.println("===== 开始对话 （输入 exit / quit / 退出 结束=====）");
        Scanner scanner = new Scanner(System.in);
        while(true){
            System.out.print("用户：");
            String question = scanner.nextLine().trim();
            if(question.isEmpty()){
                continue;
            }
            if("exit".equalsIgnoreCase(question)
                || "quit".equalsIgnoreCase(question)
                || "退出".equals(question)) {
                System.out.println("====== 对话结束 ======");
                break;
                }

            // AI 回复要等网络请求几秒，先给提示，避免误以为卡住而在等待时乱输入
            System.out.println("AI 思考中…请稍候，此时请勿输入");
            System.out.println("AI:" + chatService.chat(question));
            }
          scanner.close();
        }


    }


