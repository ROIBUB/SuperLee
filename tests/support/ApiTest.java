package support;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Calls the API like a browser would. The password of every demo account is its user name. */
@DatabaseTest
@AutoConfigureMockMvc
public abstract class ApiTest {
    @Autowired
    protected MockMvc mvc;

    protected static String credentials(String username) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + username + "\"}";
    }

    protected String tokenOf(String username) throws Exception {
        String body = mvc.perform(post("/auth/login", null, credentials(username))).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    protected static MockHttpServletRequestBuilder get(String path, String token) {
        return with(MockMvcRequestBuilders.get("/api/v1" + path), token);
    }

    protected static MockHttpServletRequestBuilder post(String path, String token, String json) {
        return with(MockMvcRequestBuilders.post("/api/v1" + path).contentType(MediaType.APPLICATION_JSON).content(json), token);
    }

    protected static MockHttpServletRequestBuilder put(String path, String token, String json) {
        return with(MockMvcRequestBuilders.put("/api/v1" + path).contentType(MediaType.APPLICATION_JSON).content(json), token);
    }

    private static MockHttpServletRequestBuilder with(MockHttpServletRequestBuilder request, String token) {
        return token == null ? request : request.header("Authorization", "Bearer " + token);
    }
}
