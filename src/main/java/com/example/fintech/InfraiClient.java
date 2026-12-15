package com.example.fintech;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiClient {
  private final HttpClient http = HttpClient.newHttpClient();
  private final String key = System.getenv("INFRAI_API_KEY");
  private static final String BASE = "https://api.infrai.cc";

  public InfraiClient() {
    if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
  }

  public String call(String method, String path, String body) throws Exception {
    HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(BASE + path))
        .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + key)
        .header("Content-Type", "application/json").method(method,
            body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
    int attempts = 0;
    while (true) {
      HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
      String env = r.body();
      if (env.contains("\"ok\":true")) return env;
      if (r.statusCode() == 429 && attempts++ < 3) { Thread.sleep((long) Math.pow(2, attempts) * 250); continue; }
      throw new IllegalStateException("Infrai request rejected: " + error(env));
    }
  }

  private static String error(String env) {
    Matcher m = Pattern.compile("\\\"code\\\"\\s*:\\s*\\\"([^\"]+)").matcher(env);
    return m.find() ? m.group(1) : "unknown error";
  }

  public void ensureBucket(String bucket) throws Exception {
    // canonical usage: storage.bucket.create
    call("POST", "/v1/storage/bucket/create", "{\"name\":\"" + bucket + "\"}");
  }

  public void put(String bucket, String key, String json, String idempotencyKey) throws Exception {
    String encoded = java.util.Base64.getEncoder().encodeToString(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    call("PUT", "/v1/storage/object/put/" + bucket + "/" + key,
        "{\"data_base64\":\"" + encoded + "\",\"content_type\":\"application/json\",\"idempotency_key\":\"" + idempotencyKey + "\"}");
  }
}
