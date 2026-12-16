package DataLayer.dataAccess;

import DTO.SupplyOrderDto;
import DomainLayer.inventoryDomain.orders.SupplyOrderStatus;
import DomainLayer.inventoryDomain.orders.SupplyOrderType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcSupplyOrderDao implements SupplyOrderDao {
    private final JdbcTemplate jdbc;
    private final JdbcSupplyOrderLineDao supplyOrderLineDao;

    public JdbcSupplyOrderDao(JdbcTemplate jdbc, JdbcSupplyOrderLineDao supplyOrderLineDao) {
        this.jdbc = jdbc;
        this.supplyOrderLineDao = supplyOrderLineDao;
    }

    public void save(SupplyOrderDto dto) {
        String sql = "INSERT INTO supply_orders (supplier_id, order_date, order_status, order_type, arrival_date) VALUES (?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, dto.getSupplierId());
            ps.setDate(2, Date.valueOf(dto.getOrderDate()));
            ps.setString(3, dto.getStatus().name());
            ps.setString(4, dto.getType().name());
            if (dto.getArrivalDate() != null)
                ps.setDate(5, Date.valueOf(dto.getArrivalDate()));
            else
                ps.setNull(5, Types.DATE);
            return ps;
        }, keyHolder);


        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("order_id")) {
            dto.setOrderID(((Number) keys.get("order_id")).intValue());
        }
        //lines add in repo
    }

    @Override
    public Optional<SupplyOrderDto> find(int orderId) {
        String sql = "SELECT * FROM supply_orders WHERE order_id = ?";
        List<SupplyOrderDto> results = jdbc.query(
                sql,
                new Object[]{ orderId },
                this::mapRowToDto
        );

        if (results.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(results.get(0));
    }
    private SupplyOrderDto mapRowToDto(ResultSet rs, int rowNum) throws SQLException {
        SupplyOrderDto dto = new SupplyOrderDto();
        dto.setOrderID(rs.getInt("order_id"));
        dto.setSupplierId(rs.getInt("supplier_id"));
        dto.setOrderDate(rs.getDate("order_date").toLocalDate());

        String statusStr = rs.getString("order_status");
        dto.setStatus(SupplyOrderStatus.valueOf(statusStr));

        java.sql.Date arrivalSqlDate = rs.getDate("arrival_date");
        if (arrivalSqlDate != null) {
            dto.setArrivalDate(arrivalSqlDate.toLocalDate());
        } else {
            dto.setArrivalDate(null);
        }

        String typeStr = rs.getString("order_type");
        dto.setType(SupplyOrderType.valueOf(typeStr));

        return dto;
    }


    @Override
    public List<SupplyOrderDto> findAll() {
        String sql = "SELECT * FROM supply_orders";
        return jdbc.query(
                sql,
                this::mapRowToDto
        );
    }

    @Override
    public void delete(int orderId) {
        supplyOrderLineDao.deleteByOrderId(orderId);
        jdbc.update("DELETE FROM supply_orders WHERE order_id = ?", orderId);
    }

    @Override
    public void updateStatus(int orderId, String status) {
        jdbc.update("UPDATE supply_orders SET order_status = ? WHERE order_id = ?", status, orderId);
    }

    @Override
    public boolean markAsReceived(int orderId, LocalDate arrivalDate) {
        // The status condition lets only one of two simultaneous receipts succeed
        return jdbc.update("UPDATE supply_orders SET order_status = 'Received', arrival_date = ? " +
                "WHERE order_id = ? AND order_status = 'Ordered'", arrivalDate, orderId) == 1;
    }

    @Override
    public List<SupplyOrderDto> findOrdersByProductId(int productId) {
        String sql = "SELECT DISTINCT so.* " +
                "FROM supply_orders so " +
                "JOIN supply_order_lines ol ON so.order_id = ol.order_id " +
                "WHERE ol.product_id = ?";
        return jdbc.query(sql, this::mapRowToDto, productId);
    }

    @Override
    public List<SupplyOrderDto> findByDateRange(LocalDate start, LocalDate end) {
        String sql = "SELECT * FROM supply_orders WHERE order_date BETWEEN ? AND ?";
        return jdbc.query(sql, this::mapRowToDto, Date.valueOf(start), Date.valueOf(end));
    }

    @Override
    public List<SupplyOrderDto> findBySupplierId(int supplierId) {
        String sql = "SELECT * FROM supply_orders WHERE supplier_id = ?";
        return jdbc.query(sql, this::mapRowToDto, supplierId);
    }


    @Override
    public List<SupplyOrderDto> findByStatusAndType(String status, String type) {
        String sql = "SELECT * FROM supply_orders WHERE order_status = ? AND order_type = ?";
        return jdbc.query(sql, this::mapRowToDto, status, type);
    }

    @Override
    public List<SupplyOrderDto> findBySupplierTypeStatus(int supplierId, String type, String status) {
        String sql = "SELECT * FROM supply_orders WHERE supplier_id = ? AND order_type = ? AND order_status = ?";
        return jdbc.query(sql, this::mapRowToDto, supplierId, type, status);
    }

}
