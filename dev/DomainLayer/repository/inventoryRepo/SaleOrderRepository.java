package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.SaleOrderDao;
import DomainLayer.inventoryDomain.orders.SaleOrder;
import DomainLayer.inventoryDomain.orders.OrderLine;
import DTO.SaleOrderDto;
import DTO.OrderLineDto;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Repository
public class SaleOrderRepository {
    private final SaleOrderDao dao;
    private final SaleOrderLineRepository orderLineRepository;

    public SaleOrderRepository(SaleOrderDao dao, SaleOrderLineRepository orderLineRepository) {
        this.dao = dao;
        this.orderLineRepository = orderLineRepository;
    }

    public void save(SaleOrder order) {
        SaleOrderDto dto = toDto(order);
        dao.save(dto);
        order.setOrderID(dto.getOrderId());

        for (OrderLine line : order.getLines()) {
            orderLineRepository.save(line,order.getOrderID());
        }
    }


    public SaleOrder findById(int id) {
        SaleOrderDto dto = dao.find(id);
        return dto != null ? fromDto(dto) : null;
    }

    public SaleOrder findLastSaleOrder() {
        SaleOrderDto dto = dao.findLastOrder();
        return dto != null ? fromDto(dto) : null;
    }

    public List<SaleOrder> findAll() {
        return dao.findAll().stream().map(this::fromDto).collect(Collectors.toList());
    }

    public void delete(int orderId) {
        dao.delete(orderId);
    }

    public List<SaleOrder> findByDateRange(LocalDate from, LocalDate to) {
        return dao.findByDateRange(from, to).stream().map(this::fromDto).collect(Collectors.toList());
    }

    public List<SaleOrder> findByProductId(int productId) {
        return dao.findByProductId(productId).stream().map(this::fromDto).collect(Collectors.toList());
    }

    public int getTotalProductSalesInDateRange(int productId, LocalDate from, LocalDate to) {
        return dao.getTotalProductSalesInDateRange(productId, from, to);
    }

    public void update(SaleOrder order) {
        SaleOrderDto dto = toDto(order);
        dao.update(dto);
    }


    private SaleOrderDto toDto(SaleOrder order) {
        List<OrderLineDto> lineDtos = order.getLines().stream()
                .map(line -> orderLineRepository.toDto(line, order.getOrderID()))
                .collect(Collectors.toList());

        return new SaleOrderDto(
                order.getOrderID(),
                order.getTotalCost(),
                order.getOrderDate(),
                lineDtos
        );
    }

    private SaleOrder fromDto(SaleOrderDto dto) {
        List<OrderLine> lines = orderLineRepository.findByOrderId(dto.getOrderId());

        SaleOrder order = new SaleOrder(dto.getOrderId(), dto.getDate(), lines);
        order.setTotalCost(dto.getTotalCost());
        return order;
    }
}
