package ApiLayer;

import config.SuperLeeApplication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import support.DatabaseExtension;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The server behind a proxy that terminates TLS and reports the original request in headers. */
@ExtendWith(DatabaseExtension.class)
@SpringBootTest(classes = SuperLeeApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.forward-headers-strategy=framework")
@ActiveProfiles("test")
class ReverseProxyTest {
    private static final String SITE = "shop.example";
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    private int login(String password, String clientAddress, boolean forwarded) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/auth/login"))
                .header("Content-Type", "application/json")
                .header("Origin", "https://" + SITE)
                .header("X-Forwarded-For", clientAddress)
                .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"e_1_b0_Cashier\",\"password\":\"" + password + "\"}"));
        if (forwarded) {
            request.header("X-Forwarded-Proto", "https").header("X-Forwarded-Host", SITE);
        }
        return CLIENT.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void thePagesOwnAddressIsRecognisedBehindTheProxy() throws Exception {
        assertEquals(200, login("e_1_b0_Cashier", "203.0.113.10", true));
        // Without the headers the request looks as if another site had sent it
        assertEquals(403, login("e_1_b0_Cashier", "203.0.113.10", false));
    }

    @Test
    void wrongPasswordsBlockOnlyTheClientThatSentThem() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertEquals(401, login("wrong", "203.0.113.20", true));
        }
        assertEquals(429, login("e_1_b0_Cashier", "203.0.113.20", true));
        assertEquals(200, login("e_1_b0_Cashier", "203.0.113.21", true));
    }
}
