package DomainLayer;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Passwords are stored as BCrypt hashes only. */
public final class PasswordHasher {
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private PasswordHasher() {}

    public static String hash(String password) {
        return ENCODER.encode(password);
    }

    public static boolean matches(String password, String hash) {
        return password != null && hash != null && ENCODER.matches(password, hash);
    }
}
