package DomainLayer.inventoryDomain.manager;

import org.springframework.transaction.annotation.Transactional;

import DomainLayer.inventoryDomain.inventory.*;

import java.util.*;
import java.time.LocalDate;
import java.util.stream.Collectors;

import DomainLayer.repository.inventoryRepo.DefectiveItemRepository;
import DomainLayer.repository.inventoryRepo.ItemRepository;
import DomainLayer.repository.inventoryRepo.PriceHistoryRepository;
import DomainLayer.repository.inventoryRepo.ProductRepository;
import org.springframework.stereotype.Component;

import static DomainLayer.inventoryDomain.reports.Report.FMT;

@Component
@Transactional(rollbackFor = Exception.class)
public class InventoryManager {

    private final ProductRepository productRepository;
    private final ItemRepository itemRepository;
    private final DefectiveItemRepository defectiveItemRepository;
    private final CategoryManager categoryManager;
    private final SalesManager salesManager;
    private final PriceHistoryRepository priceHistoryRepository;
    private final SuppliersManager SupplierManager;


    public InventoryManager(ProductRepository productRepository,
                            ItemRepository itemRepository,
                            DefectiveItemRepository defectiveItemRepository,
                            CategoryManager categoryManager,
                            SalesManager salesManager,
                            PriceHistoryRepository priceHistoryRepository,SuppliersManager SupplierManager) {
        this.productRepository = productRepository;
        this.itemRepository = itemRepository;
        this.defectiveItemRepository = defectiveItemRepository;
        this.categoryManager = categoryManager;
        this.salesManager = salesManager;
        this.priceHistoryRepository = priceHistoryRepository;
        this.SupplierManager = SupplierManager;
    }

    public boolean productExistByID(int id){
        return productRepository.findById(id).isPresent();
    }

    public boolean reportDefectiveItem(Integer productId, int itemId, String defectType, String description) {
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return false;
        }

        Item removedItem = itemRepository.findById(itemId).orElse(null);
        if (removedItem == null || removedItem.getProductId() != productId) {
            return false;
        }

        if (!productRepository.removeItemFromProduct(itemId)) {
            return false; // sold or reported meanwhile
        }
        DefectiveItem defectiveItem = new DefectiveItem(removedItem.getItemID(),removedItem.getProductId(), defectType, description, LocalDate.now());
        defectiveItemRepository.save(defectiveItem);

        return true;
    }

    /*
    public List<DefectiveItem> getDefectiveItemsByDate(LocalDate start, LocalDate end) {
        List<DefectiveItem> itemsInRange = new ArrayList<>();
        List<DefectiveItem> allDefectiveItems = defectiveItemRepository.findAll();

        for (DefectiveItem di : allDefectiveItems) {
            LocalDate d = di.getDefectDate();
            if ((d.isEqual(start) || d.isAfter(start)) &&
                    (d.isEqual(end)   || d.isBefore(end))) {
                itemsInRange.add(di);
            }
        }

        return itemsInRange;
    }

     */


    public List<String> getAllProductsAsStrings() {
        return productRepository.findAll().stream()
                .map(Product::toString)
                .collect(Collectors.toList());
    }

    public int creatAndAddNewProduct(String productName, String manufacturer, String mainCategory, int minQuantity,
                                      double basePrice, String subCategory, String sub_subCategory,double weight) {
        Product newProduct = createNewProduct(productName, manufacturer, mainCategory, subCategory, sub_subCategory ,minQuantity, basePrice,weight); //creat new instance of product
        categoryManager.AddProductToCategory(mainCategory, subCategory, sub_subCategory, newProduct);
        return newProduct.getProductID();
    }
    public Product createNewProduct(String productName, String manufacturer, String mainCategory, String subCat, String sub_subCat , int minQuantity, Double basePrice, Double weight){
        Product p = new Product(productName,
                manufacturer,
                mainCategory,
                subCat,
                sub_subCat,
                minQuantity,
                basePrice, weight);
        return p;
    }

    public boolean canDeleteProduct(int productId) {
        // 1. Retrieve the product from the repository
        Optional<Product> opt = productRepository.findById(productId);
        if (opt.isEmpty()) {
            return false;  // Product does not exist
        }

        Product p = opt.get();
        // 2. Check if both store and warehouse quantities are zero
        if (p.getQuantityInStore() == 0 && p.getQuantityInWarehouse() == 0) {
            priceHistoryRepository.deleteProduct(productId);
            SupplierManager.deleteProductFromSuppliers(productId);
            productRepository.delete(productId);
            return true;
        }

        // Cannot delete if quantities are above zero
        return false;
    }


    public boolean updateProductPrice(Integer productId, double newPrice) {
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) return false;

        if (product.getBasePrice() != newPrice) {
            product.setBasePrice(newPrice);
            PriceHistory historyEntry = new PriceHistory(product.getProductID(), newPrice, LocalDate.now());
            product.addPriceEntry(historyEntry);
            priceHistoryRepository.save(historyEntry);
            productRepository.update(product);
            // A running discount also applies to the new price
            productRepository.recalculatePriceForProduct(productId, LocalDate.now());
            return true;
        }
        return false;
    }


    public List<String> getPriceHistoryLines(int productId) {
        Product p = productRepository.findById(productId).orElse(null);
        List<String> lines = new ArrayList<>();

        if (p == null) {
            lines.add("Error: product not found: " + productId);
            return lines;
        }

        List<PriceHistory> history = priceHistoryRepository.findByProductId(productId);
        if (history.isEmpty()) {
            lines.add("No price history for product ID " + productId);
            return lines;
        }

        lines.add("Price history for product ID " + productId + ":");
        lines.add("------------------------------------------");
        for (PriceHistory ph : history) {
            lines.add(String.format(
                    "%s -> %.2f",
                    ph.startDate().format(FMT),
                    ph.price()
            ));
        }
        return lines;
    }

    public boolean setProductReorderThreshold(int productId, int newThreshold) {
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return false;
        }
        product.setMinQuantity(newThreshold);
        productRepository.update(product);
        return true;
    }

    public void autoAdjustMinQuantity(int productID, int extraUnits) {
        Product product = productRepository.findById(productID).orElse(null);
        if (product != null) {
            int avgPerDay = salesManager.getAverageDailySalesLastMonth(productID);
            int newMinQuantity = avgPerDay + extraUnits;
            product.setMinQuantity(newMinQuantity);
            productRepository.update(product);
        }
    }

    public Optional<Product> getProductById(Integer productId) {
        return productRepository.findById(productId);
    }


    public String getProductDetailsString(int productId) {
        Optional<Product> optionalProduct = productRepository.findById(productId);
        if (optionalProduct.isEmpty()) {
            return null;
        }

        Product p = optionalProduct.get();
        return String.format(
                "ID: %d\nName: %s\nManufacturer: %s\nBase Price: %.2f\nCurrent Price: %.2f\nQuantity in Store: %d\nQuantity in Warehouse: %d\nTotal Quantity: %d\nMain Category: %s\nSub Category: %s\nSub sub Category: %s\nMin Quantity to alert: %d",
                p.getProductID(), p.getProductName(), p.getManufacturer(),
                p.getBasePrice(), p.getCurrentPrice(),
                p.getQuantityInStore(), p.getQuantityInWarehouse(), p.getTotalQuantity(),
                p.getMainCategory(), p.getSubCategory(), p.getSub_subCategoryCategory(),
                p.getMinQuantity()
        );
    }
/*
    public Product getProductByName(String name) {
        for (Product p : productRepository.findAll()) {
            if (p.getProductName().equals(name)) {
                return p;
            }
        }
        return null;
    }

    public Item findItemById(int itemId) {
        return itemRepository.findById(itemId).orElse(null);
    }


    public double getLastRecordedPrice(int productId) {
        return priceHistoryRepository.getLastRecordedPrice(productId);
    }

*/
    public boolean moveItemToStore(int itemID) {
        Item item = itemRepository.findById(itemID).orElse(null);
        if (item != null) {
            productRepository.lock(item.getProductID());
            item = itemRepository.findById(itemID).orElse(null); // it may have been moved or sold meanwhile
        }
        if (item != null && item.getLocation() == LocationType.WAREHOUSE) {

            Product product = productRepository.findById(item.getProductID()).orElse(null);
            if (product == null) return false;

            item.setLocation(LocationType.STORE);
            itemRepository.update(item);

            product.MoveItemFromWarehouseToStore();
            productRepository.update(product);

            return true;
        }
        return false;
    }

    //--------------------------------shortages------------------------------------//
    /**
     * Recomputes the shortage for the given product
     */
    public  Map<Integer, Integer> getShortages() {
        List<Product> products = productRepository.findAll();
        Map<Integer, Integer> shortages = new HashMap<>();

        for (Product p : products) {
            int stockLevel = p.getTotalQuantity();
            int minimumNeeded = p.getMinQuantity();

            if (stockLevel < minimumNeeded) {
                shortages.put(p.getProductID(), minimumNeeded - stockLevel);
            }
        }
        return shortages;
    }
}
