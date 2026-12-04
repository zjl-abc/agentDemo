package com.example.demo.controller;

import dev.langchain4j.data.image.Image;
import dev.langchain4j.model.image.ImageModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/demo/image")
public class ImageController {
    private final ImageModel imageModel;

    public ImageController(ImageModel imageModel) {
        this.imageModel = imageModel;

    }

    @GetMapping
    public Map<String,String> gen(@RequestParam String prompt){
        Image img = imageModel.generate(prompt).content();
        return Map.of("url",img.url().toString());
    }


}
