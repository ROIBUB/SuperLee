package DomainLayer.repository.inventoryRepo;

import DataLayer.dataAccess.ItemDao;
import DomainLayer.inventoryDomain.inventory.Item;
import DTO.ItemDto;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class ItemRepository {
    private final ItemDao itemDao;
    //private final ProductRepository productRepository;

    public ItemRepository(ItemDao itemDao) {
        this.itemDao = itemDao;
       // this.productRepository = productRepository;
    }

    public void save(Item item) {
        ItemDto dto = toDto(item);
        itemDao.save(dto);
        item.setItemID(dto.getItemID());
    }

    public void update(Item item) {
        itemDao.update(toDto(item));
    }
    public void delete(int id) {
        itemDao.delete(id);
    }
    public List<Item> findAll() {
        return itemDao.findAll().stream().map(this::fromDto).collect(Collectors.toList());
    }
    public Optional<Item> findById(int id) {
        return itemDao.findById(id).map(this::fromDto);
    }

    public List<Item> findByProductId(int productId) {
        return itemDao.findByProductId(productId).stream()
                .map(this::fromDto)
                .filter(i -> i != null)
                .collect(Collectors.toList());
    }

    private ItemDto toDto(Item item) {
        return new ItemDto(
                item.getItemID(),
                item.getProductID(),
                item.getLocation().name(),
                item.getBuyPrice(),
                item.getExpDate()
        );
    }

    private Item fromDto(ItemDto dto) {
        return new Item(
                dto.getItemID(),
                dto.getProductId(),
                dto.getLocation(),
                dto.getBuyPrice(),
                dto.getExpDate()
        );
    }

}
