package DomainLayer.inventoryDomain.manager;

import java.time.DayOfWeek;

import DTO.EstimateWeeklyWeightDto;
import DomainLayer.inventoryDomain.inventory.Item;
import DomainLayer.inventoryDomain.inventory.LocationType;
import DomainLayer.inventoryDomain.inventory.Product;
import DomainLayer.inventoryDomain.orders.*;
import DomainLayer.DeliveryRequest;
import DomainLayer.repository.*;
import DomainLayer.inventoryDomain.supplier.Supplier;
import DomainLayer.inventoryDomain.supplier.SupplierProductDiscount;
import DomainLayer.repository.inventoryRepo.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


import java.time.LocalDate;
import java.util.*;

@Component
@Transactional(rollbackFor = Exception.class)
public class OrderManager {
    private final SupplyOrderRepository supplyOrderRepository;
    private final ProductRepository productRepository;
    private final PeriodicOrderRepository periodicOrderRepository;
    private final PeriodicOrderLineRepository periodicOrderLineRepository;
    private final SupplyOrderLineRepository orderLineRepository;
    private final InventoryManager inventoryManager;
    private final SuppliersManager suppliersManager;
    private final SalesManager salesManager;
    private final EstimateWeeklyWeightRepository estimateWeeklyWeightRepository;
    private final DeliveryRequestRepository deliveryRequestRepository;

    public OrderManager(DeliveryRequestRepository deliveryRequestRepository,EstimateWeeklyWeightRepository estimateWeeklyWeightRepository,
            SupplyOrderRepository supplyOrderRepository,
            InventoryManager inventoryManager, ProductRepository productRepository, PeriodicOrderRepository periodicOrderRepository, PeriodicOrderLineRepository periodicOrderLineRepository, SupplyOrderLineRepository orderLineRepository, SuppliersManager suppliersManager, SalesManager salesManager) {

        this.supplyOrderRepository = supplyOrderRepository;
        this.productRepository = productRepository;
        this.inventoryManager = inventoryManager;
        this.periodicOrderRepository = periodicOrderRepository;
        this.periodicOrderLineRepository = periodicOrderLineRepository;
        this.orderLineRepository = orderLineRepository;
        this.suppliersManager = suppliersManager;
        this.salesManager = salesManager;
        this.estimateWeeklyWeightRepository = estimateWeeklyWeightRepository;
        this.deliveryRequestRepository = deliveryRequestRepository;

        for (DayOfWeek d : DayOfWeek.values()) {
            periodicByDay.put(d, new ArrayList<>());
        }
    }

    //-----------------------------------------------------SupplyOrder---------------------------------------------------------------//

    public SupplyOrder findSupplyOrderById(int SupplyOrderID) {
        return supplyOrderRepository.findById(SupplyOrderID).orElse(null);    }

    //return string of Order Details for Saleorder and SupplyOrder
    public String showSupplyOrderByID(int orderId){
        SupplyOrder order = findSupplyOrderById(orderId);
        if(order==null)
            return null;
        return order.toString();
    }



    /**
     * create a supply order by supplier id if exist in supplier list in supplier manager
     * return the supplyorder object that created
     * if supplierid not exist order isnt createad and return value is null
     *
     */
    private SupplyOrder createSupplyOrder(int supplierID, SupplyOrderType supplyOrderType) {
        Supplier supplier = suppliersManager.getSupplierByID(supplierID);
        if (supplier == null) return null;
        SupplyOrder order = new SupplyOrder(supplierID, supplier.getSupplierName(),supplyOrderType); // מזהה נוצר אוטומטית במחלקת Order
        supplyOrderRepository.save(order); // שומר ל-DB
        return order;
    }

    private SupplyOrder findOrCreateSupplyOrder(int supId, SupplyOrderType type, SupplyOrderStatus status) {
        SupplyOrder order = supplyOrderRepository.findFirstBySupplierTypeStatus(supId, type, status);

        if (order != null) return order;

        Supplier supplier = suppliersManager.getSupplierByID(supId);
        if (supplier == null) return null;

        SupplyOrder newOrder = new SupplyOrder(
                supId,
                supplier.getSupplierName(),
                type
        );

        supplyOrderRepository.save(newOrder);
        return newOrder;
    }

    /**
     * add NewSupplyOrder to SupplyOrder List and create the order with help method :createSupplyOrder
     * return the integer number of supplyorderid that created
     * if supplierid not exist order isnt createad and return value is -1
     *
     */
    //function for manual order
    public int addNewSupplyOrder(int supplierID) {
        SupplyOrder order = createSupplyOrder(supplierID, SupplyOrderType.MANUAL);
        if(order == null) return -1;
        order.setOrderStatus(SupplyOrderStatus.Ordered);
        supplyOrderRepository.update(order);
        return order.getOrderID();
    }

    public double finalizeSupplyOrder(int SupplyOrderID,int branchID){
        SupplyOrder currentSupplyOrder = findSupplyOrderById(SupplyOrderID);
        addOrderToDelivery(branchID,currentSupplyOrder);
        return currentSupplyOrder.getTotalOrderPrice();
    }

    public boolean addProductToSupplyOrder(int orderID, int productId, int quantity){
        SupplyOrder currOrder = findSupplyOrderById(orderID);
        if (currOrder == null) return false;
        return addProductToSupplyOrderHelper(currOrder, productId,quantity);
    }
    /**
     * Adds a product to a supply order
     */
    public boolean addProductToSupplyOrderHelper(SupplyOrder SupplyOrder, int productId, int quantity) {
        Product product = productRepository.findById(productId).orElse(null);
        // product not exist in inventory
        if (product ==null) return false;

        // check that supplier supply this product
        Supplier s = suppliersManager.getSupplierByID(SupplyOrder.getSupplierID());
        if (!s.ExistInSupplierProducts(productId)) return false;//if supplier not supply this product - cant add to current order

        // Add the product to the supply order - the price given from supplier info
        OrderLine newLine = new OrderLine(productId, product.getProductName(),quantity, s.getBestFinalUnitPrice(productId,quantity));
        orderLineRepository.save(newLine,SupplyOrder.getOrderID());

        return true;
    }


    public List<String> getSupplyOrdersBySupplierId(int supplierId) {
        List<SupplyOrder> orders = supplyOrderRepository.findBySupplierId(supplierId);
        List<String> result = new ArrayList<>();

        for (SupplyOrder order : orders) {
            StringBuilder sb = new StringBuilder();
            sb.append("Order Number: ").append(order.getOrderID()).append("\n");
            sb.append("Supplier Name: ").append(order.getSupplierName()).append("\n");
            sb.append("Supplier ID: ").append(order.getSupplierID()).append("\n");
            sb.append("Creation Date: ").append(order.getOrderDate()).append("\n\n");

            sb.append("Order Lines:\n");
            for (OrderLine line : order.getLines()) {
                sb.append("- Product Name: ").append(line.getProductName())
                        .append(" | Product ID: ").append(line.getProductID())
                        .append(" | Unit Buy Price: ").append(String.format("%.2f₪", line.getUnitPrice()))
                        .append(" | Quantity: ").append(line.getQuantity())
                        .append("\n");
            }
            sb.append("-------------------------------------------------\n");
            result.add(sb.toString());
        }
        return result;
    }

    public List<String> SupplyOrdersByRange(LocalDate start,LocalDate end){
        List<SupplyOrder> orders = supplyOrderRepository.findByDateRange(start, end);
        List<String> result = new ArrayList<>();
        for (SupplyOrder supply : orders) {
            result.add(supply+ "\n -----------------------------------------------------------");
        }
    return result;
    }



    public List<String> getSupplyHistoryForProduct(int productID) {
        List<SupplyOrder> supplyOrders = supplyOrderRepository.findOrdersByProductId(productID);
        List<String> history = new ArrayList<>();

        for (SupplyOrder supply : supplyOrders) {
            for (OrderLine line : supply.getLines()) {
                if (line.getProductID() == productID) {
                    String record = String.format(
                            "Date: %s | Supplier ID : %s| Supplier Name: %s | Product: %s | Unit Price: %.2f₪",
                            supply.getOrderDate(),
                            supply.getSupplierID(),
                            supply.getSupplierName(),
                            line.getProductName(),
                            line.getUnitPrice()
                    );
                    history.add(record);
                }
            }
        }

        if (history.isEmpty()) {
            history.add("No supply history found for product ID: " + productID);
        }

        return history;
    }



    public List<String> getAllSuppliesAsString() {
        List<SupplyOrder> supplyOrders = supplyOrderRepository.findAll();
        List<String> result = new ArrayList<>();

        for (SupplyOrder supply : supplyOrders) {
            result.add(supply.toString() + "\n----------------------------");
        }
        return result;
    }

    //--------------------------------shortages------------------------------------//

    public boolean isProductInPendingShortageOrder(int productId) {
        List<SupplyOrder> pendingShortageOrders = supplyOrderRepository.findByStatusAndType(
                SupplyOrderStatus.Ordered, SupplyOrderType.SHORTAGE
        );

        for (SupplyOrder order : pendingShortageOrders) {

            if (orderLineRepository.existsByOrderIdAndProductId(order.getOrderID(), productId)) {
                return true;
            }
        }
        return false;
    }


    public Map<Integer, String> generateShortageOrders(int branchId) {
        // One order per supplier, shared by all of its missing products
        Map<Integer, SupplyOrder> ordersBySupplier = new LinkedHashMap<>();

        Map<Integer, Integer> shortages = inventoryManager.getShortages();

        for (Map.Entry<Integer, Integer> entry : shortages.entrySet()) {
            int productId = entry.getKey();
            int missing   = entry.getValue();

            if (isProductInPendingShortageOrder(productId)) {
                continue;
            }

            Product p = productRepository.findById(productId).orElse(null);

            int qty = salesManager.getAverageDailySalesLastMonth(productId) + missing;
            SupplierProductDiscount bestOpt = suppliersManager.findBestDiscount(p, qty);

            if (bestOpt == null) {continue;}

            int supId = bestOpt.getSupplierId();
            Supplier sup = suppliersManager.getSupplierByID(supId);

            double basePrice = sup.getBasePriceFor(productId);
            double unitCost = bestOpt.effectiveCost(basePrice, qty);
            //search or create supply order
            SupplyOrder order = ordersBySupplier.get(supId);
            if (order == null) {
                order = findOrCreateSupplyOrder(supId, SupplyOrderType.SHORTAGE, SupplyOrderStatus.Open);
                ordersBySupplier.put(supId, order);
            }
            int orderID = order.getOrderID();
            // An open order left by an interrupted run may already contain the product
            if (orderLineRepository.existsByOrderIdAndProductId(orderID, productId)) continue;

            OrderLine line = order.addAndReturnOrderLine(p,qty,unitCost);
            orderLineRepository.save(line,orderID);
        }

        Map<Integer, String> generatedOrders = new LinkedHashMap<>();
        for (SupplyOrder o : ordersBySupplier.values()) {
            o.setOrderStatus(SupplyOrderStatus.Ordered);
            supplyOrderRepository.update(o);//update status
            addOrderToDelivery(branchId, o);

            int orderID = o.getOrderID();
            String orderToString = o.toString();
            generatedOrders.put(orderID,orderToString);
        }
        return generatedOrders;
    }


    //--------------------------------periodic------------------------------------//
     private EnumMap<DayOfWeek, List<PeriodicOrder>> periodicByDay = new EnumMap<>(DayOfWeek.class); //periodic Orders by the day for order day before
    //private Map<Integer, PeriodicOrder> periodicById = new HashMap<>();

    public void addPeriodicOrder(PeriodicOrder p) {periodicOrderRepository.save(p);}

    public boolean periodicExist(int periodicId) {return periodicOrderRepository.findById(periodicId).isPresent();}


    public boolean prodExistInPeriodic(int periodicID, int productID) {
        return periodicOrderLineRepository.existsByPeriodicIdAndProductId(periodicID, productID);
    }
    public boolean canEditPeriodic(int periodicID){
        Optional<PeriodicOrder> p = periodicOrderRepository.findById(periodicID);
        if(p.isEmpty())
            return false;
        return p.get().getStatus().equals(SupplyOrderStatus.Open);
    }
    public boolean emptyPeriodicOrder(int periodicID){
        List<OrderLine> lines = periodicOrderLineRepository.findByOrderId(periodicID);
        if (lines == null || lines.isEmpty())
            return true;
        return false;
    }



    //return string of Order Details for periodicOrder
    public String showPeriodicOrderByID(int orderId) {
        Optional<PeriodicOrder> p = periodicOrderRepository.findById(orderId);


        return periodicOrderRepository.findById(orderId)
                .map(PeriodicOrder::toString)
                .orElse(null);
    }

    /**
     * create periodic Order with supplierID and dayOfWeek for supply day's to warehouse
     */
    public int createPeriodicOrder(int SupplierID, Set<DayOfWeek> daysOfWeek) {
        SupplyOrder nullTemplate = createSupplyOrder(SupplierID,SupplyOrderType.TEMPLATE);
        if (nullTemplate == null) return -1;

        Supplier supplier = suppliersManager.getSupplierByID(SupplierID);
        PeriodicOrder p = new PeriodicOrder(nullTemplate , daysOfWeek , supplier.gethasDeliveryService());
        addPeriodicOrder(p);
        return p.getPeriodicId();
    }

    public void openPeriodicOrderIfNotOrdered(){
        DayOfWeek today = LocalDate.now().getDayOfWeek();
        List<PeriodicOrder> todayOrders = periodicOrderRepository.findByDay(today);
        for (PeriodicOrder p : todayOrders) {
            if(p.getStatus() == SupplyOrderStatus.Close & !p.getLastOrderDate().isEqual(LocalDate.now())){
                p.updatePeriodicStatus(SupplyOrderStatus.Open);
                periodicOrderRepository.update(p);
            }
        }
    }
    public void closePeriodicOrdersForTomorrow(){
        DayOfWeek tomorrow = LocalDate.now().plusDays(1).getDayOfWeek();

        List<PeriodicOrder> tomorrowOrders = periodicOrderRepository.findByDay(tomorrow);

        for (PeriodicOrder p : tomorrowOrders) {
            p.updatePeriodicStatus(SupplyOrderStatus.Close);
            periodicOrderRepository.update(p);
        }
        openPeriodicOrderIfNotOrdered();
    }
    //update product quantity and best price to new quantity in exist periodic order by order id
    public boolean updateProductQuantityInPeriodic(int periodicId,int ProductID,int amount,int branchID){
        PeriodicOrder p = periodicOrderRepository.findById(periodicId).orElse(null);
        if (p == null || p.getStatus() != SupplyOrderStatus.Open) return false;
        SupplyOrder template = p.getTemplateOrder();
        OrderLine line= template.findOrderLineByProductID(ProductID);
        int oldAmount = line.getQuantity();
        template.updateProductQuantity(ProductID, amount);
        updateEstimatedWeightForProductChange(branchID,p.getSupplyDays(),oldAmount,amount,ProductID);
        periodicOrderLineRepository.updateQuantity(p.getPeriodicId(), ProductID, amount);
        updateProductCostInPeriodic(p,ProductID,amount);
        return true;
    }

    //update product cost from suppplier in exist periodic order by order id
    private void updateProductCostInPeriodic(PeriodicOrder periodic,int ProductID,int amount){
        Supplier s = suppliersManager.getSupplierByID(periodic.getTemplateOrder().getSupplierID());
        double newPrice = s.getBestFinalUnitPrice(ProductID, amount);
        periodic.updateProductPrice(ProductID, newPrice);
        periodicOrderLineRepository.updatePrice(periodic.getPeriodicId(), ProductID, newPrice);
    }


    //add to periodic order product - the periodic order class has template of supply order .
    public boolean addProductToPeriodic(int periodicId, int productId, int quantity,int branchID){
        PeriodicOrder p = periodicOrderRepository.findById(periodicId).orElse(null);
        if (p == null || p.getStatus() != SupplyOrderStatus.Open){
            return false;
        }

        // check if product already exist in order
        boolean alreadyExists = p.getTemplateOrder().getLines().stream()
                .anyMatch(line -> line.getProductID() == productId);

        if (alreadyExists) {
            return false;
        }

        return addProductToPeriodicOrderHelper(p,productId,quantity,branchID);
    }
    public boolean addProductToPeriodicOrderHelper(PeriodicOrder pOrder, int productId, int quantity,int branchID) {//id of template(supplyorder) and not periodic
        Product product = productRepository.findById(productId).orElse(null);
        // product not exist in inventory
        if (product ==null) return false;

        // check that supplier supply this product
        Supplier s = suppliersManager.getSupplierByID(pOrder.getTemplateOrder().getSupplierID());
        if (!s.ExistInSupplierProducts(productId)) return false;//if supplier not supply this product - cant add to current order

        // Add the product to the supply order - the price given from supplier info
        OrderLine newLine = new OrderLine(productId, product.getProductName(),quantity, s.getBestFinalUnitPrice(productId,quantity));
        pOrder.getTemplateOrder().addLine(newLine);
        updateEstimatedWeightForProductChange(branchID, pOrder.getSupplyDays(),0,quantity,productId);
        periodicOrderLineRepository.save(newLine,pOrder.getPeriodicId());
        return true;
    }

    //remove from periodic order product - the periodic order class has template of supply order .
    public boolean removeProductFromPeriodic(int periodicId, int productId,int branchID) {
        Optional<PeriodicOrder> optionalOrder = periodicOrderRepository.findById(periodicId);
        if (optionalOrder.isEmpty()) return false;

        PeriodicOrder periodicOrder = optionalOrder.get();
        if (periodicOrder.getStatus() != SupplyOrderStatus.Open)
            return false;
        int oldQuan = periodicOrder.getTemplateOrder().findOrderLineByProductID(productId).getQuantity();
        updateEstimatedWeightForProductChange(branchID,periodicOrder.getSupplyDays(),oldQuan,0,productId);
        return periodicOrderLineRepository.removeProductLine(periodicId, productId);
    }




    //Deletes the PeriodicOrder with the given ID from both lookup maps.
    public boolean deletePeriodicOrder(int periodicId,int branchID) {
        PeriodicOrder p = periodicOrderRepository.findById(periodicId).orElse(null);;
        if (p == null) {
            return false;
        }
        List<OrderLine> lines = p.getTemplateOrder().getLines();
        int productID,oldQuan;
        for(OrderLine line : lines){
            productID = line.getProductID();
            oldQuan = line.getQuantity();
            updateEstimatedWeightForProductChange(branchID,p.getSupplyDays(),oldQuan,0,productID);
        }
        periodicOrderRepository.delete(periodicId);
        return true;
    }

    public void updateEstimatedWeightForProductChange(int branchId,Set<DayOfWeek> supplydays, int oldAmount, int newAmount, int productId) {
        Product product = productRepository.findById(productId).orElseThrow(() ->
                new IllegalArgumentException("Product not found with ID: " + productId));

        double unitWeight = product.getWeight();
        double deltaWeight = (newAmount - oldAmount) * unitWeight;

        for (DayOfWeek day : supplydays) {
            EstimateWeeklyWeightDto dto = estimateWeeklyWeightRepository.findByBranchIdAndDay(branchId, day);
            if (dto != null) {
                dto.setTotalWeight(dto.getTotalWeight() + deltaWeight);
                estimateWeeklyWeightRepository.update(dto);
            }
        }
    }


    public Map<Integer,String> generatePeriodicOrders(int branchId){
        DayOfWeek today = LocalDate.now().getDayOfWeek();
        Map<Integer,String> result = new LinkedHashMap<>();

        List<PeriodicOrder> TodayOrders = periodicOrderRepository.findByDay(today);
        for (PeriodicOrder p : TodayOrders){
            if (p.getStatus() == SupplyOrderStatus.Close) {
                // 1) Copy the template
                SupplyOrder newOrder = new SupplyOrder(p.getTemplateOrder());
                // 2) Mark it ordered and register it
                newOrder.setOrderStatus(SupplyOrderStatus.Ordered);
                supplyOrderRepository.saveWithLines(newOrder);

                // 3) Update the periodic‐order itself
                p.updatePeriodicStatus(SupplyOrderStatus.Open);
                p.setLastDate(LocalDate.now());
                periodicOrderRepository.update(p);//update both lastdate&status
                addOrderToDelivery(branchId, newOrder);

            // 5) Put into the map: key = periodicId, value = the new order’s toString()
            result.put(p.getPeriodicId(), newOrder.toString());
             }
        }
        return result;
    }

    //----------------------------------------------------receive an order---------------------------------------------------------------//
    /**
     * Handles arrival of a supply order:
     *  – only an order that has arrived at the branch can be received
     *  – flips status to RECEIVED
     *  – for each OrderLine, creates `qty` Item instances with the given expiry
     *  – returns a Map from productID to List<newly created itemIDs>
     */


    @Transactional // the status change and the new items are saved together or not at all
    public Map<Integer, List<Integer>> receivedOrder(int orderId, List<LocalDate> expiryDates, int branchId) {
        SupplyOrder order = supplyOrderRepository.findById(orderId).orElse(null);
        if (order == null || order.getOrderStatus() != SupplyOrderStatus.Ordered || !isSupplyOrderArrived(branchId, orderId)) {
            return Collections.emptyMap();
        }

        List<OrderLine> lines = order.getLines();
        if (expiryDates.size() != lines.size()) {
            throw new IllegalArgumentException("Expected " + lines.size() + " expiry dates but got " + expiryDates.size());
        }

        order.setArrivalDate(LocalDate.now());
        order.setOrderStatus(SupplyOrderStatus.Received);
        if (!supplyOrderRepository.markAsReceived(order)) {
            return Collections.emptyMap();
        }

        Map<Integer, List<Integer>> createdMap = new LinkedHashMap<>();

        for (int i = 0; i < lines.size(); i++) {
            OrderLine line = lines.get(i);
            int productId = line.getProductID();
            Product product = productRepository.findById(productId).orElse(null);
            if (product == null) continue;

            LocalDate expiryDate = expiryDates.get(i);
            List<Integer> createdItemIds = new ArrayList<>();
            for (int j = 0; j < line.getQuantity(); j++) {
                Item item = new Item(product.getProductID(), LocationType.WAREHOUSE, line.getUnitPrice(), expiryDate);
                productRepository.addItemToProduct(item);
                //productRepository.update(product);
                createdItemIds.add(item.getItemID());
            }
            createdMap.put(productId, createdItemIds);
        }

        return createdMap;
    }


    public Set<DayOfWeek> getSupplyDaysForOrder(int supplierID) {
        return suppliersManager.getSupplyDaysBySupplierID(supplierID);
    }
    public boolean isSupplyOrderArrived(int branchId, int orderId) {
        DeliveryRequest req = deliveryRequestRepository.getSpecificDeliveryRequest(branchId, orderId);
        if (req == null) return false;
        return "ARRIVED".equalsIgnoreCase(req.getStatus());
    }


    public void addOrderToDelivery(int branchId, SupplyOrder order){
    Supplier supplier = suppliersManager.getSupplierByID(order.getSupplierID());

        DeliveryRequest deliveryRequest = new DeliveryRequest(branchId,order.getOrderID(),order.getSupplierID(),
                supplier.getSupplyDays(),
                supplier.getShipmentArea(),
                order.getOrderDate(),
                calculateTotalWeight(order),
                "WAIT",
                order.getOrderType()
                );
        if(!order.getOrderType().toString().equals("PERIODIC")){
            LocalDate date = getNextAvailableSupplyDate(supplier);
            deliveryRequest.setOrderDate(date);
        }
        deliveryRequestRepository.save(deliveryRequest);
    }

    private LocalDate getNextAvailableSupplyDate(Supplier supplier) {
        Set<DayOfWeek> supplyDays = supplier.getSupplyDays();  // לדוגמה: [MONDAY, THURSDAY]
        LocalDate today = LocalDate.now();
        DayOfWeek todayDay = today.getDayOfWeek();

        if (supplyDays.contains(todayDay)) {
            return today;
        }

        for (int i = 1; i <= 7; i++) {
            LocalDate next = today.plusDays(i);
            if (supplyDays.contains(next.getDayOfWeek())) {
                return next;
            }
        }
        return null;
    }




        private double calculateTotalWeight(SupplyOrder order) {
        double totalWeight = 0.0;

        for (OrderLine line : order.getLines()) {
            Optional<Product> productOpt = inventoryManager.getProductById(line.getProductID());
            if (productOpt.isEmpty()) {
                continue;
            }
            Product product = productOpt.get();
            totalWeight += product.getWeight() * line.getQuantity();

        }
        return totalWeight;
    }

}
