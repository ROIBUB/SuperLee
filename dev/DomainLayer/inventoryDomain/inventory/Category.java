package DomainLayer.inventoryDomain.inventory;

import java.util.ArrayList;
import java.util.List;

public class Category {
    private int id;
    private String name;
    private CategoryType categoryType;
    private Integer parentID;
    private List<Category> childrens;

    public Category(int id,String name , CategoryType categoryType, Integer parentId) {
        this.id = id;
        this.name = name;
        this.categoryType = categoryType;
        this.parentID = parentId;
        this.childrens = new ArrayList<>();
    }

    public Category(String name, CategoryType type, Integer parentId) {
        this.name = name;
        this.categoryType = type;
        this.parentID = parentId;
        this.childrens = new ArrayList<>();
    }

    // getters & setters

    public int getId() {
        return id;
    }
    public void setId(int id) {
        this.id = id;
    }
    public String getName() {
        return name;
    }
    public CategoryType getCategoryType() {
        return categoryType;
    }
    public void setType(CategoryType type) { this.categoryType = type; }
    public List<Category> getChildren() {
        return childrens;
    }    public Integer getParentId() {
        return parentID;
    }
    public void addChild(Category child) {
        this.childrens.add(child);
    }
    public Category findChild(int id) {
        for (Category child : childrens) {
            if (child.getId() == id) {
                return child;
            }
        }
        return null;
    }
}