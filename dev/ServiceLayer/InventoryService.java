package ServiceLayer;

import DomainLayer.inventoryDomain.manager.CategoryManager;
import DomainLayer.inventoryDomain.manager.InventoryManager;

import java.util.List;

import DTO.CategoryDTO;
import org.springframework.stereotype.Service;

@Service
public class InventoryService {

    private final InventoryManager inventoryManager;
    private final CategoryManager categoryManager;

    public InventoryService(InventoryManager inventoryManager, CategoryManager categoryManager) {
        this.inventoryManager = inventoryManager;
        this.categoryManager = categoryManager;

    }

    public int createProduct(String name, String mainCat, String subCat, String subSubCat,
                              String mfr, double price, int MQ, double weight) {
        return inventoryManager.creatAndAddNewProduct(name, mfr, mainCat, MQ, price, subCat, subSubCat,weight);
    }
    public boolean productExists(int id){
        return inventoryManager.productExistByID(id);
    }

    public boolean tryRemoveProduct(int productId) {
        if (!inventoryManager.canDeleteProduct(productId)) { //check if the product exist and its quantity is greater than 0
            return false;
        }
        return true;
    }
    public void autoAdjustReorderThreshold(int productID, int extraUnits) {inventoryManager.autoAdjustMinQuantity(productID, extraUnits);}
    public List<CategoryDTO> getAllCategoryDTOs() {return categoryManager.getAllCategoryNames();}
    public boolean allCategoryExists(List<Integer> ids){
        return categoryManager.existAllcatid(ids);
    }
    public List<String> getPriceHistoryLines(int productId) {return inventoryManager.getPriceHistoryLines(productId);}
    public boolean reportDefectiveItem(int productId, int itemId, String defectType, String description) {return inventoryManager.reportDefectiveItem(productId, itemId, defectType, description);}
    public List<String> getFormattedProductSummaries() {
        return inventoryManager.getAllProductsAsStrings();
    }

    public String getProductDetails(int productId) {
        String details = inventoryManager.getProductDetailsString(productId);
        return (details != null) ? details : "Product not found.";
    }

    public boolean setReorderThreshold(int id,int newRt) {
        if (newRt < 0) {
            return false;
        }
        return inventoryManager.setProductReorderThreshold(id, newRt);
    }
    public boolean moveItemToStore(int itemID) {return inventoryManager.moveItemToStore(itemID);}
    public boolean updateBasePrice(int productID, double newPrice) {return inventoryManager.updateProductPrice(productID, newPrice);}

}