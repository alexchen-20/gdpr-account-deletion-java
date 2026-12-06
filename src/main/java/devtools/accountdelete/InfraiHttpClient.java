package devtools.accountdelete;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public class InfraiHttpClient {
    private final String baseUrl;
    private final String apiKey;
    private final HttpClient http;

    public InfraiHttpClient(String baseUrl, String apiKey) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public String get(String path) throws IOException, InterruptedException {
        return send("GET", path, "");
    }

    public String post(String path, String json) throws IOException, InterruptedException {
        return send("POST", path, json);
    }

    public String delete(String path) throws IOException, InterruptedException {
        return send("DELETE", path, "");
    }

    private String send(String method, String path, String json) throws IOException, InterruptedException {
        if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json))
                .build();
        for (int attempt = 0; attempt < 3; attempt++) {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            boolean ok = body.contains("\"ok\":true");
            if (!ok) throw envelopeError(body, response.statusCode());
            if (response.statusCode() != 429) return body;
            long delay = response.headers().firstValue("Retry-After").map(Long::parseLong).orElse(1L);
            Thread.sleep(Math.min(delay, 8L) * 1000L * (1L << attempt));
        }
        throw new InfraiException("RATE_LIMITED", "retry budget exhausted", 429);
    }

    private InfraiException envelopeError(String body, int status) {
        String code = body.contains("code") ? "BUSINESS_REJECTION" : "INVALID_ENVELOPE";
        return new InfraiException(code, body, status);
    }
}
