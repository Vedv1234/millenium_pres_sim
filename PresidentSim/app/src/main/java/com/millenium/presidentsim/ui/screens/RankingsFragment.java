package com.millenium.presidentsim.ui.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;
import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.CountryState;
import com.millenium.presidentsim.domain.model.GameState;
import com.millenium.presidentsim.ui.GameViewModel;
import com.millenium.presidentsim.ui.Money;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RankingsFragment extends Fragment {

    private enum Mode { GDP, MILITARY, APPROVAL, TREASURY }

    private GameViewModel vm;
    private Adapter adapter;
    private Mode mode = Mode.GDP;
    private GameState state;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_rankings, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);

        TabLayout tabs = v.findViewById(R.id.tabs);
        for (Mode m : Mode.values()) tabs.addTab(tabs.newTab().setText(m.name()));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                mode = Mode.values()[tab.getPosition()];
                refresh();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new Adapter();
        list.setAdapter(adapter);

        vm.state().observe(getViewLifecycleOwner(), st -> {
            state = st;
            refresh();
        });
    }

    private void refresh() {
        if (state == null) return;
        List<CountryState> sorted = new ArrayList<>(state.countries.values());
        switch (mode) {
            case GDP:      Collections.sort(sorted, (a,b) -> Long.compare(b.gdp, a.gdp)); break;
            case MILITARY: Collections.sort(sorted, (a,b) -> Integer.compare(b.military, a.military)); break;
            case APPROVAL: Collections.sort(sorted, (a,b) -> Integer.compare(b.approval, a.approval)); break;
            case TREASURY: Collections.sort(sorted, (a,b) -> Long.compare(b.treasury, a.treasury)); break;
        }
        adapter.setData(sorted);
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private final List<CountryState> items = new ArrayList<>();

        void setData(List<CountryState> data) {
            items.clear();
            items.addAll(data);
            notifyDataSetChanged();
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_rank, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            CountryState cs = items.get(pos);
            ((TextView) h.itemView.findViewById(R.id.rank)).setText("#" + (pos + 1));
            ((TextView) h.itemView.findViewById(R.id.flag)).setText(cs.country.flagEmoji);
            String name = cs.country.name;
            if (cs.country.id.equals(state.playerCountryId)) name += "  ← YOU";
            ((TextView) h.itemView.findViewById(R.id.name)).setText(name);
            String value;
            switch (mode) {
                case GDP:      value = Money.format(cs.gdp); break;
                case MILITARY: value = String.valueOf(cs.military); break;
                case APPROVAL: value = cs.approval + "%"; break;
                case TREASURY: value = Money.format(cs.treasury); break;
                default:       value = "";
            }
            ((TextView) h.itemView.findViewById(R.id.value)).setText(value);
        }

        @Override public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder { VH(@NonNull View v) { super(v); } }
    }
}
