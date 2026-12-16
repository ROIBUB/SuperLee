package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.CategoryDao;
import DomainLayer.inventoryDomain.discount.Discount;
import DomainLayer.inventoryDomain.inventory.PriceHistory;
import DomainLayer.inventoryDomain.inventory.Product;
import DTO.CategoryDTO;

import DomainLayer.inventoryDomain.inventory.Category;
import DomainLayer.inventoryDomain.inventory.CategoryType;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.*;


@Repository
public class CategoryRepository {
    private final CategoryDao categoryDao;
    private final ProductRepository productRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private Map<Integer, Category> CategoryTree;


    public CategoryRepository(CategoryDao categoryDao, ProductRepository productRepository , PriceHistoryRepository priceHistoryRepository) {
        this.categoryDao = categoryDao;
        this.productRepository = productRepository;
        this.priceHistoryRepository = priceHistoryRepository;
        this.CategoryTree = new HashMap<>();
        reloadTree();
    }
    public CategoryDTO findDtoByCategoryId(int id) {
        Optional<CategoryDTO> dtoOpt = categoryDao.findById(id);
        if (dtoOpt.isEmpty()) {
            // No record in the table with this ID
            return null;
        }
        CategoryDTO dto = dtoOpt.get();
        return dto;

    }

    /** Reloads all categories into cache */
    public void reloadTree() {

        // Retrieve all CategoryDTOs from the database
        List<CategoryDTO> allDtos = categoryDao.findAll();

        // 1. Build a map of Category entities keyed by their ID
        Map<Integer, Category> allCategories = new HashMap<>(allDtos.size());
        for (CategoryDTO dto : allDtos) {
            Category c = fromDto(dto);         // Convert each DTO to a Category entity
            allCategories.put(c.getId(), c);  // Store the entity in the map using its ID as the key

        }

        // 2. Reconstruct the in-memory tree of root categories
        CategoryTree.clear();
        for (Category c : allCategories.values()) {
            Integer pid = c.getParentId();
            if (pid == null || pid == 0 ) {
                // If parentId is null or zero, treat this category as a root
                CategoryTree.put(c.getId(), c);
            } else {
                // Otherwise, find the parent in the map and add this as a child
                Category parent = allCategories.get(pid);
                if (parent != null) {
                    parent.addChild(c);
                }
            }
        }
    }

    public void save(Category category){
        CategoryDTO dto = toDto(category);
        categoryDao.save(dto);
        category.setId(dto.getCategoryId());
    }


    /** Builds hierarchical category tree */
    public List<Category> getTree() {
        return new ArrayList<>(CategoryTree.values());
    }


    public List<CategoryDTO> getAllCategoryDTO() {
        return categoryDao.findAll();
    }


    /**
     * Finds a Category by its ID (either in the in-memory tree or via the database) and returns it.
     * 1. Retrieves the DTO from the database (if it exists) using categoryDao.findById().
     * 2. If the DTO exists, searches the in-memory tree with findInTreeById(id).
     * 3. Returns the Category object or null if not found.
     */
    public Category findByCategoryId(int id){
       CategoryDTO dto = findDtoByCategoryId(id);
       if (dto != null){
           Category cat =findInTreeByDto(dto);
           return cat;
       }
       return null;
    }

    private Category findInTreeByDto(CategoryDTO dto){
        int CategoryID = dto.getCategoryId();
        int parentID = dto.getParentId();
        if(dto.getCategoryType().equals(CategoryType.MAIN.toString())) {
            return CategoryTree.get(CategoryID);
        }
        else if(dto.getCategoryType().equals(CategoryType.SUB.toString())){
            Category parent = CategoryTree.get(parentID);
            if (parent != null){
                return parent.findChild(CategoryID);
            }
        }
        //sub sub type
        else{
            CategoryDTO parentDTO = findDtoByCategoryId(parentID);
            Category MainParent = CategoryTree.get(parentDTO.getParentId());
            Category SubParent = MainParent.findChild(parentID);
            return SubParent.findChild(CategoryID);
        }
        return null;
    }


    public Category createCategory (String name, CategoryType type,Category parent){
        Category newCat;
        if (parent == null) {
            newCat = new Category(name, type, null);
        }else {
            newCat = new Category(name,type,parent.getId());
        }
        save(newCat);
        if (type.equals(CategoryType.MAIN))
            CategoryTree.put(newCat.getId(),newCat);
        else {
            parent.addChild(newCat);
        }
        return newCat;
    }


    public Category findOrCreate(String name, CategoryType type, Category parent) {
        Optional<CategoryDTO> existingDto;
        if (parent == null) {
            // מחפש ב־DAO לפי name, type, parentId=null
            existingDto = categoryDao.findByNameAndTypeAndParent(
                    name,
                    type.toString(),
                    null
            );
        } else {
            Integer pid = parent.getId();
            existingDto = categoryDao.findByNameAndTypeAndParent(
                    name,
                    type.toString(),
                    pid
            );
        }

        if (!existingDto.isPresent ()) {
                return createCategory(name,type,parent);
        }
        CategoryDTO dto = existingDto.get();
        return findInTreeByDto(dto);
    }


    public List<Category> getLeafChilds(Category category){
        List<Category> leafChilds = new ArrayList<>();
        if (category.getCategoryType().equals(CategoryType.SUB_SUB)){
            leafChilds.add(category);
        }
        else if(category.getCategoryType().equals(CategoryType.SUB)){
            leafChilds = category.getChildren();
        }
        else {
            List<Category> directChilds =  category.getChildren();
            for (Category cat : directChilds){
                leafChilds.addAll(cat.getChildren());
            }
        }
        return leafChilds;
    }
    public List<Integer> getCategoryLeafIDS(Category category){
        List<Category> categories = getLeafChilds(category);
        List<Integer> ids = new ArrayList<>();
        for (Category cat : categories)
            ids.add(cat.getId());
        return ids;
    }

    public List<Integer> getCategoryLeafIDByID(int id){
        Category cat = findByCategoryId(id);
        if (cat != null){
            return getCategoryLeafIDS(cat);
        }
        return null;
    }

    /** Checks if a main (root) category exists by name */
    public Category ifMainCategoryExists(String mainCatName) {
        return getTree().stream()
                .filter(c -> c.getName().equalsIgnoreCase(mainCatName))
                .findFirst()
                .orElse(null);
    }


    public void applyDiscountToCategory(int categoryid, Discount discount, LocalDate date) {
        Category cat = findByCategoryId(categoryid);
        List<Integer> categoryIds = getCategoryLeafIDS(cat);
        for (int categoryId : categoryIds) {
            List<Product> product = productRepository.findByCategoryleafs(categoryId);
            for (Product p : product) {
                double discountedPrice = discount.applyDiscount(p.getCurrentPrice());
                priceHistoryRepository.save(new PriceHistory(p.getProductID(), discountedPrice, date));
            }
        }
    }
    public void recalculatePriceForCategory(int categoryid, LocalDate date) {
        Category cat = findByCategoryId(categoryid);
        if (cat == null) return;
        List<Integer> categoryIds = getCategoryLeafIDS(cat);
        for (int categoryId : categoryIds) {
            List<Product> products = productRepository.findByCategoryleafs(categoryId);
            for (Product p : products) {
                productRepository.recalculatePriceForProduct(p.getProductID(), date);
            }
        }
    }


    // Conversion methods
    public CategoryDTO toDto(Category c) {
        return new CategoryDTO(
                c.getId(),
                c.getName(),
                c.getCategoryType().name(),
                c.getParentId()
        );
    }

    public static Category fromDto(CategoryDTO dto) {
        Category entity = new Category(
                dto.getCategoryId(),
                dto.getName(),
                CategoryType.valueOf(dto.getCategoryType()),
                dto.getParentId()
        );

        return entity;
    }




}
