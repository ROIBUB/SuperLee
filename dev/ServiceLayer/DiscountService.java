package ServiceLayer;

import DomainLayer.inventoryDomain.manager.DiscountManager;
import DomainLayer.inventoryDomain.discount.DiscountTargetType;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class DiscountService {

    private final DiscountManager discountManager;

    public DiscountService( DiscountManager discountManager) {
        this.discountManager = discountManager;
    }

    /**
     * Returns all allowed discount target types as strings (PRODUCT, CATEGORY).
     */
    public List<String> getAllowedTargetTypes() {
        return Arrays.stream(DiscountTargetType.values())
                .map(Enum::name)
                .collect(Collectors.toList());
    }
    public boolean ValidTarget(int id,String rawTargetType){
        DiscountTargetType type= DiscountTargetType.valueOf(rawTargetType.trim().toUpperCase());
        return discountManager.existTarget(id,type);
    }

    public boolean addDiscount(LocalDate start, LocalDate end, int percentage, int targetid, String rawTargetType) {
        // 1. Convert string to enums
        DiscountTargetType targetType;
        targetType = DiscountTargetType.valueOf(rawTargetType.trim().toUpperCase());

        // 5. Validate overlapping discounts
        if (discountManager.hasOverlappingDiscount(start, end, targetid, targetType)) return false;

        // 6. Create and save
        discountManager.createAndAddDiscount(start, end, percentage, targetid, targetType);
        return true;
    }


    public void applyDailyDiscountLogic(LocalDate today) {
        // Apply all starting discounts
        discountManager.updatePricesForNewDiscounts(today);
        // Restore base prices for expired discounts
        discountManager.restoreBasePricesForExpiredDiscounts(today);
        // Finally, remove expired discounts from the list
        discountManager.removeExpiredDiscounts(today);
    }

    public List<String> getActiveDiscountDescriptions() {
        return discountManager.getActiveDiscountDescriptions();
    }
}
