package DomainLayer.inventoryDomain.manager;

import DomainLayer.inventoryDomain.inventory.LocationType;

import DomainLayer.BusinessException;

import org.springframework.transaction.annotation.Transactional;

import DomainLayer.inventoryDomain.inventory.Item;
import DomainLayer.inventoryDomain.inventory.Product;
import DomainLayer.inventoryDomain.orders.OrderLine;
import DomainLayer.inventoryDomain.orders.SaleOrder;
import DomainLayer.repository.inventoryRepo.ItemRepository;
import DomainLayer.repository.inventoryRepo.ProductRepository;
import DomainLayer.repository.inventoryRepo.SaleOrderRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Component
@Transactional(rollbackFor = Exception.class)
public class SalesManager {
    private final SaleOrderRepository saleOrderRepository;
    private final ProductRepository productRepository;
    private final ItemRepository itemRepository;

    public SalesManager(
            SaleOrderRepository saleOrderRepository,
            ProductRepository productRepository,
            ItemRepository itemRepository) {

        this.saleOrderRepository = saleOrderRepository;
        this.productRepository = productRepository;
        this.itemRepository = itemRepository;
    }


//-----------------------------------------------------SaleOrder---------------------------------------------------------------//

    //for update old data create with today date by default
    public int addNewSale(){
        SaleOrder sale = new SaleOrder();
        saleOrderRepository.save(sale);
        return sale.getOrderID();
    }
    //for update old data
    public int addNewSale(LocalDate date){
        SaleOrder sale = new SaleOrder(date);
        saleOrderRepository.save(sale);
        return sale.getOrderID();
    }

    /** Sells the given quantities from the shelves in one sale. The items that expire first are sold first. */
    public int sell(Map<Integer, Integer> quantityByProduct) {
        SaleOrder sale = new SaleOrder();
        // Always lock in the same order, so two sales cannot wait for each other
        for (Map.Entry<Integer, Integer> entry : new TreeMap<>(quantityByProduct).entrySet()) {
            productRepository.lock(entry.getKey());
            Product product = productRepository.findById(entry.getKey())
                    .orElseThrow(() -> BusinessException.notFound("Product " + entry.getKey() + " does not exist"));
            List<Item> shelf = itemRepository.findByProductId(entry.getKey()).stream()
                    .filter(item -> item.getLocation() == LocationType.STORE)
                    .filter(item -> item.getExpDate() == null || !item.getExpDate().isBefore(LocalDate.now()))
                    .sorted(Comparator.comparing(Item::getExpDate, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Item::getItemID)).toList();
            int quantity = entry.getValue();
            if (quantity < 1) {
                throw BusinessException.rule("The quantity must be at least 1");
            }
            if (shelf.size() < quantity) {
                throw BusinessException.conflict("Only " + shelf.size() + " units of " + product.getProductName() + " can be sold from the store");
            }
            sale.addOrderLine(product, quantity, product.getCurrentPrice());
            for (Item item : shelf.subList(0, quantity)) {
                sale.addToTotalCost(item.getBuyPrice());
                productRepository.removeItemFromProduct(item.getItemID());
            }
        }
        saleOrderRepository.save(sale);
        saleOrderRepository.update(sale);
        return sale.getOrderID();
    }

    public boolean addItemToNewSale(int itemID) {
        Item SaleItem = itemRepository.findById(itemID).orElse(null);
        if (SaleItem == null) return false;

        Product product = productRepository.findById(SaleItem.getProductID()).orElse(null);
        if (product == null) return false;

        SaleOrder lastOrder = saleOrderRepository.findLastSaleOrder();
        if (lastOrder == null) return false;

        OrderLine existingLine = lastOrder.findOrderLineByProductID(product.getProductID());

        if (existingLine != null) {
            // Product exists in order, increase quantity by one
            existingLine.increaseQuantityBy1();
            // Update total cost // מחיר עלות מהספק
            lastOrder.addToTotalCost(SaleItem.getBuyPrice());
        } else {
            // Product doesn't exist, add new line
            double unitPrice = product.getCurrentPrice();//set the unit current price by the last price in price History
            lastOrder.addOrderLine(product, 1, unitPrice);
            // Update total cost
            lastOrder.addToTotalCost(SaleItem.getBuyPrice());
        }
        productRepository.removeItemFromProduct(SaleItem.getItemID());
        itemRepository.delete(SaleItem.getItemID());
        saleOrderRepository.update(lastOrder);//update lines,
        return true;
    }

    public SaleOrder findSaleOrderById(int saleId) {
        return saleOrderRepository.findById(saleId);
    }


    public double finalizeSale(int SaleorderID){
        SaleOrder currentSale = findSaleOrderById(SaleorderID);
        if (currentSale == null) return -1;
        return currentSale.getTotalOrderPrice();
    }


    /**
     * Gets the total quantity sold for a specific product within a date range.(product demand)
     */
    public int getProductSalesQuantityInDateRange(int productId, LocalDate startDate, LocalDate endDate) {
        return saleOrderRepository.getTotalProductSalesInDateRange(productId, startDate, endDate);
    }

    /**
     * Computes the average daily sales quantity for a given product
     * in the last 30 days (excluding today), rounded up to nearest integer.
     */
    public int getAverageDailySalesLastMonth(int productID) {
        LocalDate endDate = LocalDate.now().minusDays(1); // אתמול
        LocalDate startDate = endDate.minusDays(29);      // 30 ימים אחורה כולל אתמול

        int totalQuantitySold = getProductSalesQuantityInDateRange(productID, startDate, endDate);

        return (int) Math.ceil(totalQuantitySold / 30.0); // עיגול כלפי מעלה
    }

    //return string of Order Details for Saleorder and SupplyOrder
    public String showSaleOrderByID(int orderId){
        SaleOrder order = findSaleOrderById(orderId);
        if(order==null)
            return null;
        return order.toString();
    }

    public List<String> SaleOrdersByRange(LocalDate start,LocalDate end) {
        List<SaleOrder> orders = saleOrderRepository.findByDateRange(start, end);
        List<String> result = new ArrayList<>();
        for (SaleOrder sale : orders) {
            result.add(sale + "\n ------------------------------------------------------------");
        }
        return result;
    }

    public List<String> getAllSalesAsString() {
        List<SaleOrder> saleOrders = saleOrderRepository.findAll();
        List<String> result = new ArrayList<>();
        for (SaleOrder sale : saleOrders) {
            result.add(sale.toString() + "\n----------------------------");
        }
        return result;
    }

    //---------------statistics----------------

    public List<String> getTopSellingProductsAsStrings(int topN) {
        List<SaleOrder> sales = saleOrderRepository.findAll();

        Map<Integer, Integer> productSales = new HashMap<>();

        for (SaleOrder sale :sales) {
            for (OrderLine line : sale.getLines()) {
                int productId = line.getProductID();
                int quantity = line.getQuantity();
                productSales.put(productId, productSales.getOrDefault(productId, 0) + quantity);
            }
        }

        return productSales.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
                .limit(topN)
                .map(entry -> {
                    int pid = entry.getKey();
                    String name = productRepository.findById(pid)
                            .map(Product::getProductName)
                            .orElse("Unknown");
                    return String.format("• %s (ID=%d) - Quantity sold: %d", name, pid, entry.getValue());
                })
                .collect(Collectors.toList());
    }

    public List<String> getLeastSellingProductsAsStrings(int bottomN) {
        Map<Integer, Integer> productSales = new HashMap<>();

        for (SaleOrder sale : saleOrderRepository.findAll()) {
            for (OrderLine line : sale.getLines()) {
                int productId = line.getProductID();
                int quantity = line.getQuantity();
                productSales.put(productId, productSales.getOrDefault(productId, 0) + quantity);
            }
        }

        return productSales.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .limit(bottomN)
                .map(entry -> {
                    int pid = entry.getKey();
                    String name = productRepository.findById(pid)
                            .map(Product::getProductName)
                            .orElse("Unknown");
                    return String.format("• %s (ID=%d) - Quantity sold: %d", name, pid, entry.getValue());
                })
                .collect(Collectors.toList());
    }

    public List<String> getUnsoldProductsInLastNDays(int days) {
        LocalDate cutoffDate = LocalDate.now().minusDays(days);
        Set<Integer> soldProductIds = new HashSet<>();

        for (SaleOrder sale : saleOrderRepository.findByDateRange(cutoffDate, LocalDate.now())) {
            for (OrderLine line : sale.getLines()) {
                soldProductIds.add(line.getProductID());
            }
        }

        List<String> result = new ArrayList<>();
        for (Product product : productRepository.findAll()) {
            if (!soldProductIds.contains(product.getProductID())) {
                result.add(String.format("• %s (ID=%d)", product.getProductName(), product.getProductID()));
            }
        }

        if (result.isEmpty()) {
            result.add("All products were sold in the last " + days + " days.");
        }

        return result;
    }
}
