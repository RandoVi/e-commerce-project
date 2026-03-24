package kood.eshop.admin.dto;

import java.math.BigDecimal;

public class ProductRequest {
    public String name;
    public String description;
    public BigDecimal price;
    public Integer quantity;
    public Long categoryId;
    public String brand;
    public String sku;
}