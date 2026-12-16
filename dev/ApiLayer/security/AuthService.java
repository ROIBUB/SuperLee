package ApiLayer.security;

import ServiceLayer.account.Account;
import ServiceLayer.account.AccountDao;
import ServiceLayer.account.DemoProperties;
import DomainLayer.BusinessException;
import DomainLayer.EmployeeController;
import DomainLayer.PasswordHasher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * A login creates a short-lived access token, which the browser keeps in memory only, and a session token
 * in a cookie that scripts cannot read. The database stores only the hash of the session token.
 */
@Service
@ConditionalOnWebApplication
public class AuthService {
    /** Compared with the password of unknown users, so the response time does not reveal which users exist. */
    private static final String DUMMY_HASH = PasswordHasher.hash("no such user");

    private final AccountDao accounts;
    private final EmployeeController employees;
    private final JwtEncoder encoder;
    private final SecurityProperties security;
    private final DemoProperties demo;
    private final LoginThrottle throttle;
    private final SecureRandom random = new SecureRandom();

    public AuthService(AccountDao accounts, EmployeeController employees, JwtEncoder encoder, SecurityProperties security,
                       DemoProperties demo, LoginThrottle throttle) {
        this.accounts = accounts;
        this.employees = employees;
        this.encoder = encoder;
        this.security = security;
        this.demo = demo;
        this.throttle = throttle;
    }

    public record Session(String accessToken, long expiresInSeconds, Account user) {}

    public record NewSession(Session session, String refreshToken) {}

    public NewSession login(String username, String password, String clientAddress) {
        String client = username.toLowerCase() + "|" + clientAddress;
        throttle.check(client);
        boolean correct = PasswordHasher.matches(password, accounts.findPasswordHash(username).orElse(DUMMY_HASH));
        Optional<Account> account = correct ? accounts.findActive(username) : Optional.empty();
        if (account.isEmpty()) {
            throttle.failed(client);
            throw new BadCredentialsException("Incorrect username or password");
        }
        throttle.succeeded(client);
        return start(account.get());
    }

    public NewSession demoLogin(String key) {
        if (!demo.loginEnabled()) {
            throw BusinessException.notFound("The demo is not available");
        }
        Account account = demo.accounts().stream().filter(candidate -> candidate.key().equals(key)).findFirst()
                .flatMap(candidate -> accounts.findActive(candidate.username())).filter(Account::demo)
                .orElseThrow(() -> BusinessException.notFound("This demo account is not available"));
        return start(account);
    }

    private NewSession start(Account account) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        accounts.saveRefreshToken(hash(refreshToken), account.username(), security.sessionValidity());
        return new NewSession(session(account), refreshToken);
    }

    /** Creates a new access token as long as the session is valid and the user still works here. */
    public Optional<Session> refresh(String refreshToken) {
        return accounts.findRefreshTokenOwner(hash(refreshToken)).flatMap(accounts::findActive).map(this::session);
    }

    public void logout(String refreshToken) {
        accounts.deleteRefreshToken(hash(refreshToken));
    }

    /** Also ends all other sessions of the user. */
    @Transactional
    public void changePassword(Account account, String current, String replacement) {
        if (account.demo()) {
            throw BusinessException.rule("The password of a demo account cannot be changed");
        }
        employees.changePassword(account.username(), current, replacement);
        accounts.deleteRefreshTokens(account.username());
    }

    private Session session(Account account) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("superlee").subject(account.username())
                .issuedAt(now).expiresAt(now.plus(security.accessTokenValidity())).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new Session(token, security.accessTokenValidity().toSeconds(), account);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
