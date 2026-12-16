package DomainLayer;

import java.util.List;

/**
 * The roles every installation has. Further roles can be added by the HR manager,
 * so the list of valid roles is always read from the database.
 */
public final class Role {
    public static final List<String> DEFAULT_ROLES = List.of("ShiftManager", "Cashier", "StoreKeeper",
            "Driver_A", "Driver_B", "Driver_C", "Driver_D", "DriverManager", "HrManager", "WarehouseManager", "StoreManager");

    private Role() {}
}
