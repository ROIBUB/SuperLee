package test;

import config.DatabaseConfig;
import DomainLayer.inventoryDomain.discount.Discount;
import DomainLayer.inventoryDomain.discount.DiscountTargetType;
import DomainLayer.inventoryDomain.inventory.*;
import DomainLayer.inventoryDomain.manager.*;
import DomainLayer.inventoryDomain.orders.OrderLine;
import DomainLayer.repository.inventoryRepo.*;
import DomainLayer.inventoryDomain.supplier.Supplier;
import DomainLayer.inventoryDomain.supplier.SupplierProductDiscount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;
import ServiceLayer.DiscountService;
import ServiceLayer.InventoryService;
import ServiceLayer.OrderService;
import ServiceLayer.SuppliersService;

import support.DatabaseExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(DatabaseExtension.class)
@SpringBootTest
@ContextConfiguration(classes = DatabaseConfig.class)

public class InventoryTests {

    @Autowired
    private InventoryManager inventoryManager;

    @Autowired
    private DiscountManager discountManager;

    @Autowired
    private SuppliersManager supplierManager;

    @Autowired
    private SalesManager salesManager;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private DiscountService discountService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private SuppliersService suppliersService;

    @Autowired
    private ReportManager reportManager;

    @Autowired
    private DefectiveItemRepository defectiveItemRepository;
    @Autowired
    private OrderService orderService;
    @Autowired
    private PeriodicOrderLineRepository periodicOrderLineRepository;


    @BeforeEach
    void setUp() {
    }

    @Test
    void testCreateProductAddItemsAndSell() {
        int productId = inventoryManager.creatAndAddNewProduct("Apple Juice", "Company", "Drinks", 5, 10.0, "Juices", "1L",0.5);
        Product product = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(product, "Product should not be null");
        // הוספת שני פריטים
        Item item1 = new Item(productId, LocationType.STORE, 7.5, LocalDate.now().plusDays(5));
        Item item2 = new Item(productId, LocationType.STORE, 7.5, LocalDate.now().plusDays(5));

        productRepository.addItemToProduct(item1);
        productRepository.addItemToProduct(item2);

        product = inventoryManager.getProductById(productId).orElse(null);

        assertEquals(2, product.getItems().size(), "Product should contain 2 items");

        // יצירת מכירה חדשה
        int saleId = salesManager.addNewSale();
        assertTrue(saleId > 0, "Sale ID should be valid");

        // הוספת כל הפריטים למכירה
        for (Item item : product.getItems()) {
            boolean addedToSale = salesManager.addItemToNewSale(item.getItemID());
            assertTrue(addedToSale, "Item should be added to sale");
        }

        product = inventoryManager.getProductById(productId).orElse(null);
        // בדיקת שהפריטים נעלמו מהמלאי
        assertEquals(0, product.getItems().size(), "All items should be removed after sale");

    }



    @Test
    public void testAddAndActivateDiscount() {
        // יצירת מוצר
        int productId = inventoryManager.creatAndAddNewProduct(
                "Apple Juice", "Company", "Drinks", 5, 10.0, "Juices", "1L" , 5
        );
        Product product = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(product);

        // יצירת הנחה שמתחילה היום
        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(5);
        boolean added = discountService.addDiscount(start, end, 20, productId, "PRODUCT");
        assertTrue(added);

        // אקטיבציה של ההנחות
        discountService.applyDailyDiscountLogic(LocalDate.now());

        // שליפת ההנחות הפעילות היום שקשורות למוצר הזה בלבד
        List<Discount> activeForProduct = discountManager.findActive().stream()
                .filter(d -> d.getTargetType() == DiscountTargetType.PRODUCT && d.getTargetId() == productId)
                .collect(Collectors.toList());

        assertEquals(1, activeForProduct.size());

        Discount discount = activeForProduct.get(0);
        assertEquals(20, discount.getPercentage());
        assertEquals(start, discount.getStartDate());
        assertEquals(end, discount.getEndDate());
    }


    @Test
    public void testUpdateBasePriceUpdatesHistory() {
        int productId = inventoryManager.creatAndAddNewProduct(
                "Apple Juice", "Company", "Drinks", 5, 10.0, "Juices", "1L", 5
        );
        Product product = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(product);

        // שינוי מחיר בסיס
        double newPrice = 12.5;
        inventoryService.updateBasePrice(productId, newPrice);

        // שליפת המוצר מחדש כדי לוודא שהמידע מעודכן
        Product updatedProduct = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(updatedProduct);

        // שליפת היסטוריית המחירים
        List<PriceHistory> history = updatedProduct.getPriceHistory();
        assertNotNull(history);
        assertFalse(history.isEmpty());

        // בדיקה שהמחיר האחרון הוא המחיר החדש
        PriceHistory latest = history.get(history.size() - 1);
        assertEquals(newPrice, latest.price());
        assertEquals(LocalDate.now(), latest.startDate());
    }



    @Test
    public void testCreateSupplierAndAddProducts() {
        // יצירת מוצרים קיימים
        int prodId1 = inventoryManager.creatAndAddNewProduct("Orange Juice", "CompanyA", "Drinks", 8, 9.5, "Juices", "1L",5);
        int prodId2 = inventoryManager.creatAndAddNewProduct("Tomato Sauce", "CompanyB", "Drinks", 15, 4.0, "Sauces", "500g",0.5);

        Product p1 = inventoryManager.getProductById(prodId1).orElse(null);
        Product p2 = inventoryManager.getProductById(prodId2).orElse(null);
        assertNotNull(p1);
        assertNotNull(p2);

        // יצירת ספק
        Set<DayOfWeek> deliveryDays = new HashSet<>(Arrays.asList(DayOfWeek.MONDAY, DayOfWeek.THURSDAY));
        int supplierId = suppliersService.createSupplier("BestSupplier", true, deliveryDays, 1);

        Supplier supplier = supplierManager.getSupplierByID(supplierId);
        assertNotNull(supplier);
        assertEquals("BestSupplier", supplier.getSupplierName());

        // הוספת מוצרים שהספק מספק
        boolean success1 = suppliersService.addProductToSupplier(supplierId, prodId1, 8.5);
        boolean success2 = suppliersService.addProductToSupplier(supplierId, prodId2, 3.7);
        assertTrue(success1);
        assertTrue(success2);

        // אימות שהמוצרים נמצאים ברשימת המוצרים של הספק
        Supplier updated = supplierManager.getSupplierByID(supplierId);
        assertNotNull(updated);

        Map<Integer, Double> productPrices = updated.getProductPrices();
        assertEquals(2, productPrices.size());
        assertTrue(productPrices.containsKey(prodId1));
        assertTrue(productPrices.containsKey(prodId2));
        assertEquals(8.5, productPrices.get(prodId1));
        assertEquals(3.7, productPrices.get(prodId2));
    }

    @Test
    public void testReportDefectiveItem() {
        // יצירת מוצר והוספת פריט
        int productId = inventoryManager.creatAndAddNewProduct(
                "Chocolate Bar", "SweetCo", "Snacks", 20, 2.5, "Candy", "50g",0.05
        );
        Product product = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(product);

        LocalDate expDate = LocalDate.now().plusMonths(3);
        Item item1 = new Item(productId, LocationType.STORE, 7.5, LocalDate.now().plusDays(5));

        productRepository.addItemToProduct(item1);
        product = inventoryManager.getProductById(productId).orElse(null);

        assertEquals(1, product.getItems().size(), "Product should contain 1 item");

        boolean success = inventoryManager.reportDefectiveItem(productId, item1.getItemID(), "broken", "broken");
        assertTrue(success);

        // בדיקה שהפריט באמת הוסר מהמוצר
        Product updated = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(updated);
        assertTrue(updated.getItems().stream().noneMatch(i -> i.getItemID() == item1.getItemID()));

        // בדיקה שהפריט מופיע בדוח הפגומים של היום
        LocalDate today = LocalDate.now();
        List<DefectiveItem> reportRecords = defectiveItemRepository.findByDateRange(today, today);

        boolean found = reportRecords.stream().anyMatch(d ->
                d.getItemId() == item1.getItemID() &&
                        d.getProductId() == productId &&
                        d.getDefectType().equals("broken") &&
                        d.getDescription().equals("broken")
        );
        assertTrue(found);
    }



    @Test
    public void testMoveItemFromWarehouseToStore() {
        // יצירת מוצר
        int productId = inventoryManager.creatAndAddNewProduct(
                "Yogurt", "DairyCo", "Dairy Products", 10, 3.0, "Milk Products", "200ml",0.4
        );
        Product product = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(product);

        LocalDate expDate = LocalDate.now().plusMonths(2);

        Item warehouseItem = new Item(productId, LocationType.WAREHOUSE, 3.0, expDate);
        // הוספת פריט למחסן
        productRepository.addItemToProduct(warehouseItem);

        int warehouseItemId = warehouseItem.getItemID();
        assertTrue(warehouseItemId > 0);

        // הוספת פריט לחנות
        Item storeItem =new Item (productId, LocationType.STORE, 3.0, expDate);
        productRepository.addItemToProduct(storeItem);

        int storeItemId = storeItem.getItemID();
        assertTrue(storeItemId > 0);

        // בדיקת כמויות לפני ההעברה
        Product beforeMove = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(beforeMove);
        assertEquals(1, beforeMove.getQuantityInWarehouse());
        assertEquals(1, beforeMove.getQuantityInStore());

        // העברת פריט מהמחסן לחנות
        boolean moved = inventoryManager.moveItemToStore(warehouseItemId);
        assertTrue(moved);

        // בדיקת כמויות לאחר ההעברה
        Product afterMove = inventoryManager.getProductById(productId).orElse(null);
        assertNotNull(afterMove);
        assertEquals(0, afterMove.getQuantityInWarehouse());
        assertEquals(2, afterMove.getQuantityInStore());
    }

    @Test
    public void testPreventOverlappingDiscounts() {
        int productId = inventoryManager.creatAndAddNewProduct("Milk", "Tnuva", "Dairy Products", 10, 5.0, "Milk", "10L",5);
        LocalDate start = LocalDate.now();
        LocalDate end = start.plusDays(5);

        // הנחה ראשונה — צריכה להצליח
        boolean first = discountService.addDiscount(start, end, 10, productId, "PRODUCT");
        assertTrue(first);

        // ניסיון ליצור הנחה חופפת — צריך להיכשל
        boolean second = discountService.addDiscount(start.plusDays(2), end.plusDays(3), 15, productId, "PRODUCT");
        assertFalse(second);
    }


    @Test
    public void testCreateAndEditPeriodicOrder() {
        // יצירת מוצר
        int productId = inventoryManager.creatAndAddNewProduct("Pasta", "Osem", "Snacks", 10, 4.5, "Grain", "500g",0.5);

        // יצירת ספק
        int supId = supplierManager.createSupplier("Osem Supplier", true, Set.of(DayOfWeek.SUNDAY), 1);
        boolean added = supplierManager.addProductToSupplier(supId, productId, 4.0);
        assertTrue(added);

        // יצירת הזמנה תקופתיתֿ
        int perOrderId = orderService.createPeriodicOrder(supId,Set.of(DayOfWeek.SUNDAY));
        assertTrue(orderService.PeriodicOrderIdExist(perOrderId));


        // הוספת מוצר להזמנה
        boolean lineAdded = orderService.addPeriodicOrderLine(perOrderId, productId, 20, 0);
        assertTrue(lineAdded);

        // עדכון כמות המוצר
        boolean updated = orderService.updateQntProdPeriodic(perOrderId, productId, 50, 0);
        assertTrue(updated);

        // בדיקה שהכמות עודכנה באמת
        List<OrderLine> lines = periodicOrderLineRepository.findByOrderId(perOrderId);

        OrderLine line = lines.stream()
                .filter(l -> l.getProductID() == productId)
                .findFirst().orElse(null);
        assertNotNull(line);
        assertEquals(50, line.getQuantity());
    }


    @Test
    public void testProductsToOrderReportIncludesLowStockProduct() {
        int productId = inventoryManager.creatAndAddNewProduct("Toilet Paper", "CleanCo", "Toiletries", 10, 5.0, "Paper", "6 rolls",0.1);
        // לא נוסיף פריטים → הכמות תהיה 0 → צריך להופיע בדוח

        List<String> reportLines = reportManager.getProductsToOrderReportLines("manager");
        boolean found = reportLines.stream().anyMatch(line -> line.contains("Toilet Paper"));

        assertTrue(found);
    }


    @Test
    public void testFindBestSupplierByDiscountedPrice() {
        // יצירת מוצר חדש
        int productId = inventoryManager.creatAndAddNewProduct("Tomato Paste", "TomatoCo", "Snacks", 5, 4.0, "Sauces", "400g",0.4);
        Product product = productRepository.findById(productId).orElse(null);
        assertNotNull(product);

        // ספק ראשון – מחיר בסיס גבוה, אבל הנחה גדולה
        int sup1 = supplierManager.createSupplier("ExpensiveWithDiscount", true, Set.of(DayOfWeek.SUNDAY), 1);
        supplierManager.addProductToSupplier(sup1, productId, 10.0);
        supplierManager.addSupplierDiscount(sup1, productId, 20, 50);

        // ספק שני – מחיר בסיס נמוך, ללא הנחות
        int sup2 = supplierManager.createSupplier("CheapNoDiscount", true, Set.of(DayOfWeek.SUNDAY), 1);
        supplierManager.addProductToSupplier(sup2, productId, 8.0);
        // ללא הנחות

        // שליפת הספק המועדף
        SupplierProductDiscount best = supplierManager.findBestDiscount(product, 20);
        assertNotNull(best);

        int selectedSupId = best.getSupplierId();
        assertEquals(sup1, selectedSupId, "Supplier with best discounted price should be selected");
    }






}
