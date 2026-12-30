package com.site.uptime;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.web.servlet.MockMvc;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:test", "app.scheduler.tick-ms=600000"})
@AutoConfigureMockMvc
class MonitoringTest {
    @Autowired MockMvc mvc;
    @MockBean JavaMailSender mail;

    String auth(String action, String user, int expected) throws Exception {
        String body = mvc.perform(post("/api/auth/" + action).contentType("application/json")
                .content("{\"email\":\"" + user + "@example.org\",\"password\":\"test-password\"}"))
                .andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
        return expected >= 400 ? "" : "Bearer " + new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(body).get("token").asText();
    }

    @Test
    void tracksOneOutageAndProtectsHistory() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var code = new AtomicInteger(500);
        server.createContext("/", x -> { x.sendResponseHeaders(code.get(), -1); x.close(); });
        server.start();
        try {
            String api = "/api/monitors";
            String h = "Authorization";
            mvc.perform(get(api)).andExpect(status().isUnauthorized());
            auth("register", "one", 201);
            auth("register", "one", 409);
            String owner = auth("login", "one", 200);
            String other = auth("register", "two", 201);
            mvc.perform(post(api).header(h, owner).contentType("application/json")
                    .content("{\"name\":\"bad\",\"type\":\"TCP\",\"target\":\"host:99999\"}"))
                    .andExpect(status().isBadRequest());
            mvc.perform(post(api).header(h, owner).contentType("application/json")
                    .content("{\"name\":\"test\",\"type\":\"HTTP\",\"target\":\"http://127.0.0.1:"
                            + server.getAddress().getPort() + "\"}")).andExpect(status().isCreated());
            String path = api + "/1";
            mvc.perform(get(path + "/history").header(h, other)).andExpect(status().isNotFound());
            mvc.perform(get("/api/status").header(h, other)).andExpect(jsonPath("$").isEmpty());
            for (int response : new int[]{500, 500, 200, 200}) {
                code.set(response);
                mvc.perform(post(path + "/check").header(h, owner)).andExpect(status().isAccepted());
            }
            verify(mail, times(2)).send(any(SimpleMailMessage.class));
            mvc.perform(get(path + "/analytics").header(h, owner)).andExpect(jsonPath("$.uptimePercent").value(50.0))
                    .andExpect(jsonPath("$.averageLatencyMs").isNumber());
            mvc.perform(get(path + "/history").header(h, owner)).andExpect(jsonPath("$.length()").value(4));
            mvc.perform(get(path + "/incidents").header(h, owner)).andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].resolvedAt").isNotEmpty());
            mvc.perform(get("/api/status").header(h, owner)).andExpect(jsonPath("$[0].status").value("UP"));
            mvc.perform(delete(path).header(h, owner)).andExpect(status().isNoContent());
        } finally {
            server.stop(0);
        }
    }
}
