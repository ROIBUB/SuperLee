package DataLayer.dataAccess;

import DTO.ItemDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcItemDao implements ItemDao {

    private final JdbcTemplate jdbc;

    public JdbcItemDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private ItemDto mapRowToDto(ResultSet rs, int rowNum) throws SQLException {
        return new ItemDto(
                rs.getInt("item_id"),
                rs.getInt("product_id"),
                rs.getString("location"),
                rs.getDouble("buy_price"),
                rs.getDate("exp_date").toLocalDate()
        );
    }

    @Override
    public void save(ItemDto dto) {
        String sql = "INSERT INTO items (product_id, location, buy_price, exp_date) VALUES (?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, dto.getProductId());
            ps.setString(2, dto.getLocation());
            ps.setDouble(3, dto.getBuyPrice());
            ps.setDate(4, Date.valueOf(dto.getExpDate()));
            return ps;
        }, keyHolder);

        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("item_id")) {
            dto.setItemId(((Number) keys.get("item_id")).intValue());
        }
    }


    @Override
    public void update(ItemDto itemDto) {
        String sql = "UPDATE items SET product_id = ?, location = ?, buy_price = ?, exp_date = ? WHERE item_id = ?";
        jdbc.update(sql,
                itemDto.getProductId(),
                itemDto.getLocation(),
                itemDto.getBuyPrice(),
                java.sql.Date.valueOf(itemDto.getExpDate()),
                itemDto.getItemID()
        );
    }

    @Override
    public void delete(int itemId) {
        jdbc.update("DELETE FROM items WHERE item_id = ?", itemId);
    }

    @Override
    public Optional<ItemDto> findById(int itemId) {
        String sql = "SELECT * FROM items WHERE item_id = ?";
        List<ItemDto> results = jdbc.query(sql, new Object[]{itemId}, this::mapRowToDto);
        return results.stream().findFirst();
    }

    @Override
    public List<ItemDto> findAll() {
        String sql = "SELECT * FROM items";
        return jdbc.query(sql, this::mapRowToDto);
    }

    public List<ItemDto> findByProductId(int productId) {
        String sql = "SELECT * FROM items WHERE product_id = ?";
        return jdbc.query(sql, new Object[]{productId}, this::mapRowToDto);
    }
}
