package ServiceLayer.account;

import java.util.List;
import java.util.Set;

/** The user of a request. It is read from the database every time, so a change of roles takes effect at once. */
public record Account(String username, String fullName, int branchId, String branchCity, List<String> roles, Set<Permission> permissions, boolean demo) {
    public boolean may(Permission permission) {
        return permissions.contains(permission);
    }
}
