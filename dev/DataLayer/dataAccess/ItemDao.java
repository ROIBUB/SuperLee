package DataLayer.dataAccess;

import DTO.ItemDto;

import java.util.List;
import java.util.Optional;

public interface ItemDao {

    void save(ItemDto itemDto);
    void update(ItemDto itemDto);
    void delete(int itemId);
    Optional<ItemDto> findById(int itemId);
    List<ItemDto> findByProductId(int productId);
    List<ItemDto> findAll();
}
