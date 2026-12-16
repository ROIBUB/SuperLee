package config;

import DataLayer.BranchDataSource;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

import javax.sql.DataSource;

/**
 * The whole application shares one connection pool. The proxy hands classes that use plain JDBC
 * the connection of the running Spring transaction, so they are committed and rolled back with it.
 */
@Configuration
public class DataSourceConfig {

    @Bean
    @ConfigurationProperties("spring.datasource.hikari")
    HikariDataSource connectionPool(DataSourceProperties properties) {
        return properties.initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Bean
    @Primary
    DataSource dataSource(HikariDataSource connectionPool) {
        return new TransactionAwareDataSourceProxy(new BranchDataSource(connectionPool));
    }

    @Bean
    @Primary
    JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /** Used for the tables that all branches share. They are always addressed by their schema name. */
    @Bean
    JdbcTemplate sharedJdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
