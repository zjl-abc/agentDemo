package com.example.demo.controller;

import com.example.demo.Service.ZhipuVideoService;
import com.example.demo.Task.VideoTask;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 文生视频：两段式
 *   ① POST /demo/video?prompt=xxx   立刻返回 taskId（不等生成完）
 *   ② GET  /demo/video/{taskId}     前端每 3 秒查一次，直到 status=SUCCESS
 */
@RestController
@RequestMapping("/demo/video")
public class VideoController {

    private final ZhipuVideoService videoService;

    public VideoController(ZhipuVideoService videoService) {
        this.videoService = videoService;
    }

    /** 提交任务。用 POST 是因为它会「创建一个任务」，不是幂等读取。 */
    @PostMapping
    public Map<String, String> submit(@RequestParam String prompt) {
        return Map.of("taskId", videoService.submit(prompt));
    }

    /** 查询状态。查不到返回 404。 */
    @GetMapping("/{taskId}")
    public ResponseEntity<?> query(@PathVariable String taskId) {

        VideoTask task = videoService.query(taskId);

        if (task == null) {
            return ResponseEntity.notFound().build();
        }

        // 不能用 Map.of(...)：它在值为 null 时会抛 NullPointerException。
        // url / cover 在 PROCESSING 阶段是空串，将来也可能为 null。
        Map<String, Object> body = new HashMap<>();
        body.put("status", task.status());
        body.put("url",    task.url());
        body.put("cover",  task.coverUrl());

        return ResponseEntity.ok(body);
    }
}
