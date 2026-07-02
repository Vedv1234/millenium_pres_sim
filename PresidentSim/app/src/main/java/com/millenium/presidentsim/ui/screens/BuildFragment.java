package com.millenium.presidentsim.ui.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.widget.LinearLayout;

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.BuildOrder;
import com.millenium.presidentsim.domain.model.BuildingType;
import com.millenium.presidentsim.domain.model.Commodity;
import com.millenium.presidentsim.domain.model.CountryState;
import com.millenium.presidentsim.domain.model.GameState;
import com.millenium.presidentsim.ui.GameViewModel;
import com.millenium.presidentsim.ui.Money;

public class BuildFragment extends Fragment {

    private GameViewModel vm;
    private TextView treasuryLabel;
    private TextView queueLabel;
    private TextView commodityLine;
    private LinearLayout commodityButtons;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_build, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        treasuryLabel = v.findViewById(R.id.treasuryLabel);
        queueLabel = v.findViewById(R.id.queueLabel);
        commodityLine = v.findViewById(R.id.commodityLine);
        commodityButtons = v.findViewById(R.id.commodityButtons);
        v.findViewById(R.id.btnSell).setOnClickListener(view -> vm.sellResources());

        // Commodity sell buttons (sell 5 units at a time)
        for (Commodity c : Commodity.values()) {
            Button b = new Button(getContext());
            b.setText("Sell 5 " + c.label);
            b.setTextSize(10);
            b.setOnClickListener(view -> vm.sellCommodity(c, 5));
            commodityButtons.addView(b);
        }

        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        list.setAdapter(new Adapter());
        vm.state().observe(getViewLifecycleOwner(), this::renderHeader);
    }

    private void renderHeader(com.millenium.presidentsim.domain.model.GameState state) {
        if (state == null) return;
        CountryState p = state.player();
        treasuryLabel.setText("Treasury: " + Money.format(p.treasury));
        StringBuilder q = new StringBuilder("Queue: ");
        if (p.buildQueue.isEmpty()) q.append("(empty)");
        else {
            for (int i = 0; i < p.buildQueue.size(); i++) {
                BuildOrder bo = p.buildQueue.get(i);
                int monthsLeft = bo.finishOnMonth - state.month;
                q.append(bo.type.displayName).append(" (").append(monthsLeft).append("mo)");
                if (i < p.buildQueue.size() - 1) q.append(", ");
            }
        }
        queueLabel.setText(q.toString());

        // Commodity market prices + stock
        StringBuilder cm = new StringBuilder("Commodities: ");
        for (Commodity c : Commodity.values()) {
            long price = state.commodities.price(c);
            int stock = state.commodities.get(c);
            cm.append(c.label).append(" $").append(price / 1000).append("K×").append(stock).append("  ");
        }
        commodityLine.setText(cm.toString());
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private final BuildingType[] items = BuildingType.values();

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_building, parent, false);
            return new VH(row);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            BuildingType b = items[pos];
            ((TextView) h.itemView.findViewById(R.id.name)).setText(b.displayName);
            ((TextView) h.itemView.findViewById(R.id.cat)).setText(b.category);
            String stats = "Cost " + Money.format(b.cost)
                    + " • Upkeep " + Money.format(b.upkeep) + "/mo"
                    + " • +GDP " + Money.format(b.gdpBoost) + "/yr"
                    + " • Approval " + signed(b.approvalDelta)
                    + (b.militaryBoost != 0 ? " • Mil +" + b.militaryBoost : "")
                    + " • Build " + b.buildMonths + "mo";
            ((TextView) h.itemView.findViewById(R.id.stats)).setText(stats);
            Button btn = h.itemView.findViewById(R.id.btn);
            btn.setText("Build " + b.displayName);
            btn.setOnClickListener(view -> vm.build(b));
        }

        @Override public int getItemCount() { return items.length; }

        class VH extends RecyclerView.ViewHolder { VH(@NonNull View v) { super(v); } }
    }

    private static String signed(int n) { return (n > 0 ? "+" : "") + n; }
}
