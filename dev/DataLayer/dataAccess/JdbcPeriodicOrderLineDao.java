package DataLayer.dataAccess;

import DTO.OrderLineDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class JdbcPeriodicOrderLineDao implements PeriodicOrderLineDao {

    private final JdbcTemplate jdbc;

    public JdbcPeriodicOrderLineDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private OrderLineDto mapRowToDto(ResultSet rs, int rowNum) throws SQLException {
        return new OrderLineDto(
                rs.getInt("order_id"),
                rs.getInt("product_id"),
                rs.getString("product_name"),
                rs.getInt("quantity"),
                rs.getDouble("unit_price")
        );
    }

    @Override
    public void save(OrderLineDto dto) {
        String sql = "INSERT INTO periodic_order_lines (order_id, product_id, product_name, quantity, unit_price) VALUES (?, ?, ?, ?, ?)";
        jdbc.update(sql,
                dto.getOrderId(),
                dto.getProductId(),
                dto.getProductName(),
                dto.getQuantity(),
                dto.getUnitPrice()
        );
    }

    @Override
    public void update(OrderLineDto dto) {
        String sql = "UPDATE periodic_order_lines SET quantity = ?, unit_price = ?, product_name = ? " +
                "WHERE order_id = ? AND product_id = ?";

        jdbc.update(sql, dto.getQuantity(), dto.getUnitPrice(), dto.getProductName(),
                dto.getOrderId(), dto.getProductId());
    }

    @Override
    public List<OrderLineDto> findAll() {
        return List.of();
    }

    @Override
    public List<OrderLineDto> findByOrderId(int orderId) {
        String sql = "SELECT * FROM periodic_order_lines WHERE order_id = ?";
        return jdbc.query(sql, new Object[]{orderId}, this::mapRowToDto);
    }

    @Override
    public boolean removeProductFromOrder(int orderId, int productId) {
        String sql = "DELETE FROM periodic_order_lines WHERE order_id = ? AND product_id = ?";
        int affectedRows = jdbc.update(sql, orderId, productId);
        return affectedRows > 0;
    }

    public void updateQuantity(int orderId, int productId, int quantity) {
        String sql = "UPDATE periodic_order_lines SET quantity = ? WHERE order_id = ? AND product_id = ?";
        jdbc.update(sql, quantity, orderId, productId);
    }

    public void updatePrice(int orderId, int productId, double price) {
        String sql = "UPDATE periodic_order_lines SET unit_price = ? WHERE order_id = ? AND product_id = ?";
        jdbc.update(sql, price, orderId, productId);
    }
    public boolean existsByPeriodicIdAndProductId(int periodicID, int productID) {
        String sql = "SELECT COUNT(*) FROM periodic_order_lines WHERE order_id = ? AND product_id = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, periodicID, productID);
        return count != null && count > 0;
    }


}
