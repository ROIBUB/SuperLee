package config;

import DataLayer.DatabaseConnector;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
@EnableTransactionManagement
@ComponentScan(basePackages = {
        "config", "ServiceLayer", "DataLayer", "DomainLayer", "DTO", "PresentationLayer"
})
public class DatabaseConfig {

    @Bean
    public DataSource dataSource() {
        String profile = System.getProperty("app.profile", "full");
        String propsFile = profile.equals("full") ? "db.properties" : "db-empty.properties";

        try {
            Properties props = DatabaseConnector.loadProperties(propsFile);

            String schema = System.getProperty("app.schema", "branch_0");

            String fullSchemas = schema + ",deliveries,employees";

            String rawUrl = props.getProperty("db.url");

            if (!rawUrl.contains("currentSchema")) {
                rawUrl += (rawUrl.contains("?") ? "&" : "?") + "currentSchema=" + fullSchemas;
            } else {
                rawUrl = rawUrl.replaceAll("currentSchema=[^&]*", "currentSchema=" + fullSchemas);
            }

            DriverManagerDataSource ds = new DriverManagerDataSource();
            ds.setDriverClassName(props.getProperty("db.driver"));
            ds.setUrl(rawUrl);
            ds.setUsername(props.getProperty("db.username"));
            ds.setPassword(props.getProperty("db.password"));
            return ds;
        } catch (Exception e) {
            throw new RuntimeException("Could not load database config", e);
        }
    }


    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean(name = "jdbcTemplate")
    @Primary
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
