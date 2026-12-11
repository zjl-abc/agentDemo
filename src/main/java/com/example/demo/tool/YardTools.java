package com.example.demo.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

public class YardTools {
    @Tool("查询某一天剩余的空位")
    public String checkAvailability(@P("日期，格式 yyyy-MM-dd,例如2026-12-05")String date){
        System.out.println("[工具被调用] checkAvailability("+date+")");
        return date + "还有3个空位";
    }


     @Tool("查询在某个时间段租用若干小时的场地价格")
     public String queryPrice(@P("开始时间，格式yyyy-MM-dd HH:mm,例如2026-12-06 15:00")String startTime,
                              @P("租用时长，单位小时，例如 2") int hours){
        System.out.println("[工具被调用] queryPrice(" + startTime + ", "+hours+")");
        int unitPrice = 120;
        return startTime+ "起租" + hours + "小时，共" + (unitPrice * hours) + "元";
     }
}
