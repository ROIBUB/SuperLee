package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.PeriodicOrderLineDao;
import DomainLayer.inventoryDomain.orders.OrderLine;

import DTO.OrderLineDto;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.stream.Collectors;

@Repository
public class PeriodicOrderLineRepository {

    private final PeriodicOrderLineDao dao;

    public PeriodicOrderLineRepository(PeriodicOrderLineDao dao) {
        this.dao = dao;
    }

    //id של הפריודיק
    public void save(OrderLine line, int orderId) {
        dao.save(toDto(line, orderId));
    }

    public List<OrderLine> findByOrderId(int Id) {
        return dao.findByOrderId(Id)
                .stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }

    public boolean removeProductLine(int OrderId,int productId) {
        return dao.removeProductFromOrder(OrderId,productId);
    }

    public boolean existsByPeriodicIdAndProductId(int periodicID, int productID) {
        return dao.existsByPeriodicIdAndProductId(periodicID, productID);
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

