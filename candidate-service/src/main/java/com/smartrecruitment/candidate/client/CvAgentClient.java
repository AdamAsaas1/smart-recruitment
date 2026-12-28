package com.smartrecruitment.candidate.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;

/** Appelle ai-cv-agent, le service Python qui lit le CV et le compare aux offres. */
@Component
public class CvAgentClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public CvAgentClient(@Value("${app.agent.url:http://localhost:8000}") String url, ObjectMapper objectMapper) {
        // HTTP/1.1 simple : le client par défaut propose HTTP/2, que le serveur Python ne connaît pas
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.objectMapper = objectMapper;
    }

    public JsonNode analyze(byte[] cv, OfferDto offer) {
        return call("/analyze", cv, "offer", offer);
    }

    public JsonNode match(byte[] cv, List<OfferDto> offers) {
        return call("/match", cv, "offers", offers);
    }

    private JsonNode call(String path, byte[] cv, String field, Object value) {
        LinkedMultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        // le vrai nom du fichier contient souvent celui du candidat : il n'est pas transmis
        body.add("file", new ByteArrayResource(cv) {
            @Override
            public String getFilename() {
                return "cv";
            }
        });
        try {
            body.add(field, objectMapper.writeValueAsString(value));
            JsonNode result = restClient.post().uri(path).contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body).retrieve().body(JsonNode.class);
            if (result == null) {
                throw unavailable();
            }
            return result;
        } catch (HttpClientErrorException.UnprocessableEntity e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, unreadableReason(e));
        } catch (RestClientException | JsonProcessingException e) {
            throw unavailable();
        }
    }

    private String unreadableReason(HttpClientErrorException e) {
        try {
            return objectMapper.readTree(e.getResponseBodyAsByteArray()).path("detail").path("message")
                    .asText("Ce CV ne peut pas être lu.");
        } catch (java.io.IOException ignored) {
            return "Ce CV ne peut pas être lu.";
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "L'analyse est indisponible pour le moment. Vous pouvez tout de même postuler.");
    }
}
