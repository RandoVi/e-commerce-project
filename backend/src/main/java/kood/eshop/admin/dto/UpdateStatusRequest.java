package kood.eshop.admin.dto;

import kood.eshop.orders.entity.OrderStatus;

public class UpdateStatusRequest {
    public OrderStatus status;
    public String trackingNumber;
}
