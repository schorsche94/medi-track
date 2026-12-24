package com.schorsche94.medi_track.telegram_bot.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;

@Component
public class KeycloakTokenProvider {
    private static final String REQUIRED_SCOPES = "medi-track.read medi-track.write";
    private static final long REFRESH_BEFORE_EXPIRY_SECONDS = 20;

    private final RestClient authClient;
    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;
    private String accessToken;
    private Instant expiresAt = Instant.EPOCH;

    public KeycloakTokenProvider(
            @Value("${bot.oauth.token-url:http://localhost:8180/realms/medi-track/protocol/openid-connect/token}") String tokenUrl,
            @Value("${bot.oauth.client-id:medi-track-bot}") String clientId,
            @Value("${bot.oauth.client-secret:}") String clientSecret) {
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.authClient = RestClient.builder()
                .requestInterceptor(new OutgoingRequestLoggingInterceptor("Keycloak"))
                .build();
    }

    public synchronized String accessToken() {
        if (isCachedTokenValid()) {
            return accessToken;
        }
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new IllegalStateException("BOT_OAUTH_CLIENT_SECRET is not configured");
        }

        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("scope", REQUIRED_SCOPES);

        TokenResponse response = authClient.post()
                .uri(tokenUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);
        if (response == null || response.accessToken() == null || response.accessToken().isBlank()) {
            throw new IllegalStateException("Keycloak did not return an access token");
        }

        accessToken = response.accessToken();
        expiresAt = Instant.now().plusSeconds(response.expiresIn());
        return accessToken;
    }

    private boolean isCachedTokenValid() {
        return accessToken != null && Instant.now().isBefore(expiresAt.minusSeconds(REFRESH_BEFORE_EXPIRY_SECONDS));
    }

    private record TokenResponse(String access_token, long expires_in) {
        String accessToken() { return access_token; }
        long expiresIn() { return expires_in; }
    }
}
