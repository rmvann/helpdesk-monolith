package com.rv.helpdeskmonolith.service.escalation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Builds the escalation chain in order: Tier 1 -> Tier 2 -> Manager. */
@Configuration
public class EscalationChainConfig {

    @Bean
    public EscalationHandler escalationChain() {
        EscalationHandler first = new Tier1EscalationHandler();
        first.linkWith(new Tier2EscalationHandler())
                .linkWith(new ManagerEscalationHandler());
        return first;
    }
}
