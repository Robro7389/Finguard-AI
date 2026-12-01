package com.ronak.finguard_ai.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Slf4j
@Service
public class DisputeAiService {

    private final ChatClient chatClient;
    private final AccountHistoryTools accountHistoryTools;
    private final BeanOutputConverter<AiDisputeDecision> outputConverter;

    public DisputeAiService(ChatClient.Builder builder,
                            VectorStore policyVectorStore,
                            AccountHistoryTools accountHistoryTools) {
        this.accountHistoryTools = accountHistoryTools;
        this.outputConverter = new BeanOutputConverter<>(AiDisputeDecision.class);
        this.chatClient = builder
                .defaultSystem("""
                        You are a strict Banking Dispute Resolution AI for FinGuard Bank.
                        Step 1: ALWAYS call the countPastDisputes tool with the customer's accountNumber first.
                        Step 2: Read ALL retrieved policy rules carefully.
                        Step 3: RULE-05 OVERRIDES RULE-01 and RULE-02! If countPastDisputes is 2 or greater, you MUST return ESCALATE_TO_AGENT citing RULE-05.
                        Step 4: After receiving the tool result, respond ONLY with plain text JSON (never call a tool named 'json').
                        Always cite the exact rule ID (e.g., RULE-01, RULE-05).
                        """)
                .defaultAdvisors(QuestionAnswerAdvisor.builder(policyVectorStore)
                        .searchRequest(SearchRequest.builder().topK(10).build())
                        .build())
                .build();
    }

    public AiDisputeDecision evaluateDispute(String accountNumber, String merchant, BigDecimal amount, String reason, String settlementState) {
        log.info("Sending dispute to RAG + Tool AI for account: {}, merchant: {}", accountNumber, merchant);

        String rawResponse = chatClient.prompt()
                .user(u -> u.text("""
                        Evaluate this banking dispute:
                        - Account Number: {accountNumber}
                        - Merchant: {merchant}
                        - Amount: {amount} INR
                        - Customer Reason: {reason}
                        - Core Bank Settlement Status: {settlementState}
                        
                        {format}
                        """)
                        .param("accountNumber", accountNumber)
                        .param("merchant", merchant)
                        .param("amount", amount)
                        .param("reason", reason)
                        .param("settlementState", settlementState)
                        .param("format", outputConverter.getFormat()))
                .tools(accountHistoryTools)
                .call()
                .content();

        return outputConverter.convert(rawResponse);
    }
}