
/*package DomainLayer.inventory;

import java.time.LocalDate;

public record PriceHistory(
    double price,
    LocalDate startDate
){}

*/
package DomainLayer.inventoryDomain.inventory;

import java.time.LocalDate;

public record PriceHistory(
        int productId,
        double price,
        LocalDate startDate
) {}
