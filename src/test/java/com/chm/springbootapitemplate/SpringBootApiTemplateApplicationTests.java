package com.chm.springbootapitemplate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.localstack.LocalStackContainer;
import org.testcontainers.shaded.org.awaitility.Awaitility;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;

import java.net.URI;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static util.TestTokenProvider.getAccessToken;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SpringBootApiTemplateApplicationTests {

  @LocalServerPort
  private int port;

  private WebTestClient webTestClient;

  protected static String tokenEndpoint;
  protected static String clientId;
  protected static String clientSecret;
  protected static String userPoolId;

  static LocalStackContainer localstack = new LocalStackContainer(
    DockerImageName.parse("localstack/localstack-pro:latest"))
      .withServices("cognito-idp")
      .withEnv("LOCALSTACK_AUTH_TOKEN", System.getenv("LOCALSTACK_AUTH_TOKEN"));


  @DynamicPropertySource
  static void registerProperties(DynamicPropertyRegistry registry) {

    String endpoint = localstack.getEndpoint().toString();

    CognitoIdentityProviderClient cognito = CognitoIdentityProviderClient.builder()
      .endpointOverride(URI.create(endpoint))
      .region(Region.of(localstack.getRegion()))
      .credentialsProvider(
        StaticCredentialsProvider.create(
          AwsBasicCredentials.create(localstack.getAccessKey(), localstack.getSecretKey())
        )
      )
      .build();

    CreateUserPoolResponse userPoolResponse = cognito.createUserPool(
      CreateUserPoolRequest.builder()
        .poolName("m2m-pool")
        .build()
    );

    userPoolId = userPoolResponse.userPool().id();

    cognito.createResourceServer(CreateResourceServerRequest.builder()
      .userPoolId(userPoolId)
      .identifier("https://my-api.local")
      .name("My Local API")
      .scopes(
        ResourceServerScopeType.builder()
          .scopeName("read")
          .scopeDescription("Read access")
          .build(),
        ResourceServerScopeType.builder()
          .scopeName("write")
          .scopeDescription("Write access")
          .build()
      )
      .build()
    );

    CreateUserPoolClientResponse clientResponse = cognito.createUserPoolClient(
      CreateUserPoolClientRequest.builder()
        .userPoolId(userPoolId)
        .clientName("m2m-client")
        .generateSecret(true)
        .allowedOAuthFlows(OAuthFlowType.CLIENT_CREDENTIALS)
        .allowedOAuthScopes(
          "https://my-api.local/read",
          "https://my-api.local/write"
        )
        .allowedOAuthFlowsUserPoolClient(true)
        .build()
    );

    clientId = clientResponse.userPoolClient().clientId();
    clientSecret = clientResponse.userPoolClient().clientSecret();

    tokenEndpoint = endpoint + "/_aws/cognito-idp/oauth2/token";

    registry.add("COGNITO_AUTHORITY", () -> "http://localhost.localstack.cloud:4566/" + userPoolId);
    registry.add("COGNITO_JWKS", () -> endpoint + "/" + userPoolId + "/.well-known/jwks.json");
  }

  static {
    localstack.start();
  }

  @BeforeEach
  void setUp() {
    System.setProperty("COGNITO_AUTHORITY", "test");
    System.setProperty("COGNITO_JWKS", "test");
    webTestClient = WebTestClient.bindToServer()
      .baseUrl("http://127.0.0.1:" + port)
      .build();
  }

  @Test
  @DisplayName("MAIN should start application")
  void main_startsApplication() {
    assertDoesNotThrow(() ->
        SpringBootApiTemplateApplication.main(new String[] {})
    );
  }

  @Test
  void healthEndpoint_shouldReturnUp() {
    Awaitility.await()
      .atMost(Duration.ofSeconds(30))
      .pollInterval(Duration.ofSeconds(2))
      .untilAsserted(() -> webTestClient
        .get()
        .uri("/actuator/health")
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.status").isEqualTo("UP"));
  }

  @Test
  void helloWorld_shouldReturnUnauthorised() {
    Awaitility.await()
      .atMost(Duration.ofSeconds(30))
      .pollInterval(Duration.ofSeconds(2))
      .untilAsserted(() -> webTestClient
        .get()
        .uri("/hello")
        .exchange()
        .expectStatus().isUnauthorized());
  }

  @Test
  void helloWorld_shouldReturnHelloWorld() {
    String token = getAccessToken(
        tokenEndpoint,
        clientId,
        clientSecret
    );

    Awaitility.await()
      .atMost(Duration.ofSeconds(30))
      .pollInterval(Duration.ofSeconds(2))
      .untilAsserted(() -> webTestClient
        .get()
        .uri("/hello")
        .headers(headers ->  headers.setBearerAuth(token))
        .exchange()
        .expectStatus().isOk()
        .expectBody(String.class).isEqualTo("Hello World"));
  }
}
