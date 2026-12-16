package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.SupplyOrderDao;
import DTO.OrderLineDto;
import DTO.SupplyOrderDto;
import DomainLayer.inventoryDomain.orders.OrderLine;
import DomainLayer.inventoryDomain.orders.SupplyOrder;
import DomainLayer.inventoryDomain.orders.SupplyOrderStatus;
import DomainLayer.inventoryDomain.orders.SupplyOrderType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class SupplyOrderRepository {
    private final SupplyOrderDao dao;
    private final SupplyOrderLineRepository orderLineRepository;

    public SupplyOrderRepository(SupplyOrderDao dao, SupplyOrderLineRepository orderLineRepository) {
        this.dao = dao;
        this.orderLineRepository = orderLineRepository;
    }

    public void save(SupplyOrder order) {
        SupplyOrderDto dto = toDto(order);
        dao.save(dto);
        order.setOrderID(dto.getOrderID());
        for (OrderLine line : order.getLines()) {
            orderLineRepository.save(line, order.getOrderID());
        }
    }

    // SupplyOrderRepository.java

    public Optional<SupplyOrder> findById(int id) {
        return dao.find(id)
                .map(this::fromDto);
    }

    public List<SupplyOrder> findAll() {
        return dao.findAll().stream().map(this::fromDto).collect(Collectors.toList());
    }


    public void saveWithLines(SupplyOrder order) {
        save(order);
    }

    public void delete(int orderId) {
        dao.delete(orderId);
    }

    public void update(SupplyOrder order) {
        dao.updateStatus(order.getOrderID(), order.getOrderStatus().name());
    }

    public void updateStatusAndArrivalDate(SupplyOrder order) {
        dao.updateStatus(order.getOrderID(), order.getOrderStatus().name());
        dao.updateArrivalDate(order.getOrderID(), order.getArrivalDate());
    }

    public List<SupplyOrder> findOrdersByProductId(int productId) {
        return dao.findOrdersByProductId(productId).stream().map(this::fromDto).collect(Collectors.toList());
    }

    public List<SupplyOrder> findByDateRange(java.time.LocalDate start, java.time.LocalDate end) {
        return dao.findByDateRange(start, end).stream().map(this::fromDto).collect(Collectors.toList());
    }

    public List<SupplyOrder> findBySupplierId(int supplierId) {
        return dao.findBySupplierId(supplierId).stream().map(this::fromDto).collect(Collectors.toList());
    }

    public List<SupplyOrder> findByStatusAndType(SupplyOrderStatus status, SupplyOrderType type) {
        return dao.findByStatusAndType(status.name(), type.name()).stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }

    public List<SupplyOrder> findBySupplierTypeStatus(int supplierId, SupplyOrderType type, SupplyOrderStatus status) {
        return dao.findBySupplierTypeStatus(supplierId, type.name(), status.name()).stream()
                .map(this::fromDto)
                .collect(Collectors.toList());
    }

    public SupplyOrder findFirstBySupplierTypeStatus(int supplierId, SupplyOrderType type, SupplyOrderStatus status) {
        List<SupplyOrder> results = findBySupplierTypeStatus(supplierId, type, status);
        return results.isEmpty() ? null : results.get(0);
    }

    private SupplyOrderDto toDto(SupplyOrder order) {
        List<OrderLineDto> lineDtos = order.getLines().stream()
                .map(line -> orderLineRepository.toDto(line, order.getOrderID()))
                .collect(Collectors.toList());

        return new SupplyOrderDto(
                order.getOrderID(),
                order.getSupplierID(),
                order.getOrderDate(),
                order.getOrderStatus(),
                order.getOrderType(),
                order.getArrivalDate(),
                lineDtos
        );
    }

    private SupplyOrder fromDto(SupplyOrderDto dto) {
        List<OrderLine> lines = orderLineRepository.findByOrderId(dto.getOrderID());

        SupplyOrder order = new SupplyOrder(
                dto.getOrderID(),
                dto.getSupplierId(),
                dto.getOrderDate(),
                dto.getStatus(),
                dto.getType(),
                lines
        );
        order.setArrivalDate(dto.getArrivalDate());
        return order;
    }
}
