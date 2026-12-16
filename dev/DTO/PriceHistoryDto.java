package DTO;

import java.time.LocalDate;

public class PriceHistoryDto {
    private int productId;
    private double price;
    private LocalDate startDate;

    public PriceHistoryDto() {} // נדרש ל-BeanPropertyRowMapper

    public PriceHistoryDto(int productId, double price, LocalDate startDate) {
        this.productId = productId;
        this.price = price;
        this.startDate = startDate;
    }

    public int getProductId() {
        return productId;
    }

    public double getPrice() {
        return price;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }
}
