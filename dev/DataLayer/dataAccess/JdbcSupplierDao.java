package DataLayer.dataAccess;

import DTO.SupplierDto;
import DTO.SupplierProductDiscountDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.util.*;

@Repository
public class JdbcSupplierDao implements SupplierDao {
    private final JdbcTemplate jdbc;
    private final JdbcSupplierProductDiscountDao discountDao;

    public JdbcSupplierDao(JdbcTemplate jdbc, JdbcSupplierProductDiscountDao discountDao) {
        this.jdbc = jdbc;
        this.discountDao = discountDao;
    }

    @Override
    public void save(SupplierDto dto) {
        String sql = "INSERT INTO suppliers (supplier_name, has_delivery,shipment_area) VALUES (?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, dto.getSupplierName());
            ps.setBoolean(2, dto.hasDeliveryService());
            ps.setInt(3,dto.getShipmentArea());
            return ps;
        }, keyHolder);

        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("supplier_id")) {
            dto.setSupplierId(((Number) keys.get("supplier_id")).intValue());
        }

        saveSupplyDays(dto.getSupplierId(), dto.getSupplyDays());

        saveProductPrices(dto.getSupplierId(), dto.getProductPrices());

        for (SupplierProductDiscountDto discount : dto.getDiscounts()) {
            discount.setSupplierId(dto.getSupplierId());
            discountDao.save(discount);
        }
    }


    @Override
    public void update(SupplierDto dto) {
        String sql = "UPDATE suppliers SET supplier_name = ?, has_delivery = ? ,shipment_area = ? WHERE supplier_id = ?";
        jdbc.update(sql, dto.getSupplierName(), dto.hasDeliveryService(),dto.getShipmentArea(), dto.getSupplierId());

        jdbc.update("DELETE FROM supplier_supply_days WHERE supplier_id = ?", dto.getSupplierId());
        jdbc.update("DELETE FROM supplier_product_prices WHERE supplier_id = ?", dto.getSupplierId());
        jdbc.update("DELETE FROM supplier_product_discount WHERE supplier_id = ?", dto.getSupplierId());

        saveSupplyDays(dto.getSupplierId(), dto.getSupplyDays());
        saveProductPrices(dto.getSupplierId(), dto.getProductPrices());
        for (SupplierProductDiscountDto discount : dto.getDiscounts()) {
            discount.setSupplierId(dto.getSupplierId());
            discountDao.save(discount);
        }
    }


    @Override
    public Optional<SupplierDto> findById(int supplierId) {
        String sql = "SELECT * FROM suppliers WHERE supplier_id = ?";
        List<SupplierDto> results = jdbc.query(sql, new Object[]{supplierId}, this::mapRowToDto);
        return results.stream().findFirst();
    }

    @Override
    public List<SupplierDto> findAll() {
        String sql = "SELECT * FROM suppliers";
        return jdbc.query(sql, this::mapRowToDto);
    }

    private SupplierDto mapRowToDto(ResultSet rs, int rowNum) throws SQLException {
        SupplierDto dto = new SupplierDto();
        dto.setSupplierId(rs.getInt("supplier_id"));
        dto.setSupplierName(rs.getString("supplier_name"));
        dto.setHasDeliveryService(rs.getBoolean("has_delivery"));
        dto.setShipmentArea(rs.getInt("shipment_area"));

        Set<DayOfWeek> days = getSupplyDays(dto.getSupplierId());
        dto.setSupplyDays(days);
        Map<Integer, Double> prices = getProductPrices(dto.getSupplierId());
        dto.setProductPrices(prices);
        List<SupplierProductDiscountDto> discounts = discountDao.findBySupplierId(dto.getSupplierId());
        dto.setDiscounts(discounts);
        return  dto;
    }

    private void saveSupplyDays(int supplierId, Collection<DayOfWeek> days) {
        String sql = "INSERT INTO supplier_supply_days (supplier_id, day_of_week) VALUES (?, ?)";
        for (DayOfWeek day : days) {
            jdbc.update(sql, supplierId, day.name());
        }
    }

    private void saveProductPrices(int supplierId, Map<Integer, Double> prices) {
        String sql = "INSERT INTO supplier_product_prices (supplier_id, product_id, base_price) VALUES (?, ?, ?)";
        for (Map.Entry<Integer, Double> entry : prices.entrySet()) {
            jdbc.update(sql, supplierId, entry.getKey(), entry.getValue());
        }
    }

    private Set<DayOfWeek> getSupplyDays(int supplierId) {
        String sql = "SELECT day_of_week FROM supplier_supply_days WHERE supplier_id = ?";
        return new HashSet<>(jdbc.query(sql, new Object[]{supplierId}, (rs, rowNum) ->
                DayOfWeek.valueOf(rs.getString("day_of_week"))));
    }

    public Map<Integer, Double> getProductPrices(int supplierId) {
        String sql = "SELECT product_id, base_price FROM supplier_product_prices WHERE supplier_id = ?";
        Map<Integer, Double> result = new HashMap<>();
        jdbc.query(sql, new Object[]{supplierId}, (rs) -> {
            result.put(rs.getInt("product_id"), rs.getDouble("base_price"));
        });
        return result;
    }
    @Override
    public void addProductPrice(int supplierId, int productId, double basePrice) {
        String sql = "INSERT INTO supplier_product_prices (supplier_id, product_id, base_price) VALUES (?, ?, ?)";
        int rowsAffected = jdbc.update(sql, supplierId, productId, basePrice);
    }

    @Override
    public void delete(int supplierId) {
        jdbc.update("DELETE FROM supplier_product_discount WHERE supplier_id = ?", supplierId);
        jdbc.update("DELETE FROM supplier_product_prices WHERE supplier_id = ?", supplierId);
        jdbc.update("DELETE FROM supplier_supply_days WHERE supplier_id = ?", supplierId);
        jdbc.update("DELETE FROM suppliers WHERE supplier_id = ?", supplierId);
    }

    public void deleteProduct(int productId){
        String sqlSupplierPrices = "DELETE FROM supplier_product_prices WHERE product_id = ?";
        jdbc.update(sqlSupplierPrices, productId);
    }


}