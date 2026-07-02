package com.millenium.presidentsim.domain.model;

import java.util.ArrayList;
import java.util.List;

public class TradeBloc {
    public String name;
    public List<String> memberIds = new ArrayList<>();
    public int formedMonth;

    public TradeBloc() {}
    public TradeBloc(String name, int formedMonth) {
        this.name = name;
        this.formedMonth = formedMonth;
    }
}
