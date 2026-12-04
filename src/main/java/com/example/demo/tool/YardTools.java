package com.example.demo.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

public class YardTools {
    @Tool("查询今天天气如何")
    public String checkAvailability(@P("日期，格式 yyyy-MM-dd,例如2026-12-05")String date){
        System.out.println("[工具被调用] checkAvailability("+date+")");
        return date + "还有3个空位";
    }

}
