package com.example.demo.Service;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class ManualRagService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> store = new InMemoryEmbeddingStore<>();

    public ManualRagService(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    /** 启动时：切块 → 转向量 → 入库 */
    @PostConstruct
    public void init() throws IOException {
        String text = new String(
                new ClassPathResource("prompts/yard-manual.txt").getInputStream().readAllBytes(),
                StandardCharsets.UTF_8);

        String[] parts = text.split("\n## ");

        // 从 1 开始：跳过第 0 块（那是人设，留在 SystemMessage 里）
        for (int i = 1; i < parts.length; i++) {
            String chunk = "## " + parts[i];                  // 补回标题
            store.add(embeddingModel.embed(chunk).content(), TextSegment.from(chunk));
        }
        System.out.println("[RAG] 已入库 " + (parts.length - 1) + " 块");
    }

    /** 检索：问题 → 向量 → 找最像的 k 块 */
    public List<EmbeddingMatch<TextSegment>> search(String question, int topK, double minScore) {
        Embedding queryVector = embeddingModel.embed(question).content();

        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryVector)
                .maxResults(topK)
                .minScore(minScore)
                .build();

        return store.search(request).matches();
    }
}