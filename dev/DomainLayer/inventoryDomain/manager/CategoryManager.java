package DomainLayer.inventoryDomain.manager;


import DomainLayer.inventoryDomain.inventory.Category;
import DomainLayer.inventoryDomain.inventory.CategoryType;
import DomainLayer.inventoryDomain.inventory.Product;
import DomainLayer.repository.inventoryRepo.CategoryRepository;
import DomainLayer.repository.inventoryRepo.ProductRepository;
import DTO.CategoryDTO;

import org.springframework.stereotype.Component;

import java.util.*;


@Component
public class CategoryManager {
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;


    public CategoryManager(CategoryRepository repository, ProductRepository productRepository) {
        this.categoryRepository = repository;
        this.productRepository  = productRepository;

    }



    public int AddProductToCategory(String mainName, String subName, String subSubName, Product product) {
        // Ensure main category exists
        Category mainCat = categoryRepository.findOrCreate(mainName, CategoryType.MAIN, null);
        // Ensure subcategory exists under main
        Category subCat = categoryRepository.findOrCreate(subName, CategoryType.SUB, mainCat);
        // Ensure sub-subcategory exists under sub
        Category subSubCat = categoryRepository.findOrCreate(subSubName, CategoryType.SUB_SUB, subCat);

        product.setCategoryId(subSubCat.getId());
        productRepository.save(product);
        return product.getProductID();
    }

    /**
     * Deletes a product from the specified category hierarchy levels.
     * If the product existed under that leaf category, removes it from the DB
     * and then reloads the in‐memory category tree.
     *
     * @param mainCat    the main/root category name
     * @param subCat     the subcategory name
     * @param subSubCat  the leaf (sub-sub) category name
     * @param product    the product entity to remove
     * @return true if the product was found under that leaf and deleted; false otherwise
     */
    public boolean deleteProductFromCategoryHierarchy(String mainCat,
                                                      String subCat,
                                                      String subSubCat,
                                                      Product product) {
        // 1. Locate the leaf category object
        Category main = categoryRepository.ifMainCategoryExists(mainCat);
        if (main == null) return false;

        Category sub = main.getChildren().stream()
                .filter(c -> c.getName().equalsIgnoreCase(subCat))
                .findFirst()
                .orElse(null);
        if (sub == null) return false;

        Category leaf = sub.getChildren().stream()
                .filter(c -> c.getName().equalsIgnoreCase(subSubCat))
                .findFirst()
                .orElse(null);
        if (leaf == null) return false;

        // 2. Delete the product row from the DB
        productRepository.delete(product.getProductID());

        // 3. Reload entire category tree cache so that
        //    the product is removed from any in-memory lists
        categoryRepository.reloadTree();

        return true;
    }
    public List<CategoryDTO> getAllCategoryNames(){
         return categoryRepository.getAllCategoryDTO();
    }
    public boolean existAllcatid(List<Integer> categoryids){
        for (Integer id:categoryids){
            if(categoryRepository.findDtoByCategoryId(id)== null)
                return false;
        }
        return true;
    }
    public boolean existCategoryid(int id){
        Category cat = categoryRepository.findByCategoryId(id);
        if(cat == null)
            return false;
        return true;
    }
}
