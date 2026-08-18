package dev.tushar.projectgen.service;

import dev.tushar.projectgen.exception.ProjectGenerationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Service
public class DownloaderService {

    private final HttpClient httpClient;
    private final String apiUrl;

    public DownloaderService(HttpClient httpClient,
                              @Value("${spring.initializr.url:https://start.spring.io/starter.zip}") String apiUrl) {
        this.httpClient = httpClient;
        this.apiUrl = apiUrl;
    }

    public byte[] downloadProjectZip(String requestBody) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        try {
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() == 200) {
                return response.body();
            }
            String body = response.body() == null ? "" : new String(response.body());
            throw new ProjectGenerationException("Failed to download project. Status: " + response.statusCode() + ", Body: " + body);
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProjectGenerationException("An error occurred during project download.", e);
        }
    }
}