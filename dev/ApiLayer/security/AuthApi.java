package ApiLayer.security;

import ServiceLayer.account.Account;
import ServiceLayer.account.DemoProperties;
import ApiLayer.security.AuthService.NewSession;
import ApiLayer.security.AuthService.Session;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
@ConditionalOnWebApplication
public class AuthApi {
    /** Other web sites cannot send this header, so they cannot use the session cookie of a visitor. */
    static final String CLIENT_HEADER = "X-SuperLee-Client";
    private static final String COOKIE = "superlee_session";

    private final AuthService auth;
    private final SecurityProperties security;
    private final DemoProperties demo;

    public AuthApi(AuthService auth, SecurityProperties security, DemoProperties demo) {
        this.auth = auth;
        this.security = security;
        this.demo = demo;
    }

    public record LoginRequest(@NotBlank @Size(max = 100) String username, @NotBlank @Size(max = 72) String password) {}

    public record DemoLoginRequest(@NotBlank String account) {}

    /** BCrypt uses at most 72 bytes of a password. */
    public record PasswordRequest(@NotBlank String currentPassword, @NotBlank @Size(min = 8, max = 72) String newPassword) {}

    public record DemoAccountView(String key, String label, String description) {}

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Log in with user name and password")
    public ResponseEntity<Session> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return started(auth.login(request.username().strip(), request.password(), http.getRemoteAddr()));
    }

    @GetMapping("/demo")
    @SecurityRequirements
    @Operation(summary = "List the demo accounts. The list is empty outside the demo environment")
    public List<DemoAccountView> demoAccounts() {
        return demo.loginEnabled() ? demo.accounts().stream().map(a -> new DemoAccountView(a.key(), a.label(), a.description())).toList() : List.of();
    }

    @PostMapping("/demo")
    @SecurityRequirements
    @Operation(summary = "Log in as a demo account without a password")
    public ResponseEntity<Session> demoLogin(@Valid @RequestBody DemoLoginRequest request) {
        return started(auth.demoLogin(request.account()));
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(summary = "Get a new access token for the session cookie. Returns 204 without a valid session")
    public ResponseEntity<Session> refresh(@RequestHeader(CLIENT_HEADER) String client, @CookieValue(name = COOKIE, required = false) String token) {
        return Optional.ofNullable(token).flatMap(auth::refresh).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/logout")
    @SecurityRequirements
    @Operation(summary = "End the session")
    public ResponseEntity<Void> logout(@RequestHeader(CLIENT_HEADER) String client, @CookieValue(name = COOKIE, required = false) String token) {
        if (token != null) {
            auth.logout(token);
        }
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    @GetMapping("/me")
    @Operation(summary = "The current user with roles and permissions")
    public Account me(@AuthenticationPrincipal Account user) {
        return user;
    }

    @PostMapping("/password")
    @Operation(summary = "Change the own password. All sessions of the user end")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Account user, @Valid @RequestBody PasswordRequest request) {
        auth.changePassword(user, request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<Session> started(NewSession login) {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(login.refreshToken(), security.sessionValidity())).body(login.session());
    }

    private String cookie(String value, Duration age) {
        return ResponseCookie.from(COOKIE, value).httpOnly(true).secure(security.secureCookies()).sameSite("Strict")
                .path("/api/v1/auth").maxAge(age).build().toString();
    }
}
