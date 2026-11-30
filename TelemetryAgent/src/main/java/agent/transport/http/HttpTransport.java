package agent.transport.http;

import agent.searialization.JacksonTelemetrySerializer;
import agent.telemetry.TelemetryBatch;
import agent.transport.TelemetryTransport;
import exceptions.TransportException;
import identity.service.IdentityService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class HttpTransport implements TelemetryTransport {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient client;
    private final JacksonTelemetrySerializer serializer;
    private final URI uri;
    private final IdentityService identityService;


    public HttpTransport(HttpClient client, JacksonTelemetrySerializer serializer, URI uri, IdentityService identityService) {
        this.client = client;
        this.serializer = serializer;
        this.uri = uri;
        this.identityService = identityService;
    }


    @Override
    public void send(TelemetryBatch telemetryBatch) {

        String serialized = serializer.serialize(telemetryBatch);

        String agentToken = identityService.getIdentity().getAgentToken();
        HttpRequest request = buildRequest(serialized, uri, agentToken);

        try {

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new TransportException(
                        "Failed to send telemetry. HTTP Status: " + response.statusCode());
            }

        } catch (IOException e) {
            throw new TransportException("I/O error while sending telemetry.", e);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransportException("HTTP request interrupted.", e);
        }
    }

    private HttpRequest buildRequest(String serialized, URI uri, String agentToken) {
        return HttpRequest.newBuilder()
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + agentToken)
                .timeout(REQUEST_TIMEOUT)
                .POST(HttpRequest.BodyPublishers.ofString(serialized))
                .uri(uri)
                .build();
    }
}
