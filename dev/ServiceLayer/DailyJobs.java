package ServiceLayer;

import DataLayer.BranchContext;
import DomainLayer.BranchController;
import DomainLayer.ShiftController;
import DomainLayer.inventoryDomain.manager.OrderManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Work that has to be done every day, for every branch. */
@Component
public class DailyJobs {
    private static final Logger log = LoggerFactory.getLogger(DailyJobs.class);

    private final BranchController branchController;
    private final ShiftController shiftController;
    private final OrderManager orderManager;

    public DailyJobs(BranchController branchController, ShiftController shiftController, OrderManager orderManager) {
        this.branchController = branchController;
        this.shiftController = shiftController;
        this.orderManager = orderManager;
    }

    /** Periodic orders that are supplied tomorrow can no longer be changed after this time. */
    @Scheduled(cron = "${superlee.jobs.close-periodic-orders}")
    public void closePeriodicOrders() {
        branchController.getBranchIds().forEach(branchId ->
                BranchContext.run(branchId, orderManager::closePeriodicOrdersForTomorrow));
        log.info("Periodic orders for tomorrow were closed");
    }

    @Scheduled(cron = "${superlee.jobs.create-weeks}")
    public void createMissingWeeks() {
        shiftController.createMissingWeeks();
    }
}
