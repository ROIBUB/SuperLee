package PresentationLayer;

import DataLayer.BranchContext;
import ServiceLayer.*;
import org.springframework.stereotype.Component;

/** Opens the inventory menu of the branch the employee works in. */
@Component
public class InventoryMain {
    public enum UserRole {
        StoreKeeper,
        Cashier,
        WarehouseManager,
        StoreManager
    }

    private final InventoryService inventoryService;
    private final DiscountService discountService;
    private final OrderService orderService;
    private final ReportService reportService;
    private final SuppliersService suppliersService;
    private final SaleService saleService;

    public InventoryMain(InventoryService inventoryService, DiscountService discountService, OrderService orderService,
                         ReportService reportService, SuppliersService suppliersService, SaleService saleService) {
        this.inventoryService = inventoryService;
        this.discountService = discountService;
        this.orderService = orderService;
        this.reportService = reportService;
        this.suppliersService = suppliersService;
        this.saleService = saleService;
    }

    public void connectBranch(int branchId, String userName, UserRole role) {
        BranchContext.call(branchId, () -> InventoryMainMenu.run(userName, role, branchId, inventoryService,
                discountService, orderService, reportService, suppliersService, saleService));
    }
}
