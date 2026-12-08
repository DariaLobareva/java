package com.example.restaurant.client.api;

import com.example.restaurant.client.model.ApiError;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Транспорт до REST API: HTTP-запросы, JSON и авторизация HTTP Basic.
 * Логин и пароль передаются в каждом запросе (сервер не хранит сессий) и нигде не записываются.
 */
public class ApiClient {

    private static final System.Logger LOG = System.getLogger(ApiClient.class.getName());

    private final HttpClient http;
    private final ObjectMapper json;
    private final String baseUrl;
    private String authorization;

    public ApiClient(String baseUrl) {
        this.baseUrl = normalize(baseUrl);
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        this.json = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
    }

    /** Адрес без завершающего «/»; если схема не указана — http:// */
    static String normalize(String url) {
        String u = url == null ? "" : url.trim();
        if (u.isEmpty()) {
            throw new IllegalArgumentException("Укажите адрес сервера");
        }
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = "http://" + u;
        }
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        try {
            URI.create(u).toURL();
        } catch (Exception e) {
            throw new IllegalArgumentException("Некорректный адрес сервера: " + url);
        }
        return u;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    /** Полный адрес картинки с сервера ("/images/x.jpg" → "http://host/images/x.jpg") */
    public String resolve(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        return path.startsWith("http") ? path : baseUrl + (path.startsWith("/") ? "" : "/") + path;
    }

    public void setCredentials(String login, String password) {
        String token = Base64.getEncoder().encodeToString((login + ":" + password).getBytes(StandardCharsets.UTF_8));
        this.authorization = "Basic " + token;
    }

    public void clearCredentials() {
        this.authorization = null;
    }

    // ===================== HTTP-методы =====================

    public <T> T get(String path, Map<String, ?> params, TypeReference<T> type) {
        return send("GET", path + query(params), null, type);
    }

    public <T> T post(String path, Object body, TypeReference<T> type) {
        return send("POST", path, body, type);
    }

    public <T> T put(String path, Object body, TypeReference<T> type) {
        return send("PUT", path, body, type);
    }

    public void delete(String path) {
        send("DELETE", path, null, null);
    }

    /** Строка параметров ?a=1&b=2; пустые значения пропускаются */
    static String query(Map<String, ?> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        StringJoiner joiner = new StringJoiner("&", "?", "");
        joiner.setEmptyValue("");
        params.forEach((key, value) -> {
            if (value != null && !value.toString().isBlank()) {
                joiner.add(key + "=" + URLEncoder.encode(value.toString(), StandardCharsets.UTF_8));
            }
        });
        return joiner.toString();
    }

    /** Удобный конструктор параметров: params("a", 1, "b", null) */
    public static Map<String, Object> params(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            map.put(keyValues[i].toString(), keyValues[i + 1]);
        }
        return map;
    }

    private <T> T send(String method, String path, Object body, TypeReference<T> type) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json");
        if (authorization != null) {
            builder.header("Authorization", authorization);
        }
        try {
            if (body != null) {
                builder.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
            } else {
                builder.method(method, HttpRequest.BodyPublishers.noBody());
            }
            HttpResponse<byte[]> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
            LOG.log(System.Logger.Level.DEBUG, "{0} {1} -> {2}", method, path, response.statusCode());
            if (response.statusCode() >= 400) {
                throw toException(response);
            }
            if (type == null || response.body().length == 0) {
                return null;
            }
            return json.readValue(response.body(), type);
        } catch (HttpConnectTimeoutException | ConnectException e) {
            throw unavailable(e);
        } catch (HttpTimeoutException e) {
            throw new ApiException("Сервер не ответил вовремя. Повторите попытку позже.", e);
        } catch (IOException e) {
            if (e.getCause() instanceof ConnectException) {
                throw unavailable(e);
            }
            throw new ApiException("Ошибка связи с сервером: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("Запрос прерван", e);
        }
    }

    private ApiException unavailable(Exception e) {
        return new ApiException("Не удалось подключиться к серверу " + baseUrl
                + ".\nПроверьте, что сервер запущен и адрес указан верно.", e);
    }

    /** Ответ с ошибкой → ApiException с сообщением сервера (или общим текстом по коду) */
    private ApiException toException(HttpResponse<byte[]> response) {
        int status = response.statusCode();
        try {
            ApiError error = json.readValue(response.body(), ApiError.class);
            if (error != null && error.message() != null) {
                String message = status == 401 ? "Неверный логин или пароль" : error.message();
                return new ApiException(status, message, error.fieldErrors());
            }
        } catch (IOException ignored) {
            // тело не JSON — сообщение по коду ответа
        }
        return new ApiException(status, switch (status) {
            case 401 -> "Неверный логин или пароль";
            case 403 -> "Недостаточно прав для этого действия";
            case 404 -> "Запрошенные данные не найдены";
            default -> "Ошибка сервера (код " + status + ")";
        }, Map.of());
    }
}
