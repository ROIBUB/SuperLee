package DataLayer.dataAccess;


import DTO.CategoryDTO;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import java.sql.PreparedStatement;
import java.sql.Statement;


@Repository
public class JdbcCategoryDao implements CategoryDao {
    private final JdbcTemplate jdbc;

    public JdbcCategoryDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public CategoryDTO mapRow(ResultSet rs, int rowNum) throws SQLException {
        CategoryDTO dto = new CategoryDTO();
        dto.setCategoryId(rs.getInt("id"));
        dto.setName(rs.getString("name"));
        int parentId = rs.getInt("parent_id");
        dto.setParentId(rs.wasNull() ? null : parentId);
        dto.setCategoryType(rs.getString("type"));
        return dto;
        }

    @Override
    public List<CategoryDTO> findAll() {
        String sql = "SELECT id, name, type, parent_id FROM categories";
        return jdbc.query(sql, this::mapRow);
    }

    @Override
    public Optional<CategoryDTO> findById(int id) {
        String sql = "SELECT id, name, type, parent_id FROM categories WHERE id = ?";
        return jdbc.query(sql, new Object[]{id},this::mapRow )
                .stream()
                .findFirst();
    }
    public Optional<CategoryDTO> findByNameAndTypeAndParent(String name, String type, Integer parentId) {
        String sql;
        Object[] params;
        int[] types;

        if (parentId == null) {
            sql = ""
                    + "SELECT id, name, type, parent_id "
                    + "FROM categories "
                    + "WHERE name = ? "
                    + "  AND type = ? "
                    + "  AND parent_id IS NULL";
            params = new Object[]{ name, type };
            types = new int[]{ java.sql.Types.VARCHAR, java.sql.Types.VARCHAR };
        } else {
            sql = ""
                    + "SELECT id, name, type, parent_id "
                    + "FROM categories "
                    + "WHERE name = ? "
                    + "  AND type = ? "
                    + "  AND parent_id = ?";
            params = new Object[]{ name, type, parentId };
            types = new int[]{
                    java.sql.Types.VARCHAR,
                    java.sql.Types.VARCHAR,
                    java.sql.Types.INTEGER
            };
        }

        try {
            CategoryDTO dto = jdbc.queryForObject(
                    sql,
                    params,
                    types,
                    (rs, rowNum) -> {
                        int     id     = rs.getInt("id");
                        String  nm     = rs.getString("name");
                        String  tp     = rs.getString("type");
                        Integer pid    = rs.getObject("parent_id") != null
                                ? rs.getInt("parent_id")
                                : null;
                        return new CategoryDTO(id, nm, tp, pid);
                    }
            );
            return Optional.of(dto);
        }
        catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public void save(CategoryDTO dto) {
        String sql = "INSERT INTO categories(name, type, parent_id) VALUES(?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, dto.getName());
            ps.setString(2, dto.getCategoryType());

            if (dto.getParentId() != null && dto.getParentId() != 0) {
                ps.setInt(3, dto.getParentId());
            } else {
                ps.setNull(3, java.sql.Types.INTEGER);
            }
            return ps;
        }, keyHolder);

        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && keys.containsKey("id")) {
            dto.setCategoryId(((Number) keys.get("id")).intValue());
        }

    }

    @Override
    public void update(CategoryDTO dto) {
        String sql = "UPDATE categories SET name = ?,type = ?, parent_id = ? WHERE id = ?";
        jdbc.update(sql,
                dto.getName(),
                dto.getCategoryType(),
                dto.getParentId(),
                dto.getCategoryId()
        );
    }

    //בטבלה עשינו שאם קטגורית אב נמחקת כל הילדים שלה ימחקו גם
    @Override
    public void delete(int id) {
        String sql = "DELETE FROM categories WHERE id = ?";
        jdbc.update(sql, id);
    }
}