package DataLayer.dataAccess;

import DTO.CategoryDTO;

import java.util.List;
import java.util.Optional;

public interface CategoryDao {
    List<CategoryDTO> findAll();
    Optional<CategoryDTO> findById(int id);
    void save(CategoryDTO dto);
    void update(CategoryDTO dto);
    void delete(int id);
    Optional<CategoryDTO> findByNameAndTypeAndParent(String name, String type, Integer parentId);

}
