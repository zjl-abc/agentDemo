package com.example.demo.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.image.Image;


import dev.langchain4j.model.image.ImageModel;
import dev.langchain4j.model.output.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

@Component
public class SiliconFlowImageModel  implements ImageModel {
    private final String baseUrl;
    private final String modelName;
    private final String imageSize;
    private final String apiKey;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))     // 建连超时
            .build();


    public SiliconFlowImageModel(
            @Value("${siliconflow.api-key}") String apiKey,
            @Value("${siliconflow.base-url}") String baseUrl,
            @Value("${siliconflow.model-name}") String modelName,
            @Value("${siliconflow.image-size}") String imageSize) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.modelName = modelName;
        this.imageSize = imageSize;
    }

    @Override
    public Response<Image> generate(String prompt) {
        Map<String, Object> body = Map.of(
                "model", modelName,
                "prompt", prompt,
                "image_size", imageSize
        );

        try {
            String json = objectMapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/images/generations"))
                    .header("Authorization", "Bearer " + apiKey)      // ← 空格
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new RuntimeException("siliconflow 返回 " + response.statusCode()
                        + " : " + response.body());
            }            // ④
            JsonNode root = objectMapper.readTree(response.body());   // ⑤
            String url = root.path("data").path(0).path("url").asText();
            if (url.isBlank()) {
                throw new RuntimeException("没拿到 url：" + response.body());
            }
            return new Response<>(Image.builder().url(url).build());  // ⑥

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("被中断", e);
        } catch (Exception e) {
            throw new RuntimeException("生成图片失败：" + e.getMessage(), e);
        }
    }
}
