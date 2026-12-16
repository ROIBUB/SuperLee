package DTO;

import java.util.List;

public class CategoryDTO {
    private int id;
    private String name;
    private String type;
    private Integer parentId;

    public CategoryDTO() {
    }

    public CategoryDTO(int id, String name, String type, Integer parentId) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.parentId = parentId;
    }

    // getters & setters
    public int getCategoryId() {
        return id;
    }

    public void setCategoryId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategoryType() {
        return type;
    }

    public void setCategoryType(String type) {
        this.type = type;
    }

    public Integer getParentId() {
        if (parentId == null) return 0;
        return parentId;
    }

    public void setParentId(Integer parentId) {
        this.parentId = parentId;
    }

    @Override
    public String toString() {
        return "categoryId=" + getCategoryId() +
                ", name='" + getName() + '\'' +
                ", categoryType='" + getCategoryType() + '\'' +
                ", parentId=" + getParentId();
    }
}
