package DataLayer.dataAccess;

import DTO.OrderLineDto;
import java.util.List;

public interface SupplyOrderLineDao {
    void save(OrderLineDto dto);
    List<OrderLineDto> findByOrderId(int orderId);
    void deleteByOrderId(int orderId);
    boolean existsByOrderIdAndProductId(int orderId, int productId);
    void updateQuantity(int orderId, int productId, int quantity);
    void updatePrice(int orderId, int productId, double price);
}
