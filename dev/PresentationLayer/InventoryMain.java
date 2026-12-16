package PresentationLayer;
import ServiceLayer.*;
import config.DatabaseConfig;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;


import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Scanner;
import java.util.stream.Collectors;

public class InventoryMain {
    public enum UserRole {
        StoreKeeper,
        Cashier,
        WarehouseManager,
        StoreManager
    }
    public InventoryMain() throws Exception{}

    public void connectBranch(int branchID, String user_name) throws Exception {
        UserRole role;
        if (user_name.contains("StoreKeeper")) {
            role = UserRole.StoreKeeper;
        } else if (user_name.contains("Cashier")) {
            role = UserRole.Cashier;
        } else if (user_name.contains("WarehouseManager")) {
            role = UserRole.WarehouseManager;
        } else if (user_name.contains("StoreManager")) {
            role = UserRole.StoreManager;
        }else {
        throw new IllegalArgumentException("Unknown role in username: " + user_name);
        }
//    String createBranch = in.nextLine().trim().toLowerCase();
//    if (createBranch.equals("yes")) {
//        System.out.print("Enter the new branch number: ");
//        int newBranchId = Integer.parseInt(in.nextLine().trim());
//        System.setProperty("app.schema", "branch_" + newBranchId);
//        System.setProperty("app.profile", "full");
//        DataSource tempDataSource = new DatabaseConfig().dataSource();
//        if (!createNewBranchSchema(newBranchId, tempDataSource)) {
//            System.err.println("Failed to create new branch. Exiting...");
//            return;
//        }
//    }

            // הגדרת הסכמה לפי מספר הסניף
            System.setProperty("app.schema", "branch_" + branchID);
            System.setProperty("app.profile", "full");

            AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(DatabaseConfig.class);

            // טוען את השירותים ומריץ את המערכת
            InventoryService invSvc = context.getBean(InventoryService.class);
            DiscountService discSvc = context.getBean(DiscountService.class);
            OrderService orderSvc = context.getBean(OrderService.class);
            ReportService reportSvc = context.getBean(ReportService.class);
            SuppliersService suppSvc = context.getBean(SuppliersService.class);
            SaleService saleSvc = context.getBean(SaleService.class);

            InventoryMainMenu.run(user_name, role, branchID, invSvc, discSvc, orderSvc, reportSvc, suppSvc, saleSvc);
            orderSvc.shutdownScheduler();
            context.close();

        }

        public static boolean createNewBranchSchema(int branchId,DataSource dataSource){
            String schemaName = "branch_" + branchId;
            try (Connection conn = dataSource.getConnection()) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("CREATE SCHEMA IF NOT EXISTS " + schemaName);
                }

                boolean success1 = executeSqlScriptWithSchema(schemaName, "empty_schema.sql", conn);

                return success1;

            } catch (Exception e) {
                e.printStackTrace();
                return false;
            }
        }
        public static boolean executeSqlScriptWithSchema (String schemaName, String scriptResourceName, Connection conn)
        {
            try (InputStream inputStream = InventoryMain.class.getClassLoader().getResourceAsStream(scriptResourceName)) {
                if (inputStream == null) {
                    System.err.println("SQL script not found: " + scriptResourceName);
                    return false;
                }

                String sql = new BufferedReader(new InputStreamReader(inputStream))
                        .lines()
                        .collect(Collectors.joining("\n"));

                // החלפת משתנה ${SCHEMA} בשם הסכמה בפועל
                sql = sql.replace("${SCHEMA}", schemaName);

                String[] statements = sql.split(";\\s*(\\r?\\n)+");

                try (Statement stmt = conn.createStatement()) {
                    for (String statement : statements) {
                        statement = statement.trim();
                        if (!statement.isEmpty() && !statement.startsWith("/*!")) {
                            stmt.execute(statement);
                        }
                    }
                }

                System.out.println("SQL script executed successfully for schema: " + schemaName);

                return true;

            } catch (Exception e) {
                System.err.println("Error executing SQL script for schema " + schemaName);
                e.printStackTrace();
                return false;
            }
        }

    }

