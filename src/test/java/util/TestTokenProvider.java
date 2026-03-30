package util;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Component
public class TestTokenProvider {

  public static String getAccessToken(
    String tokenEndpoint,
    String clientId,
    String clientSecret
  ) {

    WebClient client = WebClient.builder().build();

    String basicAuth = Base64.getEncoder()
      .encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));

    return client.post()
      .uri(tokenEndpoint)
      .header(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth)
      .contentType(MediaType.APPLICATION_FORM_URLENCODED)
      .bodyValue("grant_type=client_credentials&scope=https://my-api.local/read")
      .retrieve()
      .bodyToMono(JsonNode.class)
      .map(json -> json.get("access_token").asString())
      .block();
  }
}
