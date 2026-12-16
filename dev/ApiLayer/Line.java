package ApiLayer;

import DomainLayer.BusinessException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A product with a quantity, as part of an order or a sale. */
public record Line(@NotNull Integer productId, @NotNull @Min(1) @Max(10000) Integer quantity) {
    static Map<Integer, Integer> byProduct(List<Line> lines) {
        Map<Integer, Integer> quantities = new LinkedHashMap<>();
        for (Line line : lines) {
            if (quantities.put(line.productId(), line.quantity()) != null) {
                throw BusinessException.rule("Every product can appear only once");
            }
        }
        return quantities;
    }
}
