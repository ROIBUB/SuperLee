package PresentationLayer;

import ServiceLayer.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Scanner;

/** The original command line menus. Started with the "cli" profile instead of the web server. */
@Component
@Profile("cli")
public class Main implements CommandLineRunner {
    private final Service service;
    private final UserMenu deliveryMenu;
    private final InventoryMain inventoryMain;

    public Main(Service service, UserMenu deliveryMenu, InventoryMain inventoryMain) {
        this.service = service;
        this.deliveryMenu = deliveryMenu;
        this.inventoryMain = inventoryMain;
    }

    @Override
    public void run(String... args) throws Exception {
        boolean system_on = true;
        Scanner scanner = new Scanner(System.in);

        int user_input;

        while (system_on) {

            System.out.println("Lee-Market Management System");
            System.out.print("Hello, please identify yourself:\n");
            System.out.print("1.Employee\n");
            System.out.print("2.HR\n");
            System.out.print("3.Delivery Manager\n");
            System.out.println("4.Store Keeper");
            System.out.println("5.Cashier");
            System.out.println("6.Warehouse Manager");
            System.out.println("7.Store Manager");
            System.out.print("8.Reset system data\n");
            System.out.print("9.Exit system\n");
            System.out.print("Please choose an option: ");

            if (scanner.hasNextInt()) {
                user_input = scanner.nextInt();
                scanner.nextLine();  // Clear the buffer
                switch (user_input) {
                    case 1 -> handleEmployeeLogin(scanner);
                    case 2 -> handleHRLogin(scanner);
                    case 3 -> handleDeliveryManagerLogin(scanner);
                    case 4 -> handleStoreKeeperLogin(scanner);
                    case 5 -> handleCashierLogin(scanner);
                    case 6 -> handleWarehouseManagerLogin(scanner);
                    case 7 -> handleStoreManagerLogin(scanner);
                    case 8 -> handleResetData();
                    case 9 -> system_on = false;
                    default -> System.out.println("Enter correct value from the given options.");
                }
            } else {
                System.out.println("Please enter a valid option (1, 2, 3, 4, 5, 6, 7, 8 or 9).");
                scanner.nextLine();  // Clear the invalid input
            }
        }
        scanner.close();
    }

    private void handleEmployeeLogin(Scanner scanner) {
        String user_name, password;
        System_User system_user = new System_User();
        system_user.service = service;

        System.out.print("Enter username: ");
        user_name = scanner.next();
        scanner.nextLine();
        System.out.print("Enter password: ");
        password = scanner.next();
        scanner.nextLine();

        Response response = service.login(user_name, password);
        if (!response.isError) {
            system_user.userName = user_name;
            system_user.printMenu();
        } else {
            System.out.println(response.msg);
        }
    }

    private void handleHRLogin(Scanner scanner) {
        String user_name, password;
        System_HR system_hr = new System_HR();
        system_hr.service = service;

        System.out.print("Enter username: ");
        user_name = scanner.next();
        scanner.nextLine();
        System.out.print("Enter password: ");
        password = scanner.next();
        scanner.nextLine();

        Response response = service.login(user_name, password);
        if (!response.isError) {
            // Check if the user is HR
            Response hrCheck = service.HR_Or_KickOut(user_name);
            if (!hrCheck.isError) {
                system_hr.userName = user_name;
                system_hr.printMenu();
            } else {
                System.out.println(hrCheck.msg);
            }
        } else {
            System.out.println(response.msg);
        }
    }

    private void handleDeliveryManagerLogin(Scanner scanner) throws Exception {
        String user_name, password;

        System.out.print("Enter username: ");
        user_name = scanner.next();
        scanner.nextLine();
        System.out.print("Enter password: ");
        password = scanner.next();
        scanner.nextLine();

        Response response = service.login(user_name, password);
        if (!response.isError) {
            // Check if the user is a delivery manager
            Response managerCheck = service.isDriverManager(user_name);
            if (!managerCheck.isError) {
                //system_dm.userName = user_name;
                deliveryMenu.showMainMenu();
            } else {
                System.out.println(managerCheck.msg);
            }
        } else {
            System.out.println(response.msg);
        }
    }

    private void handleStoreKeeperLogin(Scanner scanner) throws Exception {
        String user_name, password;

        System.out.print("Enter username: ");
        user_name = scanner.next();
        scanner.nextLine();
        System.out.print("Enter password: ");
        password = scanner.next();
        scanner.nextLine();

        Response response = service.login(user_name, password);
        if (!response.isError) {
            // Check if the user is a store keeper
            Response storeKeeperCheck = service.isStoreKeeper(user_name);
            if (!storeKeeperCheck.isError) {
                //system_sk.userName = user_name;
                int branchId = service.getBranchIdForUser(user_name);
                inventoryMain.connectBranch(branchId, user_name, InventoryMain.UserRole.StoreKeeper);
            } else {
                System.out.println(storeKeeperCheck.msg);
            }
        } else {
            System.out.println(response.msg);
        }
    }
    private void handleCashierLogin(Scanner scanner) throws Exception {
        String user_name, password;

        System.out.print("Enter username: ");
        user_name = scanner.next();
        scanner.nextLine();
        System.out.print("Enter password: ");
        password = scanner.next();
        scanner.nextLine();

        Response response = service.login(user_name, password);
        if (!response.isError) {
            // Check if the user is a cashier
            Response cashierCheck = service.isCashier(user_name);
            if (!cashierCheck.isError) {
                int branchId = service.getBranchIdForUser(user_name);
                inventoryMain.connectBranch(branchId, user_name, InventoryMain.UserRole.Cashier);
            } else {
                System.out.println(cashierCheck.msg);
            }
        } else {
            System.out.println(response.msg);
        }
    }
    private void handleWarehouseManagerLogin(Scanner scanner) throws Exception {
        String user_name, password;

        System.out.print("Enter username: ");
        user_name = scanner.next();
        scanner.nextLine();
        System.out.print("Enter password: ");
        password = scanner.next();
        scanner.nextLine();

        Response response = service.login(user_name, password);
        if (!response.isError) {
            // Check if the user is a warehouse manager
            Response wmCheck = service.isWarehouseManager(user_name);
            if (!wmCheck.isError) {
                int branchId = service.getBranchIdForUser(user_name);
                inventoryMain.connectBranch(branchId, user_name, InventoryMain.UserRole.WarehouseManager);
            } else {
                System.out.println(wmCheck.msg);
            }
        } else {
            System.out.println(response.msg);
        }
    }
    private void handleStoreManagerLogin(Scanner scanner) throws Exception {
        String user_name, password;

        System.out.print("Enter username: ");
        user_name = scanner.next();
        scanner.nextLine();
        System.out.print("Enter password: ");
        password = scanner.next();
        scanner.nextLine();

        Response response = service.login(user_name, password);
        if (!response.isError) {
            Response managerCheck = service.isStoreManager(user_name);
            if (!managerCheck.isError) {
                int branchId = service.getBranchIdForUser(user_name);
                inventoryMain.connectBranch(branchId, user_name, InventoryMain.UserRole.StoreManager);
            } else {
                System.out.println(managerCheck.msg);
            }
        } else {
            System.out.println(response.msg);
        }
    }

    private void handleResetData() {
        System.out.println("Resetting the data is not available in the command line menus.");
    }
}