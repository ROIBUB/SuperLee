package PresentationLayer;

import DTO.CategoryDTO;
import ServiceLayer.*;


import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.time.DayOfWeek;
public class InventoryMainMenu {

    public static boolean run(String username, InventoryMain.UserRole role, int branchId,
                           InventoryService invSvc,
                           DiscountService discSvc,
                           OrderService orderSvc,
                           ReportService reportSvc,
                           SuppliersService supplierSvc,
                           SaleService saleSvc) {
        Scanner in = new Scanner(System.in);
        System.out.println("Welcome " + username + " (" + role + ") - Branch " + branchId);

        // Route to appropriate menu based on role
        switch (role) {
            case StoreKeeper:
                runWarehouseWorkerMenu(in, invSvc, orderSvc, reportSvc,branchId);
                break;
            case Cashier:
                runCashierMenu(in, invSvc, saleSvc, discSvc, reportSvc);
                break;
            case WarehouseManager:
                runWarehouseManagerMenu(in, invSvc, orderSvc, supplierSvc, reportSvc ,branchId);
                break;
            case StoreManager:
                // Store manager gets the full menu (your original menu)
                runFullMenu(in, invSvc, discSvc, orderSvc, reportSvc, supplierSvc, saleSvc,branchId );
                break;
        }
        return true;
    }


    private static void runFullMenu(Scanner in, InventoryService invSvc,
                                    DiscountService discSvc,
                                    OrderService orderSvc,
                                    ReportService reportSvc,
                                        SuppliersService SupplierSvc,
                                    SaleService SaleSvc,int branchId) {
        while (true) {
            System.out.println("\n=== Store Manager Menu - Branch " + branchId + " ===");
            System.out.println("1) Inventory Menu");
            System.out.println("2) Discounts Menu");
            System.out.println("3) Supply Orders Menu");
            System.out.println("4) Sales Menu");
            System.out.println("5) Reports Menu");
            System.out.println("0) Logout");
            System.out.print("> ");
            String choice = in.nextLine().trim();

            switch (choice) {
                case "1":
                    manageInventory(in, invSvc,SupplierSvc);
                    break;
                case "2":
                    manageDiscounts(in, discSvc);
                    break;
                case "3":
                    processSupplyOrders(in, orderSvc, SupplierSvc, invSvc,branchId);
                    break;
                case "4":
                    processSaleOrders(in, SaleSvc);
                    break;
                case "5":
                    generateReports(in, reportSvc, invSvc, orderSvc,SaleSvc);
                    break;
                case "0":
                    System.out.println("Goodbye!");
                    System.clearProperty("app.schema");
                    System.clearProperty("app.profile");
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }
    // Role-specific menus with limited options
    private static void runWarehouseWorkerMenu(Scanner in, InventoryService invSvc,OrderService orderSvc,ReportService reportSvc,int branchId) {
        while (true) {
            System.out.println("\n=== Warehouse Worker Menu ===");
            System.out.println("1) Show Store Inventory");
            System.out.println("2) Show Product Details by ID");
            System.out.println("3) Move Item from Warehouse To Store");
            System.out.println("4) Report Defective Item");
            System.out.println("5) Report Supply Order Arrival");
            System.out.println("6) Inventory Report");
            System.out.println("7) Defective Items Report");
            System.out.println("0) Logout");
            System.out.print("> ");
            String choice = in.nextLine().trim();

            switch (choice) {
                case "1":
                    System.out.println("\nStore Inventory:");
                    invSvc.getFormattedProductSummaries().forEach(System.out::println);
                    break;
                case "2":
                    int id = readInt(in,"Product ID: ");
                    String details = invSvc.getProductDetails(id);
                    System.out.println(details);
                    break;
                case "3": {
                    int itemId = readInt(in, "Item ID: ");
                    boolean moved = invSvc.moveItemToStore(itemId);
                    if (moved)
                        System.out.println("Item successfully moved to store.");
                    else
                        System.out.println("Item not found or not in warehouse.");
                    break;
                }

                case "4":
                    promptAndReportDefectiveItem(in, invSvc);
                    break;
                case "5":
                    receiveSupplyOrder(in, orderSvc,branchId);
                    break;
                case "6":
                    promptAndGenerateInventoryReport(in, invSvc, reportSvc);
                    break;
                case "7":
                    promptAndGenerateDefectiveItemsReport(in, reportSvc);
                    break;
                case "0":
                    System.out.println("Goodbye!");
                    System.clearProperty("app.schema");
                    System.clearProperty("app.profile");
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }
    private static void runCashierMenu(Scanner in, InventoryService invSvc, SaleService saleSvc,
                                       DiscountService discSvc, ReportService reportSvc) {
        while (true) {
            System.out.println("\n=== Cashier Menu ===");
            System.out.println("1) New Sale");
            System.out.println("2) View Sales History");
            System.out.println("3) View Sale Details by Sale ID");
            System.out.println("4) View All Sales in Date Range");
            System.out.println("5) Show Product Details by ID");
            System.out.println("6) Show Selling Price History by product ID");
            System.out.println("7) List Active Discounts Today");
            System.out.println("0) Logout");
            System.out.print("> ");
            String choice = in.nextLine().trim();

            switch (choice) {
                case "1":
                    // Use your existing sale logic
                    processSingleSale(in, saleSvc);
                    break;
                case "2":
                    System.out.println("=== Sales History ===");
                    for (String line : saleSvc.getAllSalesSummaries()) {
                        System.out.println(line);
                    }
                    break;
                case "3":
                    int saleId = -1;
                    while (true) {
                        System.out.print("Enter Sale ID to view details: ");
                        String input = in.nextLine().trim();
                        try {
                            saleId = Integer.parseInt(input);
                            String details = saleSvc.getSaleOrderDetails(saleId);
                            if (details == null) {
                                System.out.println("No sale found with ID " + saleId + ".");
                            } else {
                                System.out.println(details);
                                break; // הצלחה → יציאה
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer Sale ID.");
                        }
                    }
                    break;
                case "4": {
                    LocalDate from = null, to = null;

                    while (from == null) {
                        System.out.print("Enter start date (YYYY-MM-DD): ");
                        String input = in.nextLine().trim();
                        try {
                            from = LocalDate.parse(input, DateTimeFormatter.ISO_LOCAL_DATE);
                        } catch (DateTimeParseException e) {
                            System.out.println("Invalid format. Please use YYYY-MM-DD.");
                        }
                    }

                    while (to == null) {
                        System.out.print("Enter end date (YYYY-MM-DD): ");
                        String input = in.nextLine().trim();
                        try {
                            to = LocalDate.parse(input, DateTimeFormatter.ISO_LOCAL_DATE);
                        } catch (DateTimeParseException e) {
                            System.out.println("Invalid format. Please use YYYY-MM-DD.");
                        }
                    }

                    System.out.println("=== Sales in Date Range ===");
                    for (String line : saleSvc.getOrderDetailsInRange("SaleOrder", from, to)) {
                        System.out.println(line);
                    }
                }
                break;

                case "5": {
                    int prodId = -1;
                    while (true) {
                        System.out.print("Product ID: ");
                        String input = in.nextLine().trim();
                        try {
                            prodId = Integer.parseInt(input);
                            String details = invSvc.getProductDetails(prodId);
                            if (details == null) {
                                System.out.println("No product found with ID " + prodId + ".");
                            } else {
                                System.out.println(details);
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer Product ID.");
                        }
                    }
                    break;
                }

                case "6":
                    showPriceHistory(in, invSvc);
                    break;
                case "7":
                    List<String> active = discSvc.getActiveDiscountDescriptions();
                    if (active.isEmpty()) {
                        System.out.println("No active discounts today.");
                    } else {
                        System.out.println("Active discounts:");
                        active.forEach(System.out::println);
                    }
                    break;
                case "0":
                    System.out.println("Goodbye!");
                    System.clearProperty("app.schema");
                    System.clearProperty("app.profile");
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }
    private static void runWarehouseManagerMenu(Scanner in, InventoryService invSvc, OrderService orderSvc,
                                               SuppliersService supplierSvc, ReportService reportSvc, int branchId) {
        while (true) {
            System.out.println("\n=== Warehouse Manager Menu - Branch " + branchId + " ===");
            System.out.println("1) Manage Supply Orders");
            System.out.println("2) Supply Orders Information");
            System.out.println("3) Manage Suppliers");
            System.out.println("4) Show Store Inventory");
            System.out.println("5) Update Reorder Threshold (auto)");
            System.out.println("6) Update Reorder Threshold (manual)");
            System.out.println("7) Products To Order Report");
            System.out.println("0) Logout");
            System.out.print("> ");
            String choice = in.nextLine().trim();

            switch (choice) {
                case "1":
                    supplyManagementMenu(in, orderSvc, supplierSvc, branchId);
                    break;
                case "2":
                    supplyInfoMenu(in, orderSvc);
                    break;
                case "3":
                    suppliersManagementMenu(in, supplierSvc, invSvc);
                    break;
                case "4":
                    System.out.println("\nStore Inventory - Branch " + branchId + ":");
                    invSvc.getFormattedProductSummaries().forEach(System.out::println);
                    break;
                case "5": {
                    int id = -1;
                    while (true) {
                        System.out.print("Product ID: ");
                        String input = in.nextLine().trim();
                        try {
                            id = Integer.parseInt(input);
                            if (!invSvc.productExists(id)) {
                                System.out.println("Product not found. Please enter a valid product ID.");
                            } else {
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer product ID.");
                        }
                    }

                    int extra = -1;
                    while (true) {
                        System.out.print("How many extra (spare) units to add? ");
                        String input = in.nextLine().trim();
                        try {
                            extra = Integer.parseInt(input);
                            if (extra < 0) {
                                System.out.println("Extra units must be non-negative.");
                            } else {
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid number.");
                        }
                    }

                    invSvc.autoAdjustReorderThreshold(id, extra);
                    System.out.println("Reorder threshold updated by algorithm for branch " + branchId + ".");
                    break;
                }

                case "6": {
                    int productId = -1;
                    while (true) {
                        System.out.print("Product ID: ");
                        String input = in.nextLine().trim();
                        try {
                            productId = Integer.parseInt(input);
                            if (!invSvc.productExists(productId)) {
                                System.out.println("Product not found. Please enter a valid product ID.");
                            } else {
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer product ID.");
                        }
                    }

                    int newRt = -1;
                    while (true) {
                        System.out.print("New Reorder Threshold: ");
                        String input = in.nextLine().trim();
                        try {
                            newRt = Integer.parseInt(input);
                            if (newRt < 0) {
                                System.out.println("Threshold must be non-negative.");
                            } else {
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid number.");
                        }
                    }

                    boolean success = invSvc.setReorderThreshold(productId, newRt);
                    if (success) {
                        System.out.println("Reorder threshold updated manually for branch " + branchId + ".");
                    } else {
                        System.out.println("Failed to update threshold. Product may not exist or threshold is invalid.");
                    }
                    break;
                }

                case "7":
                    promptAndGenerateProductsToOrderReport(in, reportSvc);
                    break;
                case "0":
                    System.out.println("Goodbye!");
                    in.close();
                    System.clearProperty("app.schema");
                    System.clearProperty("app.profile");
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }

    private static void manageInventory(Scanner in, InventoryService invSvc ,SuppliersService SupplierSvc) {
        while (true) {
            System.out.println("\n-- Inventory Menu --");
            System.out.println("1) Add Product");
            System.out.println("2) Update Product's Base Price");
            System.out.println("3) Remove Product");
            System.out.println("4) Update Reorder Threshold automatically using average daily sales from last 30 days");
            System.out.println("5) Update Reorder Threshold (manual)");
            System.out.println("6) Show Store Inventory");
            System.out.println("7) Show Product Details by ID");
            System.out.println("8) Show Selling Price History by product ID");
            System.out.println("9) Report Defective Item");
            System.out.println("10) Move Item from Warehouse To Store");
            System.out.println("0) Back");
            System.out.print("> ");
            String choice = in.nextLine().trim();

            switch (choice) {
                case "1": {
                    String name = readString(in, "Name: ");
                    String mainCat = readString(in, "Main Category: ");
                    String subCat = readString(in, "Subcategory: ");
                    String subSubCat = readString(in, "Sub‑Subcategory: ");
                    String mfr = readString(in, "Manufacturer: ");
                    double price = readDouble(in, "Base Price: ");
                    int MQ = readInt(in, "Min Quantity For Product: ");
                    double weight = readDouble(in, "Unit Weight: ");

                    int ProductId = invSvc.createProduct(
                            name, mainCat, subCat, subSubCat,
                            mfr, price, MQ,weight
                    );
                    System.out.println("Product added. The product ID is :" + ProductId);

                    boolean exists = readYesNo(in, "Does a supplier already exist?");
                    if (exists) {
                        addProductToSuppllier(in, SupplierSvc, ProductId);
                    } else {
                        addSupplier(in, SupplierSvc);
                        addProductToSuppllier(in, SupplierSvc, ProductId);
                    }
                    break;
                }

                case "2": {
                    int id = readInt(in, "Product ID: ");
                    double price = readDouble(in, "New Base Price: ");
                    boolean success = invSvc.updateBasePrice(id, price);
                    System.out.println(success ? "Base price updated successfully." :
                            "The price entered is the same as the current price or the product is not found.");
                    break;
                }
                case "3": {
                    int id = readInt(in, "Product ID: ");
                    if (invSvc.tryRemoveProduct(id)) {
                        System.out.println("Product removed.");
                    } else {
                        System.out.println("The product cannot be removed, either it did not exist or its quantity is greater than 0.");
                    }
                    break;
                }

                case "4": {
                    int id = readInt(in, "Product ID: ");
                    int extra = readInt(in, "How many extra (spare) units to add? ");
                    invSvc.autoAdjustReorderThreshold(id, extra);
                    System.out.println("Reorder threshold updated by algorithm.");
                    break;
                }

                case "5": {
                    int id = readInt(in, "Product ID: ");
                    int newRt = readInt(in, "New Reorder Threshold: ");
                    boolean success = invSvc.setReorderThreshold(id, newRt);
                    System.out.println(success ? "Reorder threshold updated manually." :
                            "Invalid threshold or product not found.");
                    break;
                }

                case "6": {
                    System.out.println("\nStore Inventory:");
                    invSvc.getFormattedProductSummaries().forEach(System.out::println);
                    break;
                }

                case "7": {
                    int id = readInt(in, "Product ID: ");
                    String details = invSvc.getProductDetails(id);
                    System.out.println(details);
                    break;
                }

                case "8": {
                    showPriceHistory(in, invSvc);
                    break;
                }

                case "9": {
                    promptAndReportDefectiveItem(in, invSvc);
                    break;
                }

                case "10": {
                    int id = readInt(in, "Item ID: ");
                    boolean moved = invSvc.moveItemToStore(id);
                    System.out.println(moved ? "Item successfully moved to store." :
                            "Item not found or not in warehouse.");
                    break;
                }

                case "0":
                    return;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    //---------------------------input check------------------------------
    // קורא מספר שלם עם טיפול בשגיאה
    public static int readInt(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = in.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please enter an integer.");
            }
        }
    }

    // קורא מספר עשרוני עם טיפול בשגיאה
    public static double readDouble(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = in.nextLine().trim();
            try {
                return Double.parseDouble(line);
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please enter a decimal number.");
            }
        }
    }

    // קורא מחרוזת לא ריקה
    public static String readString(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = in.nextLine().trim();
            if (!input.isEmpty()) return input;
            System.out.println("Input cannot be empty.");
        }
    }

    // קורא תשובה מסוג כן/לא
    public static boolean readYesNo(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String line = in.nextLine().trim().toLowerCase();
            if (line.equals("y")) return true;
            if (line.equals("n")) return false;
            System.out.println("Invalid input. Please enter 'y' or 'n'.");
        }
    }

    public static LocalDate readDate(Scanner in, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = in.nextLine().trim();
            try {
                return LocalDate.parse(line);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Please use YYYY-MM-DD.");
            }
        }
    }

    //------------------------------------------------------------------


    public static void promptAndReportDefectiveItem(Scanner in, InventoryService invSvc) {
        int productId = readInt(in, "Product ID: ");
        int itemId = readInt(in, "Item ID: ");
        String type = readString(in, "Defect Type: ");
        String desc = readString(in, "Description: ");

        if (invSvc.reportDefectiveItem(productId, itemId, type, desc)) {
            System.out.println("Defective item reported.");
        } else {
            System.out.println("Error: product or item not found, report failed.");
        }
    }

    private static void showPriceHistory(Scanner in, InventoryService invSvc) {
        System.out.print("Enter product ID: ");
        String line = in.nextLine().trim();

        int pid;
        try {
            pid = Integer.parseInt(line);
        } catch (NumberFormatException e) {
            System.out.println("Invalid number, please enter a valid product ID.");
            return;
        }

        List<String> lines = invSvc.getPriceHistoryLines(pid);
        System.out.println();
        lines.forEach(System.out::println);
    }



    private static void manageDiscounts(Scanner in, DiscountService svc) {
        String choice;
        do{
            System.out.println("\n-- Discounts Menu --");
            System.out.println("1) Add new discount");
            System.out.println("2) Activate today's discounts,Remove Expired Discounts");
            System.out.println("3) List Active Discounts Today");
            System.out.println("0) Back");
            System.out.print("> ");
            choice = in.nextLine().trim();

            switch (choice) {
                case "1":
                    addNewDiscount(in, svc);
                    break;
                case "2":
                    svc.applyDailyDiscountLogic(LocalDate.now());
                    System.out.println("Applied discount logic.");
                    break;
                case "3":
                    List<String> active = svc.getActiveDiscountDescriptions();
                    if (active.isEmpty()) {
                        System.out.println("No active discounts today.");
                    } else {
                        System.out.println("Active discounts:");
                        active.forEach(System.out::println);
                    }
                    break;
                case "0":
                    return;
                default:
                    System.out.println("Invalid choice.");
            }
        }while (!choice.equals("0"));
    }

    private static void addNewDiscount(Scanner in, DiscountService svc) {
        LocalDate start = null, end = null;
        LocalDate today = LocalDate.now();


        while (start == null) {
            String input = readString(in, "Start date (YYYY-MM-DD): ");

            try {
                start = LocalDate.parse(input);
                if (start.isBefore(today)) {
                    System.out.println("Start date cannot be before today.");
                    start = null;
                }
            } catch (DateTimeParseException e) {
                System.out.println("Invalid format. Please use YYYY-MM-DD.");
            }
        }

        while (end == null) {
            String input = readString(in, "End date   (YYYY-MM-DD): ");
            try {
                end = LocalDate.parse(input);
                if (end.isBefore(start)) {
                    System.out.println("End date must be on or after start date.");
                    end = null;
                } else if (end.isBefore(today)) {
                    System.out.println("End date cannot be before today.");
                    end = null;
                }
            } catch (DateTimeParseException e) {
                System.out.println("Invalid format. Please use YYYY-MM-DD.");
            }
        }

        int pct = -1;
        while (pct < 0 || pct > 100) {
            pct = readInt(in, "Percentage (0–100): ");
            if (pct < 0 || pct > 100) {
                System.out.println("Must be between 0 and 100.");
            }
        }

        String rawType = "";
        int targetID = 0;

        while (rawType.isEmpty()) {
            System.out.println("(p) Product   (c) Category");
            String typeInput = readString(in, "Enter target type (p/c): ").toLowerCase();

            switch (typeInput) {
                case "p":
                    rawType = "PRODUCT";
                    while (targetID == 0) {
                        int inputID = readInt(in, "Enter Product ID: ");
                        if (svc.ValidTarget(inputID, rawType)) {
                            targetID = inputID;
                        } else {
                            System.out.println("Product ID does not exist. Try again.");
                        }
                    }
                    break;

                case "c":
                    rawType = "CATEGORY";
                    while (targetID == 0) {
                        int inputID = readInt(in, "Enter Category ID: ");
                        if (svc.ValidTarget(inputID, rawType)) {
                            targetID = inputID;
                        } else {
                            System.out.println("Category ID does not exist. Try again.");
                        }
                    }
                    break;

                default:
                    System.out.println("Invalid choice. Please enter 'p' or 'c'.");
            }
        }

        boolean added = svc.addDiscount(start, end, pct, targetID, rawType);
        if (added) {
            System.out.println("Discount added successfully.");
        } else {
            System.out.println("Cannot add: overlapping discount exists.");
        }
    }
    private static void processSaleOrders(Scanner in, SaleService SaleSvc) {
        while (true) {
            System.out.println("\n-- Sales Menu --");
            System.out.println("1) New Sale ");
            System.out.println("2) View Sales History");
            System.out.println("3) View Sale Details by Sale ID");
            System.out.println("4) View All Sales in Date Range");
            System.out.println("0) Back");
            System.out.print("> ");
            String choice = in.nextLine().trim();
            switch (choice) {
                case "1" -> {
                    processSingleSale(in, SaleSvc);
                }
                case "2" -> {
                    System.out.println("=== Sales History ===");
                    for (String line : SaleSvc.getAllSalesSummaries()) {
                        System.out.println(line);
                    }
                }


                case "3" -> {
                    int saleId = readInt(in, "Enter Sale ID to view details: ");
                    String details = SaleSvc.getSaleOrderDetails(saleId);
                    if (details == null || details.isBlank()) {
                        System.out.println("No such sale ID.");
                    } else {
                        System.out.println(details);
                    }
                }

                case "4" -> {
                    LocalDate from = readDate(in, "Enter start date (YYYY-MM-DD): ");
                    LocalDate to = readDate(in, "Enter end date   (YYYY-MM-DD): ");
                    if (to.isBefore(from)) {
                        System.out.println("End date cannot be before start date.");
                        break;
                    }

                    System.out.println("=== Sales in Date Range ===");
                    for (String line : SaleSvc.getOrderDetailsInRange("SaleOrder", from, to)) {
                        System.out.println(line);
                    }
                }
                case "0" -> {
                    return;
                }

                default -> System.out.println("Invalid choice, please try again.");
            }
        }
    }
    // Helper method for single sale
    private static void processSingleSale(Scanner in, SaleService saleSvc) {
        int saleId = saleSvc.createSaleOrder();
        System.out.println("New Sale created (ID=" + saleId + ")");
        String again;
        do {
            int itemId = -1;
            while (true) {
                System.out.print("Enter item ID to sell: ");
                String input = in.nextLine().trim();
                try {
                    itemId = Integer.parseInt(input);
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input. Please enter a valid integer item ID.");
                }
            }

            if (!saleSvc.addItemToNewSale(itemId)) {
                System.out.print("failed to add item to sale (ID= "+itemId+")");
            }
            else {
                System.out.print("success to add item "+ itemId +" to sale (ID= "+saleId+")");
            }
            //loop for add items for current sale
            while (true) {
                System.out.print("\nAdd another item to current sale? (yes/no): ");
                again = in.nextLine().trim();
                if (again.equalsIgnoreCase("yes") || again.equalsIgnoreCase("no")) {
                    break; // return to loop for add item
                } else {
                    System.out.println("Invalid choice. Please type 'yes' or 'no'.");
                }
            }
        } while (again.equalsIgnoreCase("yes"));

        double total = saleSvc.completeSale(saleId);
        System.out.printf("Sale order "+ saleId +" completed. Total price: %.2f₪%n", total);
    }

        //------------------------------------------------------------------------------------------------////////

    private static void processSupplyOrders(Scanner in, OrderService orderSvc, SuppliersService SupplierSvc, InventoryService invSvc, int branchId) {
        while (true) {
            System.out.println("\n-- Suppliers & Supply Orders Menu - Branch " + branchId + " --");
            System.out.println("1) Manage Supply Orders");
            System.out.println("2) Supply Orders Information");
            System.out.println("3) Manage Suppliers");
            System.out.println("0) Back");
            System.out.print("> ");
            String choice = in.nextLine().trim();
            switch (choice) {
                case "1" -> supplyManagementMenu(in, orderSvc,SupplierSvc,branchId);
                case "2" -> supplyInfoMenu(in, orderSvc);
                case "3" -> suppliersManagementMenu(in, SupplierSvc, invSvc);
                case "0" -> { return; }
                default  -> System.out.println("Invalid choice, please try again.");
            }
        }
    }
    private static void supplyManagementMenu(Scanner in, OrderService orderSvc,SuppliersService SupplierSvc, int branchId) {
        while (true) {
            System.out.println("\n-- Manage Supply Orders --");
            System.out.println("1) Create New Manual Supply Order");
            System.out.println("2) Create New Periodic Order");
            System.out.println("3) Generate Today's Periodic Order");
            System.out.println("4) Generate Shortage Order");
            System.out.println("5) Update Periodic Order By ID");
            System.out.println("6) Report Supply Order Arrival By SupplyOrder ID");
            System.out.println("0) Back");
            System.out.print("> ");
            String choice = in.nextLine().trim();
            switch (choice) {
                case "1" -> {
                    int supplierId;
                    while (true) {
                        System.out.print("Enter Supplier ID: ");
                        try {
                            supplierId = Integer.parseInt(in.nextLine().trim());
                            break;
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer.");
                        }
                    }

                    int supplyId = orderSvc.createSupplyOrder(supplierId);
                    if (supplyId == -1) {
                        System.out.println("Created new Supply order failed. Supplier ID does not exist.");
                        break;
                    }

                    System.out.println("New Supply Order " + supplyId + " created.");
                    System.out.println("You can now add the first product to the order.");

                    String again;
                    do {
                        int productId;
                        while (true) {
                            System.out.print("Enter Product ID: ");
                            try {
                                productId = Integer.parseInt(in.nextLine().trim());
                                break;
                            } catch (NumberFormatException e) {
                                System.out.println("Invalid input. Please enter a valid integer.");
                            }
                        }

                        int qty;
                        while (true) {
                            System.out.print("Enter Product's Quantity you want to order: ");
                            try {
                                qty = Integer.parseInt(in.nextLine().trim());
                                break;
                            } catch (NumberFormatException e) {
                                System.out.println("Invalid input. Please enter a valid integer.");
                            }
                        }

                        if (orderSvc.addSupplyLine(supplyId, productId, qty))
                            System.out.println("Product added to SupplyOrder successfully.");
                        else
                            System.out.println("Product added to SupplyOrder failed.");

                        // Ask whether to add another product
                        while (true) {
                            System.out.print("Add another product to this supply order? (yes/no): ");
                            again = in.nextLine().trim().toLowerCase();
                            if (again.equals("yes") || again.equals("no")) break;
                            System.out.println("Invalid choice. Please type 'yes' or 'no'.");
                        }

                    } while (again.equals("yes"));

                    orderSvc.completeSupply(supplyId,branchId);
                    System.out.println("Supply order " + supplyId + " ordered.");
                }

                case "2" -> {
                    createPeriodicOrderProcess(in, orderSvc, SupplierSvc,branchId);
                }
                case "3" -> {
                    //נצטרך לשלוח לשרתים גם את BranchId כדי למלא את הנתונים בטבלת המשלוחים
                    Map<Integer,String> createdOrders = orderSvc.generatePeriodicForToday(branchId);
                    if (createdOrders.isEmpty()) {
                        System.out.println("No periodic orders scheduled for today.");
                    } else {
                        System.out.print("generating all Periodic Orders for today....\n");
                        System.out.println("Created the following supply orders:");
                        createdOrders.forEach((periodicId, orderDetails) -> {
                            System.out.printf("Periodic ID %d →%n%s%n%n", periodicId, orderDetails);});
                    }
                }
                case "4" -> {
                    //נצטרך לשלוח לשרתים גם את BranchId כדי למלא את הנתונים בטבלת המשלוחים
                    System.out.print("generating shortages orders....\n");
                    Map<Integer,String> createdOrders = orderSvc.generateShortageOrders(branchId);
                    if (createdOrders.isEmpty()) {
                        System.out.println("No inventory shortages to order");
                    } else {
                        System.out.println("Created the following supply orders:");
                        createdOrders.forEach((orderId, orderDetails) -> {
                            System.out.printf("Order #%d:%n%s%n------------%n", orderId, orderDetails);});
                    }
                }
                case "5" -> {
                    int id;
                    while (true) {
                        System.out.print("Enter the Periodic ID you want to edit: ");
                        String input = in.nextLine().trim();
                        try {
                            id = Integer.parseInt(input);
                            if (id < 0) {
                                System.out.println("ID must be a positive number. Please try again.");
                                continue;
                            }
                            break;
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid numeric ID.");
                        }
                    }

                    if (!orderSvc.PeriodicOrderIdExist(id)) {
                        System.out.println("No such Periodic order.");
                        break;
                    }

                    boolean canEdit = orderSvc.PeriodicOpen(id);
                    if (canEdit) {
                        UpdatePeriodicProcess(in, orderSvc, id,branchId);
                    } else {
                        System.out.println("The periodic order with ID " + id + " is closed for editing.");
                    }
                }

                case "6" -> receiveSupplyOrder(in, orderSvc, branchId);
                // נצטרך לשלוח SENTלשרתים גם את BranchId כדי לחפש את הנתונים בטבלת המשלוחים שבאמת בסטטוס



                case "0" -> { return; }
                default  -> System.out.println("Invalid choice.");
            }
        }
    }
    private static void receiveSupplyOrder(Scanner in, OrderService orderSvc,int branchId){
        int id = -1;
        while (true) {
            System.out.print("Enter Supply Order ID: ");
            try {
                id = Integer.parseInt(in.nextLine());
                if (!orderSvc.SupplyOrderIdExist(id)) {
                    System.out.println("No such supply order.");
                    return;
                }
                break; // valid and exists
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid integer.");
            }
        }
        // the order not sent from the supplier by the delivery service yet
        if (!orderSvc.isSupplyOrderArrived(branchId, id)) {
            System.out.println("Supply order hasn't arrived yet. Try again later.");
            return;
        }

        System.out.print(orderSvc.getSupplyOrderDetails(id));
        // read comma-separated expiries...
        List<LocalDate> expiries;
        int expectedCount = orderSvc.getExpectedExpiryCount(id); // ← חובה: מוודאים שיש פונקציה כזו

        while (true) {
            System.out.printf("%nEnter %d expiry dates comma-separated (YYYY-MM-DD):%n", expectedCount);
            String[] toks = in.nextLine().split(",");

            if (toks.length != expectedCount) {
                System.out.printf("You entered %d expiry dates, but %d are required.%n", toks.length, expectedCount);
                continue;
            }

            try {
                expiries = Stream.of(toks)
                        .map(String::trim)
                        .map(s -> {
                            if (s.isEmpty())
                                throw new IllegalArgumentException("Empty expiry date.");
                            LocalDate date = LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE);
                            if (date.isBefore(LocalDate.now()))
                                throw new IllegalArgumentException("Expiry date must not be in the past.");
                            return date;
                        })
                        .collect(Collectors.toList());
                break;
            } catch (DateTimeParseException | IllegalArgumentException e) {
                System.out.println("Invalid date input. Please enter valid dates in YYYY-MM-DD format and make sure none are in the past.");
            }
        }

        // report arrival and get back the map
        Map<Integer,List<Integer>> result =
                orderSvc.reportSupplyArrivalWithItems(id, expiries, branchId);

        if (result.isEmpty()) {
            System.out.println("The order was not received. It may have been received already.");
            return;
        }

        // display:
        System.out.println("Created items:");
        result.forEach((prodId, itemIds) -> {System.out.printf("  Product %d → %s%n", prodId, itemIds);});
    }

    private static void createPeriodicOrderProcess(Scanner in, OrderService orderSvc, SuppliersService SupplierSvc,int branchID){
        int id;
        while (true) {
            System.out.print("Enter the supplier ID for Periodic Order: ");
            String input = in.nextLine().trim();
            try {
                id = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a numeric supplier ID.");
                continue;
            }
            // בודקים אם הספק קיים
            if (!SupplierSvc.supplierExists(id)) {
                System.out.println("No supplier found with ID " + id + ". Please try again.");
                continue;
            }
            // אם הגענו לכאן, הספק קיים – נצא מהלולאה
            break;
        }

        Set<DayOfWeek> availableDays = orderSvc.getSupplyDaysBySupplierID(id);
        System.out.println("Supplier " + id + " Supply days on: " +
                availableDays.stream()
                        .map(DayOfWeek::name)
                        .collect(Collectors.joining(", ")));
        Set<DayOfWeek> chosenDays;
        while (true) {
            System.out.println("Enter delivery days for your periodic order (comma separated, e.g. MONDAY,WEDNESDAY):");
            String line = in.nextLine().trim();
            String[] tokens = line.split(",");
            chosenDays = EnumSet.noneOf(DayOfWeek.class);
            boolean hasInvalid = false;

            for (String raw : tokens) {
                String token = raw.trim().toUpperCase();
                if (token.isEmpty()) continue;
                try {
                    DayOfWeek d = DayOfWeek.valueOf(token);
                    if (availableDays.contains(d)) {
                        chosenDays.add(d);
                    } else {
                        System.out.println("Warning: Supplier does not deliver on " + token + ". Ignored.");
                    }
                } catch (IllegalArgumentException ex) {
                    System.out.println("Invalid day: \"" + token + "\". Please use one of: " +
                            Arrays.stream(DayOfWeek.values())
                                    .map(DayOfWeek::name)
                                    .collect(Collectors.joining(",")));
                    hasInvalid = true;
                }
            }

            if (hasInvalid || chosenDays.isEmpty()) {
                System.out.println("Please enter at least one valid day that the supplier delivers.");
                continue;
            }
            break;
        }

        int periodicId = orderSvc.createPeriodicOrder(id,chosenDays);
        System.out.println("Add the first product to periodic order.");

        String again;
        do {
            int productId;
            while (true) {
                System.out.print("Enter Product ID: ");
                try {
                    productId = Integer.parseInt(in.nextLine().trim());
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("Invalid Product ID. Please enter a valid number.");
                }
            }

            int qty;
            while (true) {
                System.out.print("Enter Product's Quantity you want to order: ");
                try {
                    qty = Integer.parseInt(in.nextLine().trim());
                    break;
                } catch (NumberFormatException e) {
                    System.out.println("Invalid quantity. Please enter a valid number.");
                }
            }

            if (orderSvc.addPeriodicOrderLine(periodicId, productId, qty,branchID))
                System.out.println("Product added to periodic order successfully.");
            else
                System.out.println("Product could not be added to periodic order.");

            while (true) {
                System.out.print("Add another product to this periodic order? (yes/no): ");
                again = in.nextLine().trim().toLowerCase();
                if (again.equalsIgnoreCase("yes") || again.equalsIgnoreCase("no")) break;
                System.out.println("Invalid input. Please type 'yes' or 'no'.");
            }
        } while (again.equalsIgnoreCase("yes"));

        String details = orderSvc.getPeriodicOrderDetails(periodicId);
        if (details == null) {
            System.out.println("Note: Periodic order was created but no details available yet.");
        } else {
            System.out.println("\n" + details);
        }
    }

    private static void supplyInfoMenu(Scanner in, OrderService orderSvc) {
        while (true) {
            System.out.println("\n-- Supply Orders Information --");
            System.out.println("1) View Supply Order History");
            System.out.println("2) View Supply Order Details by Order ID");
            System.out.println("3) View Supply Orders by Supplier ID");
            System.out.println("4) View All Supply Orders in Date Range");
            System.out.println("5) View Cost Price History by product ID");
            System.out.println("0) Back");
            System.out.print("> ");
            String choice = in.nextLine().trim();

            switch (choice) {
                case "1" -> {
                    System.out.println("=== Supply Orders History ===");
                    for (String line : orderSvc.getAllSuppliesSummaries()) {
                        System.out.println(line);
                    }
                }

                case "2" -> {
                    int supplyOrderId = -1;
                    while (true) {
                        System.out.print("Enter Supply Order ID to view details: ");
                        String input = in.nextLine().trim();
                        try {
                            supplyOrderId = Integer.parseInt(input);
                            break;
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer Supply Order ID.");
                        }
                    }
                    String details = orderSvc.getSupplyOrderDetails(supplyOrderId);
                    if (details == null) {
                        System.out.println("No supply order found with ID " + supplyOrderId + ".");
                    } else {
                        System.out.println(details);
                    }
                }
                case "3" -> {
                    int supplierId = -1;
                    while (true) {
                        System.out.print("Enter Supplier ID to view all supply orders: ");
                        String input = in.nextLine().trim();
                        try {
                            supplierId = Integer.parseInt(input);
                            break;
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer Supplier ID.");
                        }
                    }

                    List<String> orders = orderSvc.getSupplyOrdersBySupplierId(supplierId);
                    if (orders.isEmpty()) {
                        System.out.println("No supply orders found for this supplier.");
                    } else {
                        for (String orderDetails : orders) {
                            System.out.println(orderDetails);
                        }
                    }
                }

                case "4" -> {
                    LocalDate from = null, to = null;

                    while (from == null) {
                        System.out.print("Enter start date (YYYY-MM-DD): ");
                        try {
                            from = LocalDate.parse(in.nextLine().trim(), DateTimeFormatter.ISO_LOCAL_DATE);
                        } catch (DateTimeParseException e) {
                            System.out.println("Invalid format. Please use YYYY-MM-DD.");
                        }
                    }

                    while (to == null) {
                        System.out.print("Enter end date (YYYY-MM-DD): ");
                        try {
                            to = LocalDate.parse(in.nextLine().trim(), DateTimeFormatter.ISO_LOCAL_DATE);
                            if (to.isBefore(from)) {
                                System.out.println("End date must be after or equal to start date.");
                                to = null;
                            }
                        } catch (DateTimeParseException e) {
                            System.out.println("Invalid format. Please use YYYY-MM-DD.");
                        }
                    }

                    System.out.println("=== Supply orders in Date Range ===");
                    for (String line : orderSvc.getOrderDetailsInRange("SupplyOrder", from, to)) {
                        System.out.println(line);
                    }
                }

                case "5" -> {
                    int productId = -1;
                    while (true) {
                        System.out.print("Product ID: ");
                        String input = in.nextLine().trim();
                        try {
                            productId = Integer.parseInt(input);
                            break;
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer Product ID.");
                        }
                    }

                    System.out.println("Cost price history:");
                    for (String line : orderSvc.getSupplyHistoryPrices(productId)) {
                        System.out.println(line);
                    }
                }

                case "0" -> {
                    return;
                }

                default -> {
                    System.out.println("Invalid choice. Please select 0–5.");
                }
        }
    }
    }
    private static void suppliersManagementMenu(Scanner in,SuppliersService SupplierSvc,InventoryService invSvc) {
        while (true) {
            System.out.println("\n-- Manage Suppliers --");
            System.out.println("1) Show all suppliers and their details");
            System.out.println("2) Add a new supplier");
            System.out.println("3) Add products that a supplier provides");
            System.out.println("4) Add a supplier discount for a product");
            System.out.println("0) Back");
            System.out.print("> ");
            String choice = in.nextLine().trim();
            switch (choice) {
                case "1" -> {
                    // Display all suppliers (using SupplierDTO)
                    List<String> suppliers = SupplierSvc.getAllSuppliers();
                    if (suppliers.isEmpty()) {
                        System.out.println("No suppliers in the system.");
                    } else {
                        for (String s : suppliers) {
                            System.out.println(s.toString());
                        }
                    }
                }
                case "2" -> {
                    // Add a new supplier
                    addSupplier(in,SupplierSvc);
                }
                case "3" -> {
                    int prodId = -1;

                    while (true) {
                        System.out.print("Enter existing product ID: ");
                        String input = in.nextLine().trim();
                        try {
                            prodId = Integer.parseInt(input);
                            if (!invSvc.productExists(prodId)) {
                                System.out.println("Product not found. Please enter a valid product ID.");
                            } else {
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer product ID.");
                        }
                    }
                    addProductToSuppllier(in, SupplierSvc, prodId);
                }
                case "4" -> {
                    // -------------- Add Supplier Discount for a Product --------------
                    int supId2 = -1;
                    while (true) {
                        System.out.print("Enter supplier ID: ");
                        String input = in.nextLine().trim();
                        try {
                            supId2 = Integer.parseInt(input);
                            if (!SupplierSvc.supplierExists(supId2)) {
                                System.out.println("Supplier not found. Please enter a valid supplier ID.");
                            } else {
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer supplier ID.");
                        }
                    }

                    int prodId2 = -1;
                    while (true) {
                        System.out.print("Enter product ID that the supplier provides: ");
                        String input = in.nextLine().trim();
                        try {
                            prodId2 = Integer.parseInt(input);
                            break;
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer product ID.");
                        }
                    }

                    int minQty = -1;
                    while (true) {
                        System.out.print("Enter minimum quantity for discount: ");
                        String input = in.nextLine().trim();
                        try {
                            minQty = Integer.parseInt(input);
                            if (minQty <= 0) {
                                System.out.println("Minimum quantity must be a positive integer.");
                            } else {
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid integer.");
                        }
                    }

                    double discount = -1;
                    while (true) {
                        System.out.print("Enter discount percentage (e.g., 10.5): ");
                        String input = in.nextLine().trim();
                        try {
                            discount = Double.parseDouble(input);
                            if (discount < 0 || discount > 100) {
                                System.out.println("Discount must be between 0 and 100.");
                            } else {
                                break;
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Invalid input. Please enter a valid number.");
                        }
                    }

                    boolean added = SupplierSvc.addSupplierDiscount(supId2, prodId2, minQty, discount);
                    if (added) {
                        System.out.println("Discount added successfully.");
                    } else {
                        System.out.println("Error: Could not add the discount. Either the supplier does not provide this product or the IDs are invalid.");
                    }
                }

                case "0" -> {
                    System.out.println("Returning to Suppliers & Supply Orders Main Menu....");
                    return;
                }
                default -> {
                    System.out.println("Invalid choice, please try again.");
                }


            }
        }
    }

    private static void addSupplier(Scanner in, SuppliersService SupplierSvc) {
        // 1) Name
        System.out.print("Enter supplier name: ");
        String name = in.nextLine().trim();

        // 2) Delivery service (true/false)
        Boolean hasDelivery = null;
        while (hasDelivery == null) {
            System.out.print("Does the supplier have delivery service? (true/false): ");
            String input = in.nextLine().trim().toLowerCase();
            if (input.equals("true")) {
                hasDelivery = true;
            } else if (input.equals("false")) {
                hasDelivery = false;
            } else {
                System.out.println("Invalid input. Please enter 'true' or 'false'.");
            }
        }

        // 3) Days of week
        Set<DayOfWeek> daysSet = new HashSet<>();
        while (daysSet.isEmpty()) {
            System.out.print("Enter list of supply days (e.g., MONDAY,WEDNESDAY,FRIDAY): ");
            String daysLine = in.nextLine().trim();
            boolean allValid = true;

            for (String dStr : daysLine.split(",")) {
                String token = dStr.trim().toUpperCase();
                if (token.isEmpty()) continue;
                try {
                    DayOfWeek day = DayOfWeek.valueOf(token);
                    daysSet.add(day);
                } catch (IllegalArgumentException e) {
                    System.out.println("Invalid day: \"" + token + "\". Please enter valid days like MONDAY, TUESDAY, etc.");
                    allValid = false;
                }
            }

            if (!allValid || daysSet.isEmpty()) {
                System.out.println("Please enter at least one valid day of the week.");
                daysSet.clear();
            }
        }

        // 4) Delivery area (integer)
        int deliveryArea = -1;
        while (true) {
            System.out.print("Enter delivery area (integer): ");
            String input = in.nextLine().trim();
            try {
                deliveryArea = Integer.parseInt(input);
                break;
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid integer.");
            }
        }

        // 5) Create supplier
        int newSupplierId = SupplierSvc.createSupplier(name, hasDelivery, daysSet, deliveryArea);
        System.out.println("New supplier added with ID: " + newSupplierId);
    }


    private static void addProductToSuppllier(Scanner in, SuppliersService SupplierSvc, int prodId) {
        int supId = -1;

        while (true) {
            System.out.print("Enter supplier ID: ");
            String input = in.nextLine().trim();
            try {
                supId = Integer.parseInt(input);
                if (!SupplierSvc.supplierExists(supId)) {
                    System.out.println("Supplier not found. Please enter a valid supplier ID.");
                } else {
                    break; // קלט תקין וספק קיים
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid integer supplier ID.");
            }
        }

        double basePrice = -1;
        while (true) {
            System.out.print("Enter the base price the supplier charges for the product: ");
            String input = in.nextLine().trim();
            try {
                basePrice = Double.parseDouble(input);
                if (basePrice < 0) {
                    System.out.println("Base price cannot be negative.");
                } else {
                    break;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid number for the base price (e.g., 12.5).");
            }
        }

        boolean success = SupplierSvc.addProductToSupplier(supId, prodId, basePrice);
        if (success) {
            System.out.println("Product added to supplier successfully.");
        } else {
            System.out.println("Oops, could not add the product to the supplier.");
        }
    }




    private static void UpdatePeriodicProcess(Scanner in, OrderService orderSvc, int PerOrderID,int branchID) {
        int perOrderId = PerOrderID;
        String input;
        do {
            System.out.println("\n-- Edit Periodic Order Mode --");
            System.out.println(orderSvc.getPeriodicOrderDetails(PerOrderID));
            System.out.println("1) update exist product quantity");
            System.out.println("2) add product to Periodic order");
            System.out.println("3) remove product from Periodic order");
            System.out.println("4) Cancel Periodic Order");
            System.out.println("0) Back to Manage Supply Orders");
            System.out.print("> ");
            input = in.nextLine().trim();

            switch (input) {
                case "1" -> {
                    int productId = safeReadInt(in, "Enter Product ID to update quantity: ");
                    if (!orderSvc.existProdPeriodic(perOrderId, productId)) {
                        System.out.println("Error: Product ID " + productId + " is not part of this periodic order.");
                        break;
                    }
                    int newQuantity = safeReadInt(in, "Enter new quantity: ");
                    boolean success = orderSvc.updateQntProdPeriodic(perOrderId, productId, newQuantity,branchID);
                    System.out.println(success ? "Quantity updated." : "Failed to update quantity.");
                }
                case "2" -> {
                    int productId = safeReadInt(in, "Enter Product ID to add: ");
                    int quantity = safeReadInt(in, "Enter quantity: ");
                    boolean success = orderSvc.addPeriodicOrderLine(perOrderId, productId, quantity,branchID);
                    System.out.println(success ? "Product added." : "Failed to add product.");
                }
                case "3" -> {
                    int productId = safeReadInt(in, "Enter Product ID to delete: ");
                    if (!orderSvc.existProdPeriodic(perOrderId, productId)) {
                        System.out.println("Product not found in periodic order.");
                        break;
                    }
                    System.out.print("Are you sure you want to delete product " + productId + "? (yes/no): ");
                    String confirm = in.nextLine().trim();
                    if (confirm.equalsIgnoreCase("yes")) {
                        boolean removed = orderSvc.removeProdPeriodic(perOrderId, productId,branchID);
                        if (removed) {
                            System.out.println("Product " + productId + " was successfully removed.");
                            if (orderSvc.emprtyPeriodic(perOrderId)) {
                                if (orderSvc.deletePeriodic(perOrderId,branchID)) {
                                    System.out.println("No more products left. Periodic order deleted.");
                                    return;
                                }
                            }
                        } else {
                            System.out.println("Failed to remove product.");
                        }
                    } else {
                        System.out.println("Deletion cancelled.");
                    }
                }
                case "4" -> {
                    System.out.print("Are you sure you want to cancel periodic order " + perOrderId + "? (yes/no): ");
                    String confirm = in.nextLine().trim();
                    if (confirm.equalsIgnoreCase("yes")) {
                        boolean removed = orderSvc.deletePeriodic(perOrderId,branchID);
                        System.out.println(removed ? "Periodic order cancelled." : "Cancellation failed.");
                        if (removed) return;
                    } else {
                        System.out.println("Cancellation aborted.");
                    }
                }
                case "0" -> System.out.println("Returning to Manage Supply Orders menu...");
                default -> System.out.println("Invalid choice.");
            }
            } while (!input.equals("0"));
        }
        // Utility input reading with validation
        private static int safeReadInt(Scanner in, String prompt) {
            while (true) {
                System.out.print(prompt);
                try {
                    return Integer.parseInt(in.nextLine().trim());
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input. Please enter a valid integer.");
                }
            }
        }


    //private static void suppliersManagementMenu(Scanner in, OrderService orderSvc){}


    private static void generateReports(Scanner in, ReportService reportSvc, InventoryService invSvc,OrderService OrdSvc,SaleService SaleSvc) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String choice;
        do {
            System.out.println("\n-- Reports & Analytics Menu --");
            System.out.println("1) Inventory Report");
            System.out.println("2) Products To Order Report");
            System.out.println("3) Defective Items Report");
            System.out.println("4) Top‑Selling Products");
            System.out.println("5) Least‑Selling Products");
            System.out.println("6) Products Not Sold in Last N Days");
            System.out.println("0) Back");
            System.out.print("> ");
            choice = in.nextLine().trim();


            switch (choice) {
                case "1":
                    promptAndGenerateInventoryReport(in, invSvc, reportSvc);
                    break;
                case "2":
                    promptAndGenerateProductsToOrderReport(in, reportSvc);
                    break;
                case "3":
                    promptAndGenerateDefectiveItemsReport(in, reportSvc);
                    break;
                case "4": {
                    int n = readInt(in, "How many top products to list? ");
                    System.out.println("\nTop‑Selling Products:");
                    for (String line : SaleSvc.getTopSellingProducts(n)) {
                        System.out.println(line);
                    }
                    break;
                }

                case "5": {
                    int n = readInt(in, "How many least‑selling products to list? ");
                    System.out.println("\nLeast‑Selling Products:");
                    for (String line : SaleSvc.getLeastSellingProducts(n)) {
                        System.out.println(line);
                    }
                    break;
                }

                case "6": {
                    int days = readInt(in, "Show products not sold in how many days? ");
                    System.out.printf("%nProducts not sold in last %d days:%n", days);
                    for (String line : SaleSvc.getProductNotSale(days)) {
                        System.out.println(line);
                    }
                    break;
                }

                case "0":
                    System.out.println("Returning to main menu...");
                    break;
                default:
                    System.out.println("Invalid choice, please enter 0-3.");
            }
        } while (!choice.equals("0"));
    }

    public static void promptAndGenerateInventoryReport(Scanner in, InventoryService invSvc, ReportService reportSvc) {
        List<CategoryDTO> allDtos = invSvc.getAllCategoryDTOs();
        //List<String> allCats = invSvc.getAllCategoryNames();
        System.out.println("Available categories (hierarchy):");
        for (CategoryDTO cat :allDtos){
            System.out.println(cat);
        }
        List<Integer> selectedCats;
        while (true) {
            System.out.print("Enter categories id (comma-separated) or blank for all: ");
            String  line = in.nextLine().trim();
            if (line.isEmpty()) {
                selectedCats = List.of();
                break;
            }
            // Replace hyphens with commas, then split
            String normalized = line.replaceAll("[-]", ",");
            String[] tokens = normalized.split(",");

            selectedCats = new ArrayList<>();
            for (String token : tokens) {
                token = token.trim();
                if (token.isEmpty()) {
                    continue;
                }
                try {
                    int id = Integer.parseInt(token);
                    selectedCats.add(id);
                } catch (NumberFormatException ex) {
                    System.out.printf("Warning: '%s' is not a valid number; skipping.%n", token);
                }
            }

            if (selectedCats.isEmpty()) {
                System.out.println("No valid IDs entered. Please try again.");
                continue;
            }

            if (invSvc.allCategoryExists(selectedCats)) {
                break;
            }
            System.out.println("Unknown categories entered. Please try again.");
        }

        // 3) קלט שם היוצר
        System.out.print("Enter your name: ");
        String createdBy = in.nextLine().trim();

        // 4) קבלת שורות הדו״ח והדפסה
        List<String> lines = reportSvc.getInventoryReportLines(selectedCats, createdBy);
        System.out.println();
        lines.forEach(System.out::println);
    }


    // ------------- Products To Order Report -------------

    public static void promptAndGenerateProductsToOrderReport(Scanner in, ReportService reportSvc) {

        System.out.print("Enter your name: ");
        String createdBy = in.nextLine().trim();

        List<String> lines = reportSvc.getProductsToOrderReportLines(createdBy);
        System.out.println();
        lines.forEach(System.out::println);
    }

    // ------------- Defective Items Report -------------

    public static void promptAndGenerateDefectiveItemsReport(
            Scanner in, ReportService reportSvc) {

        LocalDate start = null;
        while (start == null) {
            System.out.print("Start date (YYYY-MM-DD): ");
            try {
                start = LocalDate.parse(in.nextLine().trim(), DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid format. Please use YYYY-MM-DD.");
            }
        }

        LocalDate end = null;
        while (end == null) {
            System.out.print("End date   (YYYY-MM-DD): ");
            try {
                end = LocalDate.parse(in.nextLine().trim(), DateTimeFormatter.ISO_LOCAL_DATE);
                if (end.isBefore(start)) {
                    System.out.println("End date must be on or after start date.");
                    end = null;
                }
            } catch (DateTimeParseException e) {
                System.out.println("Invalid format. Please use YYYY-MM-DD.");
            }
        }

        System.out.print("Enter your name: ");
        String createdBy = in.nextLine().trim();

        List<String> lines = reportSvc.getDefectiveItemsReportLines(start, end, createdBy);
        System.out.println();
        lines.forEach(System.out::println);
    }
}
