package com.porto.rastreadorhabitos;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "server.address=127.0.0.1",
    "spring.datasource.url=jdbc:h2:mem:security_test",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.h2.console.enabled=false",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class RastreadorHabitosApplicationTests {

    @Test
    void contextLoads() {
    }


    @LocalServerPort
    int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> request(String method, String path, String json) throws Exception {
        var body = json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json);
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/habits" + path))
                .header("Content-Type", "application/json").method(method, body).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void crudAndClientSuppliedId() throws Exception {
        var created = request("POST", "", """
            {"name":"synthetic-initial","startDate":"2026-01-01","completed":false}
            """);
        assertEquals(200, created.statusCode(), created.body());
        var matcher = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(created.body());
        assertTrue(matcher.find(), created.body());
        String id = matcher.group(1);
        var overwrite = request("POST", "", """
            {"name":"synthetic-updated","startDate":"2026-01-02","completed":true}
            """.strip().replaceFirst("\\{", "{\"id\":" + id + ","));
        assertEquals(400, overwrite.statusCode(), overwrite.body());
        assertTrue(request("GET", "/" + id, null).body().contains("synthetic-initial"));
        var update = request("PUT", "/" + id, """
            {"name":"synthetic-updated","startDate":"2026-01-02","completed":true}
            """);
        assertEquals(200, update.statusCode(), update.body());
        assertTrue(request("GET", "/" + id, null).body().contains("synthetic-updated"));
        assertTrue(request("DELETE", "/" + id, null).statusCode() / 100 == 2);
        var list = request("GET", "", null);
        assertEquals(200, list.statusCode());
        assertEquals("[]", list.body());
    }
}
