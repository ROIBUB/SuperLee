package support;

import config.SuperLeeApplication;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Runs the complete application against a temporary PostgreSQL that is refilled with the demo data before every test. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(DatabaseExtension.class) // must start the database before Spring connects to it
@SpringBootTest(classes = SuperLeeApplication.class)
@ActiveProfiles("test")
public @interface DatabaseTest {
}
