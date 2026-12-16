package DataLayer.dataAccess;

import DTO.ProductDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcProductDao implements ProductDao {
    private final JdbcTemplate jdbc;

    public JdbcProductDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ProductDto> findAll() {
        String sql = "SELECT * FROM products";
        return jdbc.query(sql, this::mapRowToDto);
    }


    @Override
    public Optional<ProductDto> findById(int id) {
        String sql = "SELECT * FROM products WHERE id = ?";
        List<ProductDto> result = jdbc.query(sql, new Object[]{id}, this::mapRowToDto);
        return result.stream().findFirst();
    }


    @Override
    public Optional<ProductDto> findByName(String productName) {
        String sql = "SELECT * FROM products WHERE LOWER(product_name) = LOWER(?)";
        List<ProductDto> result = jdbc.query(sql, new Object[]{productName}, this::mapRowToDto);
        return result.stream().findFirst();
    }

    @Override
    public void save(ProductDto dto) {
        String sql = "INSERT INTO products (product_name, manufacturer, main_category, sub_category, sub_sub_category, category_id,min_quantity, base_price, quantity_in_store, quantity_in_warehouse,unit_weight) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, dto.getProductName());
            ps.setString(2, dto.getManufacturer());
            ps.setString(3, dto.getMainCategory());
            ps.setString(4, dto.getSubCategory());
            ps.setString(5, dto.getSubSubCategory());
            ps.setInt(6, dto.getCategoryId());
            ps.setInt(7, dto.getMinQuantity());
            ps.setDouble(8, dto.getBasePrice());
            ps.setInt(9, dto.getQuantityInStore());
            ps.setInt(10, dto.getQuantityInWarehouse());
            ps.setDouble(11,dto.getWeight());
            return ps;
        }, keyHolder);

        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("id")) {
            dto.setProductId(((Number) keys.get("id")).intValue());
        }

    }


    @Override
    public void update(ProductDto dto) {
        String sql = "UPDATE products SET " +
                "product_name = ?, manufacturer = ?, main_category = ?, sub_category = ?, sub_sub_category = ?, " +
                "category_id = ?, min_quantity = ?, base_price = ?, quantity_in_store = ?, quantity_in_warehouse = ? , unit_weight = ? " +
                "WHERE id = ?";

        jdbc.update(sql,
                dto.getProductName(),
                dto.getManufacturer(),
                dto.getMainCategory(),
                dto.getSubCategory(),
                dto.getSubSubCategory(),
                dto.getCategoryId(),
                dto.getMinQuantity(),
                dto.getBasePrice(),
                dto.getQuantityInStore(),
                dto.getQuantityInWarehouse(),
                dto.getWeight(),
                dto.getProductId()
                );
    }


    @Override
    public void delete(int id) {
        jdbc.update("DELETE FROM products WHERE id = ?", id);
    }

    public List<ProductDto> findByleafCategoryID(int categoryId) {
        String sql = "SELECT * FROM products WHERE category_id = ?";
        return jdbc.query(sql, new Object[]{categoryId}, this::mapRowToDto);
    }

    private ProductDto mapRowToDto(ResultSet rs, int rowNum) throws SQLException {
        return new ProductDto(
                rs.getInt("id"),
                rs.getString("product_name"),
                rs.getString("manufacturer"),
                rs.getString("main_category"),
                rs.getString("sub_category"),
                rs.getString("sub_sub_category"),
                rs.getInt("category_id"),
                rs.getInt("min_quantity"),
                rs.getDouble("base_price"),
                rs.getInt("quantity_in_store"),
                rs.getInt("quantity_in_warehouse"),
                rs.getDouble("unit_weight")
        );
    }

    @Override
    public void lock(int id) {
        jdbc.queryForList("SELECT id FROM products WHERE id = ? FOR UPDATE", Integer.class, id);
    }
}
