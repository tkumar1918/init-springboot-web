package dev.tushar.projectgen.service;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import dev.tushar.projectgen.exception.ProjectGenerationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DownloaderServiceTest {

    private HttpServer server;
    private DownloaderService downloaderService;
    private final AtomicReference<HttpExchange> receivedExchange = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/starter.zip";
        downloaderService = new DownloaderService(HttpClient.newHttpClient(), baseUrl);
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void downloadsZipOnSuccess() {
        byte[] payload = "PK-simulated-zip-bytes".getBytes(StandardCharsets.UTF_8);
        server.createContext("/starter.zip", new FixedResponseHandler(200, payload, receivedExchange));

        byte[] result = downloaderService.downloadProjectZip("artifactId=myapp&javaVersion=21");

        assertThat(result).isEqualTo(payload);
        assertThat(receivedExchange.get()).isNotNull();
        assertThat(receivedExchange.get().getRequestMethod()).isEqualTo("POST");
        assertThat(receivedExchange.get().getRequestHeaders().getFirst("Content-Type"))
                .isEqualTo("application/x-www-form-urlencoded");
    }

    @Test
    void throwsOnNon200Response() {
        server.createContext("/starter.zip",
                new FixedResponseHandler(400, "bad request".getBytes(StandardCharsets.UTF_8), receivedExchange));

        assertThatThrownBy(() -> downloaderService.downloadProjectZip("artifactId=myapp"))
                .isInstanceOf(ProjectGenerationException.class)
                .hasMessageContaining("Status: 400")
                .hasMessageContaining("bad request");
    }

    @Test
    void handlesNullBodyOnErrorResponse() {
        server.createContext("/starter.zip", new NullBodyHandler(500, receivedExchange));

        assertThatThrownBy(() -> downloaderService.downloadProjectZip("artifactId=myapp"))
                .isInstanceOf(ProjectGenerationException.class)
                .hasMessageContaining("Status: 500");
    }

    private static class FixedResponseHandler implements HttpHandler {
        private final int status;
        private final byte[] body;
        private final AtomicReference<HttpExchange> sink;

        FixedResponseHandler(int status, byte[] body, AtomicReference<HttpExchange> sink) {
            this.status = status;
            this.body = body;
            this.sink = sink;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            sink.set(exchange);
            // drain the request body
            exchange.getRequestBody().readAllBytes();
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        }
    }

    private static class NullBodyHandler implements HttpHandler {
        private final int status;
        private final AtomicReference<HttpExchange> sink;

        NullBodyHandler(int status, AtomicReference<HttpExchange> sink) {
            this.status = status;
            this.sink = sink;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            sink.set(exchange);
            exchange.getRequestBody().readAllBytes();
            // response code with -1 signals no body
            exchange.sendResponseHeaders(status, -1);
            exchange.getResponseBody().close();
        }
    }
}
