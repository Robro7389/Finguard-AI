package com.ronak.finguard_ai.ai;

public record AiDisputeDecision(
        String decision,       // AUTO_REFUND, ESCALATE_TO_AGENT, or REJECT
        String policyRuleUsed, // Which bank rule applied
        String explanation     // Simple explanation for the customer
) {}