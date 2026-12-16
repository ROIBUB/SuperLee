package DataLayer.dataAccess;

import DTO.SupplierProductDiscountDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcSupplierProductDiscountDao implements SupplierProductDiscountDao {
    private final JdbcTemplate jdbc;

    public JdbcSupplierProductDiscountDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<SupplierProductDiscountDto> findBySupplierId(int supplierId) {
        String sql = "SELECT * FROM supplier_product_discount WHERE supplier_id = ?";
        return jdbc.query(sql, (rs, rowNum) -> new SupplierProductDiscountDto(
                rs.getInt("supplier_id"),
                rs.getInt("product_id"),
                rs.getInt("min_quantity_for_discount"),
                rs.getDouble("discount_percent")
        ), supplierId);
    }

    @Override
    public List<SupplierProductDiscountDto> findByProductId(int productId) {
        String sql = "SELECT * FROM supplier_product_discount WHERE product_id = ?";
        return jdbc.query(sql, (rs, rowNum) -> new SupplierProductDiscountDto(
                rs.getInt("supplier_id"),
                rs.getInt("product_id"),
                rs.getInt("min_quantity_for_discount"),
                rs.getDouble("discount_percent")
        ), productId);
    }

    public List<SupplierProductDiscountDto> findBySupplierAndProduct(int supplierId, int productId) {
        String sql = "SELECT * FROM supplier_product_discount WHERE supplier_id = ? AND product_id = ?";
        return jdbc.query(sql, (rs, rowNum) -> new SupplierProductDiscountDto(
                rs.getInt("supplier_id"),
                rs.getInt("product_id"),
                rs.getInt("min_quantity_for_discount"),
                rs.getDouble("discount_percent")
        ), supplierId, productId);
    }


    @Override
    public void save(SupplierProductDiscountDto dto) {
        String sql = "INSERT INTO supplier_product_discount (supplier_id, product_id, min_quantity_for_discount, discount_percent) VALUES (?, ?, ?, ?)";
        jdbc.update(sql, dto.getSupplierId(), dto.getProductId(), dto.getMinQuantityForDiscount(), dto.getDiscountPercent());
    }


    @Override
    public void delete(int supplierId, int productId , int minQuantity) {
        String sql = "DELETE FROM supplier_product_discount WHERE supplier_id = ? AND product_id = ? AND min_quantity_for_discount = ?";
        jdbc.update(sql, supplierId, productId, minQuantity);
    }

    public void deleteProduct(int productId){
        String sqlDiscount = "DELETE FROM supplier_product_discount WHERE product_id = ?";
        jdbc.update(sqlDiscount, productId);
    }
}
