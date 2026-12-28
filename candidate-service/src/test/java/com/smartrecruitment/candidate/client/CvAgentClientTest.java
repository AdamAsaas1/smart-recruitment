package com.smartrecruitment.candidate.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CvAgentClientTest {

    private static final OfferDto OFFER = new OfferDto(1L, "Développeur", "", "Atlas", "PUBLISHED", List.of("Java"));

    private final AtomicReference<String> received = new AtomicReference<>();
    private HttpServer server;
    private int status = 200;
    private String response = "{\"mode\":\"LOCAL\"}";

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            received.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsFileAndOffer() {
        assertEquals("LOCAL", client().analyze("%PDF-1.4".getBytes(), OFFER).get("mode").asText());
        assertTrue(received.get().contains("%PDF-1.4") && received.get().contains("\"title\":\"Développeur\""));
    }

    @Test
    void keepsTheReasonOfUnreadableFiles() {
        status = 422;
        response = "{\"detail\":{\"code\":\"SCANNED\",\"message\":\"Aucun texte lisible\"}}";
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> client().analyze(new byte[]{1}, OFFER));
        assertEquals(422, e.getStatusCode().value());
        assertEquals("Aucun texte lisible", e.getReason());
    }

    @Test
    void agentErrorOrStopGives503() {
        status = 500;
        assertEquals(503, assertThrows(ResponseStatusException.class, () -> client().analyze(new byte[]{1}, OFFER)).getStatusCode().value());
        CvAgentClient client = client();
        server.stop(0);
        assertEquals(503, assertThrows(ResponseStatusException.class, () -> client.analyze(new byte[]{1}, OFFER)).getStatusCode().value());
    }

    private CvAgentClient client() {
        return new CvAgentClient("http://localhost:" + server.getAddress().getPort(), new ObjectMapper());
    }
}
