package ServiceLayer.account;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * Settings of the demo environment.
 *
 * @param loadData     fills an empty database with fictitious data
 * @param showcase     replaces the technical names of that data with realistic ones
 * @param loginEnabled lets visitors log in by choosing a role
 * @param resetCron    when the demo data is restored, or "-" for never
 */
@ConfigurationProperties("superlee.demo")
public record DemoProperties(@DefaultValue("false") boolean loadData, @DefaultValue("false") boolean showcase,
                             @DefaultValue("false") boolean loginEnabled, @DefaultValue("-") String resetCron,
                             @DefaultValue List<DemoAccount> accounts) {
    public record DemoAccount(String key, String label, String description, String username) {}

    /** Accounts a visitor can choose. They must keep working, so their name, roles and contract cannot be changed and they cannot be dismissed. */
    public boolean isLoginAccount(String username) {
        return loginEnabled && accounts.stream().anyMatch(account -> account.username().equals(username));
    }
}
