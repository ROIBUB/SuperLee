package config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {"config", "DataLayer", "DomainLayer", "ServiceLayer", "ApiLayer", "PresentationLayer"})
@ConfigurationPropertiesScan({"ServiceLayer.account", "ApiLayer.security"})
@EnableScheduling
public class SuperLeeApplication {
    public static void main(String[] args) {
        SpringApplication.run(SuperLeeApplication.class, args);
    }
}
