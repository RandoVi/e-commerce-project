package kood.eshop.cart.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cart DTO for API responses
 */
public class CartDTO {

    private Long id;
    private List<CartItemDTO> items;
    private BigDecimal subtotal;
    private int totalItems;
    private boolean empty;

    public CartDTO() {
    }

    public CartDTO(Long id, List<CartItemDTO> items, BigDecimal subtotal, int totalItems, boolean empty) {
        this.id = id;
        this.items = items;
        this.subtotal = subtotal;
        this.totalItems = totalItems;
        this.empty = empty;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public List<CartItemDTO> getItems() {
        return items;
    }

    public void setItems(List<CartItemDTO> items) {
        this.items = items;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public boolean isEmpty() {
        return empty;
    }

    public void setEmpty(boolean empty) {
        this.empty = empty;
    }
}
