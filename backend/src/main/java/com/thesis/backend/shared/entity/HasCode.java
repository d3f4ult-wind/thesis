package com.thesis.backend.shared.entity;

import com.thesis.backend.entity.shop.Shop;

public interface HasCode {
    String getCode();

    Shop getShop();
}
