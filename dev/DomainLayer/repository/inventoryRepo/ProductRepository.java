package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.ProductDao;

import DomainLayer.inventoryDomain.discount.Discount;
import DomainLayer.inventoryDomain.discount.DiscountTargetType;
import DomainLayer.inventoryDomain.inventory.Item;
import DomainLayer.inventoryDomain.inventory.PriceHistory;
import DomainLayer.inventoryDomain.inventory.Product;
import DTO.ProductDto;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class ProductRepository {
    private final ProductDao productDao;
    private final PriceHistoryRepository priceHistoryRepository;
    private final DiscountRepository discountRepository;
    private final CategoryRepository categoryRepository;
    private final ItemRepository itemRepository;

    public ProductRepository(ProductDao productDao, PriceHistoryRepository priceHistoryRepository,
                             DiscountRepository discountRepository, @Lazy CategoryRepository categoryRepository, ItemRepository itemRepository) {
        this.productDao = productDao;
        this.priceHistoryRepository = priceHistoryRepository;
        this.discountRepository = discountRepository;
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
    }

    public List<Product> findAll() {
        List<ProductDto> dtos = productDao.findAll();
        return dtos.stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }

    public Optional<Product> findById(int id) {
        Optional<ProductDto> dtoOpt = productDao.findById(id);
        if (dtoOpt.isEmpty()) {
            return Optional.empty();
        }

        try {
            Product p = fromDto(dtoOpt.get());

            List<PriceHistory> history = priceHistoryRepository.findByProductId(id);
            p.setPriceHistory(history);
            return Optional.of(p);
        } catch (NumberFormatException e) {
            return Optional.empty(); // אחד השדות המספריים ב-DTO לא חוקי
        }
    }


    public Optional<Product> findByName(String name) {
        return productDao.findByName(name)
                .map(this::fromDto);
    }


    public String getProductNameById(int productId) {
        return productDao.findById(productId)
                .map(ProductDto::getProductName)
                .orElse(null);
    }


    public void delete(int id) {
        productDao.delete(id);
    }

    public void update(Product product) {
        productDao.update(toDto(product));
    }

    /** Holds the product until the transaction ends, so its stock counters are changed one at a time. */
    public void lock(int productId) {
        productDao.lock(productId);
    }

    public void save(Product product) {
        ProductDto dto = toDto(product);
        productDao.save(dto);
        product.setProductID(dto.getProductId());
        PriceHistory firstPrice = new PriceHistory(product.getProductID(),product.getBasePrice(),LocalDate.now());
        priceHistoryRepository.save(firstPrice);
    }

    public List<Product> findByCategoryleafs(int categoryID){
        List<ProductDto> dtos = productDao.findByleafCategoryID(categoryID);
        return dtos.stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }

    public void applyDiscountToProduct(int productID, Discount discount, LocalDate date) {
        Optional<ProductDto> dtoOpt = productDao.findById(productID);
        if (dtoOpt.isEmpty())
            return; // אין מוצר
        ProductDto dto = dtoOpt.get();
        double originalPrice = dto.getBasePrice();
        double discountedPrice = discount.applyDiscount(originalPrice);
        priceHistoryRepository.save(new PriceHistory(productID, discountedPrice, date));

    }


    public void recalculatePriceForProduct(int productID, LocalDate date) {
        Optional<Product> optProduct  = findById(productID);
        if (optProduct .isEmpty()) return;
        Product product = optProduct.get();

        double basePrice = product.getBasePrice();
        double newPrice = basePrice;

        List<Discount> active = discountRepository.findActive();

        for (Discount d : active) {
            if (d.getEndDate().isBefore(date)) continue; // expired, but not removed yet
            if (d.getTargetType() == DiscountTargetType.CATEGORY ) {
                List<Integer> leafs = categoryRepository.getCategoryLeafIDByID(d.getTargetId());
                for (int id : leafs) {
                    if (product.getCategoryId() == id)
                        newPrice = d.applyDiscount(newPrice);
                }
            }
            else if (d.getTargetId() == productID) {
                newPrice = d.applyDiscount(newPrice);
            }
        }


        double lastRecorded = product.getCurrentPrice();
        if (Double.compare(newPrice, lastRecorded) != 0) {
            priceHistoryRepository.save(new PriceHistory(product.getProductID(), newPrice, date));
        }
    }

    public List<Product> findProductsToOrder() {
        return productDao.findAll().stream()
                .map(this::fromDto)
                .filter(Product::isMinQuantity)
                .collect(Collectors.toList());
    }

    public boolean addItemToProduct(Item item) {
        lock(item.getProductID());
        itemRepository.save(item);

        Product product = findById(item.getProductID()).orElse(null);
        if (product == null) return false;

        product.addItemToProduct(item);

        update(product);

        return true;
    }

    public boolean removeItemFromProduct(int itemID) {
        Item item = itemRepository.findById(itemID).orElse(null);
        if (item == null) return false;
        lock(item.getProductID());
        Product product = findById(item.getProductID()).orElse(null);
        if (product == null) return false;

        Item removed = product.removeItemFromProduct(itemID);
        if (removed == null) return false;
        update(product);

        itemRepository.delete(itemID);

        return true;
    }


    private ProductDto toDto(Product product) {
        return new ProductDto(
                product.getProductID(),
                product.getProductName(),
                product.getManufacturer(),
                product.getMainCategory(),
                product.getSubCategory(),
                product.getSub_subCategoryCategory(),
                product.getCategoryId(),
                product.getMinQuantity(),
                product.getBasePrice(),
                product.getQuantityInStore(),
                product.getQuantityInWarehouse(),
                product.getWeight()

        );
    }

    public Product fromDto(ProductDto dto) {
        Product product = new Product(
                dto.getProductName(),
                dto.getManufacturer(),
                dto.getMainCategory(),
                dto.getSubCategory(),
                dto.getSubSubCategory(),
                dto.getMinQuantity(),
                dto.getBasePrice(),
                dto.getWeight()
        );
        product.setProductID(dto.getProductId());
        product.setCategoryId(dto.getCategoryId());
        product.setQuantityInStore(dto.getQuantityInStore());
        product.setQuantityInWarehouse(dto.getQuantityInWarehouse());

        List<PriceHistory> history = priceHistoryRepository.findByProductId(dto.getProductId());
        product.setPriceHistory(history);

        List<Item> items = itemRepository.findByProductId(dto.getProductId());
        product.setItems(items);

        return product;
    }

}
