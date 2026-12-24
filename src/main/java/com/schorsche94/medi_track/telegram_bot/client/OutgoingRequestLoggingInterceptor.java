package com.schorsche94.medi_track.telegram_bot.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

/** Logs request metadata without recording headers, bodies, or query parameters. */
public final class OutgoingRequestLoggingInterceptor implements ClientHttpRequestInterceptor {
    private static final Logger log = LoggerFactory.getLogger(OutgoingRequestLoggingInterceptor.class);
    private final String destination;

    public OutgoingRequestLoggingInterceptor(String destination) {
        this.destination = destination;
    }

    @Override
    public ClientHttpResponse intercept(org.springframework.http.HttpRequest request,
                                        byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        long startedAt = System.nanoTime();
        String method = request.getMethod().name();
        String path = request.getURI().getPath();
        try {
            ClientHttpResponse response = execution.execute(request, body);
            log.info("Outgoing HTTP request destination={} method={} path={} status={} durationMs={}",
                    destination, method, path, response.getStatusCode().value(), elapsedMs(startedAt));
            return response;
        } catch (IOException | RuntimeException exception) {
            log.warn("Outgoing HTTP request failed destination={} method={} path={} errorType={} durationMs={}",
                    destination, method, path, exception.getClass().getSimpleName(), elapsedMs(startedAt));
            throw exception;
        }
    }

    private long elapsedMs(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }
}
