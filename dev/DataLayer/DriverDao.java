package DataLayer;

import DomainLayer.LicenseType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

/** The licences drivers hold. */
@Repository
public class DriverDao {
    private final JdbcTemplate jdbc;

    public DriverDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Set<LicenseType> findLicenses(String username) {
        Set<LicenseType> licenses = EnumSet.noneOf(LicenseType.class);
        jdbc.queryForList("SELECT license FROM employees.driver_licenses WHERE username = ?", String.class, username)
                .forEach(license -> licenses.add(LicenseType.valueOf(license)));
        return licenses;
    }

    public void replaceLicenses(String username, Collection<LicenseType> licenses) {
        jdbc.update("DELETE FROM employees.driver_licenses WHERE username = ?", username);
        for (LicenseType license : Set.copyOf(licenses)) {
            jdbc.update("INSERT INTO employees.driver_licenses (username, license) VALUES (?, ?)", username, license.name());
        }
    }
}
