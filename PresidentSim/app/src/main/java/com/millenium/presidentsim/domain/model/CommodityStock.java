package com.millenium.presidentsim.domain.model;

import java.util.HashMap;
import java.util.Map;

public class CommodityStock {
    public Map<String, Integer> stock = new HashMap<>();   // commodity name -> units
    public Map<String, Long> prices = new HashMap<>();     // commodity name -> current price

    public CommodityStock() {}

    public int get(Commodity c) {
        Integer v = stock.get(c.name());
        return v == null ? 0 : v;
    }

    public void add(Commodity c, int amount) {
        stock.put(c.name(), get(c) + amount);
    }

    public long price(Commodity c) {
        Long p = prices.get(c.name());
        return p == null ? c.basePrice : p;
    }
}
