package DomainLayer.inventoryDomain.inventory;

import java.time.LocalDate;

import java.util.*;

public class Product {
    private int productID;
    private String productName;
    private String manufacturer;
    private String mainCategory;
    private String subCategory;
    private String sub_subCategory;
    private int categoryId;
    private int minQuantity;
    private double basePrice;
    private int quantityInStore;
    private int quantityInWarehouse;
    private double weight;

    private List<Item> items;
    private List<PriceHistory> priceHistory = new ArrayList<>();

    public Product(String productName, String manufacturer, String mainCategory, String subCat, String sub_subCat,int minQuantity,double basePrice,double weight){
        this.productName = productName;
        this.manufacturer = manufacturer;
        this.minQuantity = minQuantity;
        this.basePrice = basePrice;
        this.mainCategory = mainCategory;
        this.subCategory = subCat;
        this.sub_subCategory = sub_subCat;
        //this.categoryId = Integer.parseInt(null);
        this.quantityInStore=0;
        this.quantityInWarehouse=0;
        this.weight = weight;
        this.items = new ArrayList<>();
        this.priceHistory = new ArrayList<>();
    }

    //setters and getters
    public String getProductName(){
        return productName;
    }
    public int getProductID(){
        return productID;
    }
    public String getManufacturer(){
        return manufacturer;
    }
    public String getMainCategory(){
        return mainCategory;
    }
    public String getSubCategory(){
        return subCategory;
    }
    public String getSub_subCategoryCategory(){
        return sub_subCategory;
    }
    public int getMinQuantity(){
        return minQuantity;
    }
    public double getBasePrice(){
        return basePrice;
    }
    public int getQuantityInStore(){
        return quantityInStore;
    }
    public int getQuantityInWarehouse(){
        return quantityInWarehouse;
    }
    public List<Item> getItems(){
        return items;
    }
    public List<PriceHistory> getPriceHistory(){
        return priceHistory;
    }
    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }
    public void setItems(List<Item> items)
    {this.items.clear();
        this.items.addAll(items);
    }
    public void setProductID(int id) {this.productID = id;}
    public void setPriceHistory(List<PriceHistory> priceHistoryList) {this.priceHistory = priceHistoryList;}
    public void setMinQuantity(int minQuantity){
        this.minQuantity = minQuantity;
    }

    public void setQuantityInStore(int num){
        if(num>=0) this.quantityInStore = num;
    }
    public void setQuantityInWarehouse(int num){
        if(num>=0) this.quantityInWarehouse = num;
    }

    public boolean isInCategory(String category){
        return this.mainCategory.equals(category);
    }
    public double getWeight(){return weight;}


    @Override
    public String toString(){
        StringBuilder sb = new StringBuilder();
        sb.append("Product Information\n");
        sb.append("ID: ").append(productID).append("\n");
        sb.append("Name: ").append(productName).append("\n");
        sb.append("Manufacturer: ").append(manufacturer).append("\n");
        sb.append("Base Price: ₪").append(basePrice).append("\n");
        sb.append("Quantity in Store: ").append(quantityInStore).append("\n");
        sb.append("Quantity in Warehouse: ").append(quantityInWarehouse).append("\n");
        sb.append("Total Quantity: ").append(getTotalQuantity()).append("\n");
        sb.append("Main Category: ").append(mainCategory).append("\n");
        sb.append("Sub Category: ").append(subCategory).append("\n");
        sb.append("Sub sub Category: ").append(sub_subCategory).append("\n");
        sb.append("Min Quantity to alert: ").append(minQuantity).append("\n");
        return sb.toString();
    }

    //inventory function
    public void addToQuantityInStore(int newQuantity){
        setQuantityInStore(quantityInStore + newQuantity);
    }
    public void removeFromQuantityInWarehouse(int Quantity){
        setQuantityInWarehouse(quantityInWarehouse -Quantity);
    }

    public void MoveItemFromWarehouseToStore(){
        addToQuantityInStore(1);
        removeFromQuantityInWarehouse(1);
    }

    //return the total quantity of product in the store and warehouse
    public int getTotalQuantity(){
        return quantityInWarehouse+quantityInStore;
    }
    public boolean isMinQuantity(){
        return getTotalQuantity() <= minQuantity;
    }

    public double getCurrentPrice() {
        if (priceHistory.isEmpty()) {
            return basePrice; // If no price history exists, return the base price
        }
        // The list is sorted by date. A price that starts later is not the current one yet.
        LocalDate today = LocalDate.now();
        for (int i = priceHistory.size() - 1; i >= 0; i--) {
            if (!priceHistory.get(i).startDate().isAfter(today)) return priceHistory.get(i).price();
        }
        return basePrice;
    }

    //remove item from product list
    public Item removeItemFromProduct(int itemID) {
        Iterator<Item> iterator = items.iterator();
        while (iterator.hasNext()) {
            Item item = iterator.next();
            if (item.getItemID() == itemID) {
                if (item.getLocation() == LocationType.WAREHOUSE) {
                    quantityInWarehouse--;
                } else if (item.getLocation() == LocationType.STORE) {
                    quantityInStore--;
                }
                iterator.remove();// remove from product's list items
                return item;       // return the item that removed from list
            }
        }
        return null; // if not exist this itemid in list
    }

    //add new item to warehouse / Store
    public void addItemToProduct(Item item) {
        items.add(item);
        // update product quantity with this item
        if (item.getLocation() == LocationType.WAREHOUSE) {
            quantityInWarehouse++;
        } else if (item.getLocation() == LocationType.STORE) {
            quantityInStore++;
        }
    }

    public void setBasePrice(double basePrice) {
        if (basePrice >= 0) {
            this.basePrice = basePrice;
        }
    }

    public void addPriceEntry(PriceHistory entry) {
        this.priceHistory.add(entry);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product)) return false;
        Product other = (Product) o;
        return Objects.equals(this.productID, other.productID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productID);
    }
}