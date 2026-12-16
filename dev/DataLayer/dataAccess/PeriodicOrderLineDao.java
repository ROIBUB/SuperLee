package DataLayer.dataAccess;

import DTO.OrderLineDto;

import java.util.List;

public interface PeriodicOrderLineDao {

    void save(OrderLineDto dto);
    void update(OrderLineDto dto);
    List<OrderLineDto> findAll();
    List<OrderLineDto> findByOrderId(int orderId);
    boolean removeProductFromOrder(int orderId, int productId);
    void updateQuantity(int orderId, int productId, int quantity);
    void updatePrice(int orderId, int productId, double price);
    boolean existsByPeriodicIdAndProductId(int periodicID, int productID);
    }
