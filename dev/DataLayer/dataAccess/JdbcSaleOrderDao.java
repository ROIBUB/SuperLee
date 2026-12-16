package DataLayer.dataAccess;

import DTO.OrderLineDto;
import DTO.SaleOrderDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class JdbcSaleOrderDao implements SaleOrderDao {
    private final JdbcTemplate jdbc;
    private final JdbcSaleOrderLineDao saleOrderLineDao;

    public JdbcSaleOrderDao(JdbcTemplate jdbc, JdbcSaleOrderLineDao saleOrderLineDao) {
        this.jdbc = jdbc;
        this.saleOrderLineDao = saleOrderLineDao;
    }

    @Override
    public void save(SaleOrderDto dto) {
        String sql = "INSERT INTO sale_orders (order_date, total_cost) VALUES (?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setDate(1, Date.valueOf(dto.getDate()));
            ps.setDouble(2, dto.getTotalCost());
            return ps;
        }, keyHolder);


        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("order_id")) {
            dto.setOrderId(((Number) keys.get("order_id")).intValue());
        }
    //lines save in repo
}



    @Override
    public SaleOrderDto find(int orderId) {
        String sql = "SELECT * FROM sale_orders WHERE order_id = ?";
        List<SaleOrderDto> result = jdbc.query(sql, new Object[]{orderId}, (rs, rowNum) -> mapRowToDto(rs));
        return result.isEmpty() ? null : result.get(0);
    }


    @Override
    public List<SaleOrderDto> findAll() {
        String sql = "SELECT * FROM sale_orders";
        return jdbc.query(sql, (rs, rowNum) -> mapRowToDto(rs));
    }

    @Override
    public void delete(int orderId) {
        saleOrderLineDao.deleteByOrderId(orderId);
        jdbc.update("DELETE FROM sale_orders WHERE order_id = ?", orderId);
    }

    @Override
    public List<SaleOrderDto> findByDateRange(LocalDate from, LocalDate to) {
        String sql = "SELECT * FROM sale_orders WHERE order_date BETWEEN ? AND ?";
        return jdbc.query(sql, (rs, rowNum) -> mapRowToDto(rs), from, to);
    }

    @Override
    public List<SaleOrderDto> findByProductId(int productId) {
        String sql = "SELECT DISTINCT so.* FROM sale_orders so " +
                "JOIN sale_order_lines ol ON so.order_id = ol.order_id " +
                "WHERE ol.product_id = ?";
        return jdbc.query(sql, (rs, rowNum) -> mapRowToDto(rs), productId);
    }

    @Override
    public void update(SaleOrderDto dto) {
        String updateOrderSql = "UPDATE sale_orders SET order_date = ?, total_cost = ? WHERE order_id = ?";
        jdbc.update(updateOrderSql, dto.getDate(), dto.getTotalCost(), dto.getOrderId());

        String deleteLinesSql = "DELETE FROM sale_order_lines WHERE order_id = ?";
        jdbc.update(deleteLinesSql, dto.getOrderId());

        for (OrderLineDto line : dto.getLines()) {
            line.setOrderId(dto.getOrderId());
            saleOrderLineDao.save(line);
        }
    }

    @Override
    public SaleOrderDto findLastOrder() {
        String sql = "SELECT * FROM sale_orders ORDER BY order_id DESC LIMIT 1";
        List<SaleOrderDto> result = jdbc.query(sql, (rs, rowNum) -> mapRowToDto(rs));
        return result.isEmpty() ? null : result.get(0);
    }

    @Override
    public int getTotalProductSalesInDateRange(int productId, LocalDate from, LocalDate to) {
        String sql = "SELECT SUM(ol.quantity) FROM sale_order_lines ol " +
                "JOIN sale_orders so ON ol.order_id = so.order_id " +
                "WHERE ol.product_id = ? AND so.order_date BETWEEN ? AND ?";
        Integer total = jdbc.queryForObject(sql, new Object[]{productId, from, to}, Integer.class);
        return total != null ? total : 0;
    }


    private SaleOrderDto mapRowToDto(ResultSet rs) {
        try {
            int orderId = rs.getInt("order_id");
            LocalDate orderDate = rs.getDate("order_date").toLocalDate();
            double totalCost = rs.getDouble("total_cost");

            return new SaleOrderDto(orderId, totalCost, orderDate, null);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to map sale order", e);
        }
    }

}
