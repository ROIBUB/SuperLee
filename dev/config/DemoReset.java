package config;

import DomainLayer.ShiftController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Restores the demo data regularly, because visitors may change it. Exists only in the profile "demo". */
@Component
@Profile("demo & !prod")
@ConditionalOnBooleanProperty("superlee.demo.load-data")
public class DemoReset {
    private static final Logger log = LoggerFactory.getLogger(DemoReset.class);

    private final DemoDataLoader loader;
    private final ShiftController shiftController;

    public DemoReset(DemoDataLoader loader, ShiftController shiftController) {
        this.loader = loader;
        this.shiftController = shiftController;
    }

    @Scheduled(cron = "${superlee.demo.reset-cron}")
    public void reset() {
        loader.reset();
        shiftController.createMissingWeeks();
        log.info("The demo data was restored");
    }
}
