package DomainLayer;

import java.util.List;

/**
 * The roles every installation has. Further roles can be added by the HR manager,
 * so the list of valid roles is always read from the database.
 */
public final class Role {
    public static final String DRIVER = "Driver";
    public static final List<String> DEFAULT_ROLES = List.of("ShiftManager", "Cashier", "StoreKeeper",
            DRIVER, "DriverManager", "HrManager", "WarehouseManager", "StoreManager");

    private Role() {}
}
