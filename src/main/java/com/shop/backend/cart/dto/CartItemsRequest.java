package com.shop.backend.cart.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CartItemsRequest {
    private String product_id;
    private String quantity;
}
