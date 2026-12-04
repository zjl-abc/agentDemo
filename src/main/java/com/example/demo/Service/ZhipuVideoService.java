package com.example.demo.Service;

import com.example.demo.Task.VideoTask;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ZhipuVideoService {
    private final String apiKey;
    private final String baseUrl;
    private final String modelName;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // key = 智谱的任务 id；value = 缓存的查询结果
    private final Map<String, VideoTask> cache = new ConcurrentHashMap<>();


    public ZhipuVideoService(
            @Value("${zhipu.api-key}")   String apiKey,
            @Value("${zhipu.base-url}")  String baseUrl,
            @Value("${zhipu.model-name}") String modelName) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.modelName = modelName;
    }

    public String submit(String prompt){
        try{
            Map<String,Object> body = Map.of(
                    "model",modelName,
                    "prompt",prompt
            );
            String json = objectMapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/videos/generations"))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .timeout(Duration.ofSeconds(30))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            // ③ 检查状态码
            if (response.statusCode() != 200) {
                throw new RuntimeException("zhipu 提交失败 " + response.statusCode()
                        + " : " + response.body());
            }

            // ④ 解析
            JsonNode root = objectMapper.readTree(response.body());
            String taskId = root.path("id").asText();
            String status = root.path("task_status").asText();

            if (taskId.isBlank()) {
                throw new RuntimeException("没拿到任务 id：" + response.body());
            }

            // ⑤ 入库：url 和 cover 先给空串
            cache.put(taskId, new VideoTask(status, "", "", System.currentTimeMillis()));

            // ⑥ 返回
            return taskId;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("提交被中断", e);
        } catch (Exception e) {
            throw new RuntimeException("提交视频任务失败：" + e.getMessage(), e);
        }
        }

    public VideoTask query(String taskId) {

    // 闸门 ①：不认识这个 id
    VideoTask cached = cache.get(taskId);
    if (cached == null) {
        return null;
    }

    // 闸门 ②：已经是终态，直接返回，不再花钱问 provider
    if (!"PROCESSING".equals(cached.status())) {
        return cached;
    }

    // 闸门 ③：3 秒内问过了，返回旧值
    long now = System.currentTimeMillis();
    if (now - cached.lastCheckedAt() < 3000) {
        return cached;
    }

    try {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(baseUrl + "/async-result/" + taskId))
                .header("Authorization", "Bearer " + apiKey)
                .GET()
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("zhipu 查询失败 " + response.statusCode()
                    + " : " + response.body());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String status = root.path("task_status").asText();
        JsonNode vr    = root.path("video_result").path(0);
        String url     = vr.path("url").asText();
        String cover   = vr.path("cover_image_url").asText();

        // 兜底：只认 PROCESSING 和 SUCCESS，其他都当失败
        if (!"PROCESSING".equals(status) && !"SUCCESS".equals(status)) {
            System.out.println("[video] 任务 " + taskId + " 出现未知状态，body=" + response.body());
            status = "FAILED";
        }

        VideoTask updated = new VideoTask(status, url, cover, now);
        cache.put(taskId, updated);
        return updated;

    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException("查询被中断", e);
    } catch (Exception e) {
        throw new RuntimeException("查询视频任务失败：" + e.getMessage(), e);
    }
}

}


