package ServiceLayer.account;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static java.util.Map.entry;

/** What a user may do. The roles have the same permissions as in the original menus. */
public enum Permission {
    /** Staff, roles and branches of the whole chain. */
    EMPLOYEES_MANAGE,
    /** Weekly schedules of the whole chain. */
    SHIFTS_MANAGE,
    /** Products, prices and stock of the own branch. */
    PRODUCTS_VIEW,
    PRODUCTS_MANAGE,
    /** Minimum quantities and the list of shortages. */
    SHORTAGES_MANAGE,
    /** Moving items to the store and reporting defects. */
    STOCK_MANAGE,
    SALES_MANAGE,
    SALES_REPORTS,
    SUPPLIERS_MANAGE,
    ORDERS_MANAGE,
    ORDERS_RECEIVE,
    /** Deliveries, trucks and drivers of the whole chain. */
    DELIVERIES_MANAGE;

    private static final Map<String, Set<Permission>> BY_ROLE = Map.ofEntries(
            entry("HrManager", EnumSet.of(EMPLOYEES_MANAGE, SHIFTS_MANAGE)),
            entry("DriverManager", EnumSet.of(DELIVERIES_MANAGE)),
            entry("StoreManager", EnumSet.of(PRODUCTS_VIEW, PRODUCTS_MANAGE, SHORTAGES_MANAGE, STOCK_MANAGE, SALES_MANAGE, SALES_REPORTS,
                    SUPPLIERS_MANAGE, ORDERS_MANAGE, ORDERS_RECEIVE)),
            entry("WarehouseManager", EnumSet.of(PRODUCTS_VIEW, SHORTAGES_MANAGE, SUPPLIERS_MANAGE, ORDERS_MANAGE, ORDERS_RECEIVE)),
            entry("StoreKeeper", EnumSet.of(PRODUCTS_VIEW, STOCK_MANAGE, ORDERS_RECEIVE)),
            entry("Cashier", EnumSet.of(PRODUCTS_VIEW, SALES_MANAGE)));

    public static Set<Permission> of(Collection<String> roles) {
        Set<Permission> permissions = EnumSet.noneOf(Permission.class);
        roles.forEach(role -> permissions.addAll(BY_ROLE.getOrDefault(role, Set.of())));
        return permissions;
    }
}
