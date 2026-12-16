package config;

import DomainLayer.ShiftController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Runs after the Flyway migrations and before the command line menus. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class StartupTasks implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupTasks.class);

    private final DemoDataLoader demoData;
    private final ShiftController shiftController;
    private final BootstrapAdmin bootstrapAdmin;
    private final boolean loadDemoData;

    public StartupTasks(DemoDataLoader demoData, ShiftController shiftController, BootstrapAdmin bootstrapAdmin,
                        @Value("${superlee.demo.load-data}") boolean loadDemoData) {
        this.demoData = demoData;
        this.shiftController = shiftController;
        this.bootstrapAdmin = bootstrapAdmin;
        this.loadDemoData = loadDemoData;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (loadDemoData && demoData.loadIfEmpty()) {
            log.info("The empty database was filled with demo data");
        }
        bootstrapAdmin.createIfNobodyExists();
        shiftController.createMissingWeeks();
    }
}
