package DomainLayer.inventoryDomain.manager;

import org.springframework.transaction.annotation.Transactional;
import DomainLayer.inventoryDomain.discount.Discount;
import DomainLayer.inventoryDomain.discount.DiscountTargetType;
import DomainLayer.inventoryDomain.inventory.Category;
import DomainLayer.repository.inventoryRepo.CategoryRepository;
import DomainLayer.repository.inventoryRepo.DiscountRepository;
import DomainLayer.repository.inventoryRepo.ProductRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages creation, activation, expiration, and querying of discounts
 * within the inventory system.
 * Uses eager-loading for activation and expiration checks on given dates.
 */
@Component
@Transactional(rollbackFor = Exception.class)
public class DiscountManager {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final DiscountRepository discountRepository;
    private final CategoryManager categoryManager;


    public DiscountManager(DiscountRepository discountRepository, ProductRepository productRepository, CategoryRepository categoryRepository, CategoryManager categoryManager) {
        this.discountRepository = discountRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.categoryManager = categoryManager;
    }


    public void createAndAddDiscount(LocalDate start, LocalDate end, int pct, int targetName, DiscountTargetType targetType) {
        Discount newDiscount = new Discount(start, end, pct, targetName, targetType);
        discountRepository.save(newDiscount);
    }


    public void removeExpiredDiscounts(LocalDate date) {
        List<Discount> all = discountRepository.findAll();
        all.stream()
                .filter(d -> date.isAfter(d.getEndDate()))
                .forEach(d -> discountRepository.delete(d.getDiscountId()));
    }


    /**
     * Activate any discounts starting on the given date.
     * Applies the discount to product or category prices exactly once.
     */


    public void updatePricesForNewDiscounts(LocalDate today) {
        for (Discount d : discountRepository.findAll()) {
            // Start every discount that is valid today and was not activated yet, also one whose first day was missed
            if (d.getStartDate().isAfter(today) || d.getEndDate().isBefore(today)) {continue;}
            if (d.isActivated()) {continue;}
            // Mark as activated and apply discount
            d.setActivated();
            discountRepository.updateDiscount(d);

            if (d.getTargetType() == DiscountTargetType.PRODUCT) {
                productRepository.applyDiscountToProduct(d.getTargetId(), d, today);
            } else {  // CATEGORY
                categoryRepository.applyDiscountToCategory(d.getTargetId(), d, today);
            }
        }
    }

    //for product that the discount over
    public void restoreBasePricesForExpiredDiscounts(LocalDate today) {
        for (Discount discount : discountRepository.findAll()) {
            if (discount.getEndDate().isBefore(today)) {
                if (discount.getTargetType() == DiscountTargetType.PRODUCT) {
                    productRepository.recalculatePriceForProduct(discount.getTargetId(), today);
                } else {
                    categoryRepository.recalculatePriceForCategory(discount.getTargetId(), today);
                }
            }
        }
    }


    /**
     * Checks if a discount with the given parameters would overlap an existing one
     */
    public boolean hasOverlappingDiscount(LocalDate start, LocalDate end, int targetID, DiscountTargetType targetType
    ) {
        return discountRepository.findAll().stream()
                .filter(d -> d.getTargetType() == targetType)
                .filter(d -> d.getTargetId() == targetID)
                .anyMatch(d ->
                        !(end.isBefore(d.getStartDate()) || start.isAfter(d.getEndDate()))
                );
    }

    /**
     * Returns list of discounts currently activated.
     */
    public List<Discount> findActive() {
        return discountRepository.findAll().stream()
                .filter(Discount::isActivated)
                .collect(Collectors.toList());
    }


    /**
     * Returns descriptions of discounts that are currently activated.
     */
    public List<String> getActiveDiscountDescriptions() {
        return findActive().stream()
                .map(d -> String.format(
                        "%d%% off on %s %s: valid until %s",
                        d.getPercentage(), d.getTargetType(), d.getTargetId(), d.getEndDate()
                ))
                .collect(Collectors.toList());
    }


    public List<Integer> getleafIDCategoryExist(int id) {
        Category cat = categoryRepository.findByCategoryId(id);
        List<Integer> matches = categoryRepository.getCategoryLeafIDS(cat);
        return matches;
    }

    public boolean existTarget(int id, DiscountTargetType type ){
        if (type == DiscountTargetType.PRODUCT)
            return productRepository.findById(id).isPresent();
        else
            return categoryManager.existCategoryid(id);
    }

}
