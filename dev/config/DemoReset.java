package config;

import DomainLayer.ShiftController;
import ServiceLayer.account.DemoProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Restores the demo data regularly, because visitors may change it. Exists only in the profile "demo".
 * A server that sleeps without visitors misses the schedule, so a missed restore happens when it starts.
 */
@Component
@Profile("demo & !prod")
@ConditionalOnBooleanProperty("superlee.demo.load-data")
public class DemoReset implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoReset.class);

    private final DemoDataLoader loader;
    private final ShiftController shiftController;

    private final String schedule;

    public DemoReset(DemoDataLoader loader, ShiftController shiftController, DemoProperties demo) {
        this.loader = loader;
        this.shiftController = shiftController;
        this.schedule = demo.resetCron();
    }

    /** Runs after the other startup tasks, before the server is reported as ready. */
    @Override
    public void run(ApplicationArguments args) {
        restoreIfMissed(ZonedDateTime.now());
    }

    void restoreIfMissed(ZonedDateTime now) {
        if (Scheduled.CRON_DISABLED.equals(schedule)) return;

        boolean missed = loader.loadedAt().map(loaded -> CronExpression.parse(schedule).next(loaded.atZone(ZoneId.systemDefault())))
                .filter(due -> due.isBefore(now)).isPresent();
        if (missed) reset();
    }

    @Scheduled(cron = "${superlee.demo.reset-cron}")
    public void reset() {
        loader.reset();
        shiftController.createMissingWeeks();
        log.info("The demo data was restored");
    }
}
