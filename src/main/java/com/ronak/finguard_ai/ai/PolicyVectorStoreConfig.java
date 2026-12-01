package com.ronak.finguard_ai.ai;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class PolicyVectorStoreConfig {

    @Bean
    public VectorStore policyVectorStore(EmbeddingModel embeddingModel) {
        // SimpleVectorStore stores policy embeddings in memory
        SimpleVectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();

        List<Document> bankPolicies = List.of(
                new Document("RULE-01: Duplicate charges under 5000 INR with verified settlement must be AUTO_REFUND."),
                new Document("RULE-02: Non-delivery of food or goods under 2000 INR must be AUTO_REFUND."),
                new Document("RULE-03: Any dispute above 5000 INR or when Core Banking is offline must be ESCALATE_TO_AGENT."),
                new Document("RULE-04: Vague reasons with no clear issue must be REJECT."),
                new Document("RULE-05: If a customer already has 2 or more disputed or refunded transactions in their account history, flag for fraud review and ESCALATE_TO_AGENT regardless of amount.")
        );

        vectorStore.add(bankPolicies);
        return vectorStore;
    }
}