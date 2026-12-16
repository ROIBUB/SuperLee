package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.PeriodicOrderDao;
import DTO.OrderLineDto;
import DTO.PeriodicOrderDto;
import DTO.SupplyOrderDto;
import DomainLayer.inventoryDomain.orders.OrderLine;
import DomainLayer.inventoryDomain.orders.PeriodicOrder;
import DomainLayer.inventoryDomain.orders.SupplyOrder;
import DomainLayer.inventoryDomain.orders.SupplyOrderType;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class PeriodicOrderRepository {
    private final PeriodicOrderDao dao;
    private final DomainLayer.repository.inventoryRepo.PeriodicOrderLineRepository PeriodicOrderLineRepository;

    public PeriodicOrderRepository(PeriodicOrderDao dao, PeriodicOrderLineRepository PeriodicOrderLineRepository) {
        this.dao = dao;
        this.PeriodicOrderLineRepository = PeriodicOrderLineRepository;
    }
    public void save(PeriodicOrder order) {
        //first save the template SupplyOrder
        SupplyOrder template = order.getTemplateOrder();
        for (OrderLine line : order.getTemplateOrder().getLines()) {
            PeriodicOrderLineRepository.save(line, order.getPeriodicId());
        }
        order.SetTemplateOrder(template);
        PeriodicOrderDto dto = toDto(order);
        dao.save(dto);
        order.setPeriodicId(dto.getPeriodicId());
    }


    public Optional<PeriodicOrder> findById(int id) {
        try {
            return Optional.of(fromDto(dao.find(id)));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public List<PeriodicOrder> findAll() {
        return dao.findAll().stream().map(this::fromDto).collect(Collectors.toList());
    }

    public List<PeriodicOrder> findByDay(DayOfWeek day) {
        return dao.findByDay(day).stream().map(this::fromDto).collect(Collectors.toList());
    }

    //delete by periodic order id
    public void delete(int id) {
        dao.delete(id);
    }

    public void update(PeriodicOrder order) {
        dao.update(toDto(order));
    }

    private PeriodicOrderDto toDto(PeriodicOrder order) {
        List<OrderLineDto> lines = order.getTemplateOrder().getLines().stream()
                .map(line -> PeriodicOrderLineRepository.toDto(line, order.getTemplateOrder().getOrderID()))
                .collect(Collectors.toList());

        SupplyOrderDto templateDto = new SupplyOrderDto(
                order.getTemplateOrder().getOrderID(),
                order.getTemplateOrder().getSupplierID(),
                order.getTemplateOrder().getOrderDate(),
                order.getTemplateOrder().getOrderStatus(),
                SupplyOrderType.TEMPLATE,
                order.getTemplateOrder().getArrivalDate(),
                lines

        );

        return new PeriodicOrderDto(
                order.getPeriodicId(),
                templateDto,
                order.getSupplyDays(),
                order.getLastOrderDate(),
                order.gethasDeliveryService()
        );
    }

    private PeriodicOrder fromDto(PeriodicOrderDto dto) {
        List<OrderLine> lines = PeriodicOrderLineRepository.findByOrderId(dto.getPeriodicId());

        SupplyOrder template = new SupplyOrder(
                dto.getTemplateOrder().getOrderID(),
                dto.getTemplateOrder().getSupplierId(),
                dto.getTemplateOrder().getStatus(),
                SupplyOrderType.TEMPLATE,
                lines
        );

        PeriodicOrder order = new PeriodicOrder(template, dto.getSupplyDays(), dto.isHasDelivery());
        order.setLastDate(dto.getLastSupplied());
        order.setPeriodicId(dto.getPeriodicId());
        return order;
    }

}