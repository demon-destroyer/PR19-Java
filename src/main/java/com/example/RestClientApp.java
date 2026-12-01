package com.example;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RestClientApp {

    private static final Logger LOGGER = Logger.getLogger(RestClientApp.class.getName());
    private static final Gson GSON = new Gson();
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public static void main(String[] args) {
        // 1. Успішний GET-запит (200 OK)
        executeGet("https://jsonplaceholder.typicode.com/posts/1");

        // 2. Успішний POST-запит (201 Created)
        Post newPost = new Post(null, 1, "Lab Work HTTP", "Testing POST request with Java HttpClient");
        executePost("https://jsonplaceholder.typicode.com/posts", newPost);

        // 3. Обробка клієнтської помилки (404 Not Found)
        executeGet("https://jsonplaceholder.typicode.com/posts/999999");

        // 4. Обробка серверної помилки (500 Internal Server Error)
        executeGet("https://httpbin.org/status/500");
    }

    private static void executeGet(String url) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .header("Accept", "application/json")
                .build();

        sendAndHandle(request).ifPresent(RestClientApp::parseAndPrintPost);
    }

    private static void executePost(String url, Post payload) {
        String jsonBody = GSON.toJson(payload);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Accept", "application/json")
                .build();

        sendAndHandle(request).ifPresent(RestClientApp::parseAndPrintPost);
    }

    // Виконує запит, логує результат і повертає тіло відповіді лише для 2xx
    private static Optional<String> sendAndHandle(HttpRequest request) {
        LOGGER.info(() -> String.format("REQUEST  -> %s %s", request.method(), request.uri()));

        try {
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            String body = response.body();

            if (status >= 200 && status < 300) {
                LOGGER.info(() -> String.format("RESPONSE <- %d OK (довжина тіла: %d байт)", status, body.length()));
                return Optional.of(body);
            } else if (status >= 400 && status < 500) {
                LOGGER.warning(() -> String.format("CLIENT ERROR <- %d для %s", status, request.uri()));
            } else if (status >= 500 && status < 600) {
                LOGGER.severe(() -> String.format("SERVER ERROR <- %d для %s", status, request.uri()));
            } else {
                LOGGER.info(() -> String.format("OTHER STATUS <- %d", status));
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Помилка мережі при зверненні до " + request.uri(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.SEVERE, "Запит було перервано: " + request.uri(), e);
        }

        return Optional.empty();
    }

    private static void parseAndPrintPost(String json) {
        try {
            Post post = GSON.fromJson(json, Post.class);
            System.out.println("----------------------------------------");
            System.out.printf("ID      : %d%n", post.id());
            System.out.printf("User ID : %d%n", post.userId());
            System.out.printf("Title   : %s%n", post.title());
            System.out.printf("Body    : %s%n", post.body().replace("\n", " "));
            System.out.println("----------------------------------------");
        } catch (JsonSyntaxException e) {
            LOGGER.log(Level.SEVERE, "Не вдалося розпарсити JSON-відповідь", e);
        }
    }
}