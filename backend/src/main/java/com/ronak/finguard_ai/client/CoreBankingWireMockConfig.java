package com.ronak.finguard_ai.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.context.annotation.Configuration;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

@Configuration
public class CoreBankingWireMockConfig {

    private WireMockServer wireMockServer;

    @PostConstruct
    public void startStubServer() {
        wireMockServer = new WireMockServer(8089);
        wireMockServer.start();

        // Stub 1: Normal settled transaction response
        wireMockServer.stubFor(get(urlPathMatching("/core-bank/settlement/TXN-.*"))
                .atPriority(2)
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "transactionRef": "VERIFIED_BY_STUB",
                                  "settlementState": "SETTLED_DUPLICATE_FLAG",
                                  "networkReference": "VISA-NET-994821"
                                }
                                """)));

        // Stub 2: Simulated downstream 503 outage for refs starting with TXN-ERR
        wireMockServer.stubFor(get(urlPathMatching("/core-bank/settlement/TXN-ERR.*"))
                .atPriority(1)
                .willReturn(aResponse()
                        .withStatus(503)
                        .withBody("Core Banking Mainframe Unavailable")));
    }

    @PreDestroy
    public void stopStubServer() {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            wireMockServer.stop();
        }
    }

}