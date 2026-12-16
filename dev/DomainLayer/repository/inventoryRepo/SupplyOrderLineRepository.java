package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.SupplyOrderLineDao;
import DTO.OrderLineDto;
import DomainLayer.inventoryDomain.orders.OrderLine;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class SupplyOrderLineRepository{
    private final SupplyOrderLineDao dao;

    public SupplyOrderLineRepository(SupplyOrderLineDao dao) {
        this.dao = dao;
    }

    public void save(OrderLine line, int orderId) {
        OrderLineDto dto = toDto(line, orderId);
        dao.save(dto);
    }

    public List<OrderLine> findByOrderId(int orderId) {
        return dao.findByOrderId(orderId)
                .stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }

    public void deleteByOrderId(int orderId) {
        dao.deleteByOrderId(orderId);
    }

    public boolean existsByOrderIdAndProductId(int orderId, int productId) {
        return dao.existsByOrderIdAndProductId(orderId, productId);
    }

    public void updateQuantity(int orderId, int productId, int quantity) {
        dao.updateQuantity(orderId, productId, quantity);
    }



    public void updatePrice(int orderId, int productId, double price) {
        dao.updatePrice(orderId, productId, price);
    }

    public OrderLineDto toDto(OrderLine line, int orderId) {
        return new OrderLineDto(
                orderId,
                line.getProductID(),
                line.getProductName(),
                line.getQuantity(),
                line.getUnitPrice()
        );
    }

    public OrderLine fromDto(OrderLineDto dto) {
        return new OrderLine(
                dto.getProductId(),
                dto.getProductName(),
                dto.getQuantity(),
                dto.getUnitPrice()
        );
    }
}
