package DataLayer.dataAccess;

import DTO.OrderLineDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public class JdbcSupplyOrderLineDao implements SupplyOrderLineDao {
    private final JdbcTemplate jdbc;

    public JdbcSupplyOrderLineDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(OrderLineDto dto) {
        String sql = "INSERT INTO supply_order_lines (order_id, product_id, product_name, quantity, unit_price) " +
                "VALUES (?, ?, ?, ?, ?)";
        jdbc.update(sql,
                dto.getOrderId(),
                dto.getProductId(),
                dto.getProductName(),
                dto.getQuantity(),
                dto.getUnitPrice());
    }

    @Override
    public List<OrderLineDto> findByOrderId(int orderId) {
        String sql = "SELECT * FROM supply_order_lines WHERE order_id = ?";
        return jdbc.query(sql, (rs, rowNum) -> new OrderLineDto(
                rs.getInt("order_id"),
                rs.getInt("product_id"),
                rs.getString("product_name"),
                rs.getInt("quantity"),
                rs.getDouble("unit_price")
        ), orderId);
    }

    @Override
    public void deleteByOrderId(int orderId) {
        String sql = "DELETE FROM supply_order_lines WHERE order_id = ?";
        jdbc.update(sql, orderId);
    }

    public boolean existsByOrderIdAndProductId(int orderId, int productId) {
        String sql = "SELECT COUNT(*) FROM supply_order_lines WHERE order_id = ? AND product_id = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, orderId, productId);
        return count != null && count > 0;
    }

    public void updateQuantity(int orderId, int productId, int quantity) {
        String sql = "UPDATE supply_order_lines SET quantity = ? WHERE order_id = ? AND product_id = ?";
        jdbc.update(sql, quantity, orderId, productId);
    }


    public void updatePrice(int orderId, int productId, double price) {
        String sql = "UPDATE supply_order_lines SET unit_price = ? WHERE order_id = ? AND product_id = ?";
        jdbc.update(sql, price, orderId, productId);
    }
}
