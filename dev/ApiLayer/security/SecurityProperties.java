package ApiLayer.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.util.List;

/**
 * @param jwtSecret     signs the access tokens, at least 32 characters
 * @param secureCookies false only where the site is served over plain HTTP, such as localhost
 */
@ConfigurationProperties("superlee.security")
public record SecurityProperties(@DefaultValue("") String jwtSecret, @DefaultValue("15m") Duration accessTokenValidity,
                                 @DefaultValue("8h") Duration sessionValidity, @DefaultValue("true") boolean secureCookies,
                                 @DefaultValue List<String> allowedOrigins) {}
