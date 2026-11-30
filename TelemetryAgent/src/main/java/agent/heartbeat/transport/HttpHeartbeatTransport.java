package agent.heartbeat.transport;

import exceptions.TransportException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class HttpHeartbeatTransport implements HeartbeatTransport {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient client;
    private final URI uri;
    private final String agentToken;


    public HttpHeartbeatTransport(HttpClient client, URI uri, String agentToken) {
        this.client = client;
        this.uri = uri;
        this.agentToken = agentToken;
    }

    @Override
    public String sendHeartbeat() {

        HttpRequest request = buildRequest();

        try {

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return response.body();
            }

            throw new TransportException(
                    "Heartbeat failed with status: " + response.statusCode()
            );

        } catch (IOException e) {
            throw new TransportException("Unable to send heartbeat.", e);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransportException("Heartbeat interrupted.", e);
        }
    }

    private HttpRequest buildRequest() {

        return HttpRequest.newBuilder()
                .uri(uri)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + agentToken)
                .timeout(REQUEST_TIMEOUT)
                .PUT(HttpRequest.BodyPublishers.noBody())
                .build();
    }
}
