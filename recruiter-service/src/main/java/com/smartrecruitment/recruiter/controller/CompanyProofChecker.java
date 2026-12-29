package com.smartrecruitment.recruiter.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Component
public class CompanyProofChecker {
    private final RestClient agent;
    private record Match(boolean matched) {}

    public CompanyProofChecker(@Value("${app.agent.url:http://localhost:8000}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(35000);
        agent = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public void check(MultipartFile proof, String name, String registration) {
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("file", proof.getResource());
        form.add("name", name);
        form.add("registration", registration);
        try {
            Match result = agent.post().uri("/company-check").contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form).retrieve().body(Match.class);
            if (result == null || !result.matched()) throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY);
        } catch (HttpClientErrorException ex) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }
}
