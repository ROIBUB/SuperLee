package DataLayer.dataAccess;

import DTO.DiscountDto;
import DomainLayer.inventoryDomain.discount.DiscountTargetType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class JdbcDiscountDao implements DiscountDao {
    private final JdbcTemplate jdbc;

    public JdbcDiscountDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }


    @Override
    public void save(DiscountDto dto) {
        String sql = "INSERT INTO discounts (start_date, end_date, percent, target_id, target_type, activated) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setDate(1, java.sql.Date.valueOf(dto.getStartDate()));
            ps.setDate(2, java.sql.Date.valueOf(dto.getEndDate()));
            ps.setInt(3, dto.getPercent());
            ps.setInt(4, dto.getTargetid());
            ps.setString(5, dto.getTargetType().name());
            ps.setBoolean(6, dto.isActivated());
            return ps;
        }, keyHolder);

        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("id")) {
            dto.setDiscountId(((Number) keys.get("id")).intValue());
        }
    }


    @Override
    public void delete(int id) {
        jdbc.update("DELETE FROM discounts WHERE id = ?", id);
    }
    @Override
    public void update(DiscountDto dto) {
        String sql = """
            UPDATE discounts
               SET start_date  = ?,
                   end_date    = ?,
                   percent     = ?,
                   target_id   = ?,
                   target_type = ?,
                   activated   = ?
             WHERE id = ?
        """;

        jdbc.update(
                sql,
                Date.valueOf(dto.getStartDate()),   // תאריך התחלה
                Date.valueOf(dto.getEndDate()),     // תאריך סיום
                dto.getPercent(),                   // אחוז ההנחה
                dto.getTargetid(),                  // ID של מוצר/קטגוריה
                dto.getTargetType().name(),         // "PRODUCT" או "CATEGORY"
                dto.isActivated(),                  // true/false
                dto.getDiscountId()                 // ה־ID של הרשומה בטבלה
        );
    }

    @Override
    public DiscountDto find(int id) {
        List<DiscountDto> list = jdbc.query("SELECT * FROM discounts WHERE id = ?", this::mapRowToDto, id);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<DiscountDto> findAll() {
        return jdbc.query("SELECT * FROM discounts", this::mapRowToDto);
    }


    private DiscountDto mapRowToDto(ResultSet rs, int rowNum) throws SQLException {
        return new DiscountDto(
                rs.getInt("id"),
                DiscountTargetType.valueOf(rs.getString("target_type")),
                rs.getInt("target_id"),
                rs.getInt("percent"),
                LocalDate.parse(rs.getString("start_date")),
                LocalDate.parse(rs.getString("end_date")),
                rs.getBoolean("activated")
        );
    }
}
