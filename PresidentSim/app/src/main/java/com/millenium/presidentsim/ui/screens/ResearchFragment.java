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

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.CountryState;
import com.millenium.presidentsim.domain.model.GameState;
import com.millenium.presidentsim.domain.model.ResearchProgress;
import com.millenium.presidentsim.domain.model.TechNode;
import com.millenium.presidentsim.ui.GameViewModel;
import com.millenium.presidentsim.ui.Money;

import java.util.List;

public class ResearchFragment extends Fragment {

    private GameViewModel vm;
    private Adapter adapter;
    private TextView treasuryLabel;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_research, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        treasuryLabel = v.findViewById(R.id.treasuryLabel);
        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new Adapter(vm.techs());
        list.setAdapter(adapter);
        vm.state().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            CountryState p = state.player();
            StringBuilder sb = new StringBuilder("Treasury: " + Money.format(p.treasury));
            if (!p.researchQueue.isEmpty()) {
                sb.append(" • Researching: ");
                for (int i = 0; i < p.researchQueue.size(); i++) {
                    ResearchProgress rp = p.researchQueue.get(i);
                    sb.append(rp.techId).append(" (").append(rp.finishOnMonth - state.month).append("mo)");
                    if (i < p.researchQueue.size() - 1) sb.append(", ");
                }
            }
            treasuryLabel.setText(sb.toString());
            adapter.setState(state);
        });
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private final List<TechNode> items;
        private GameState state;
        Adapter(List<TechNode> items) { this.items = items; }
        void setState(GameState s) { this.state = s; notifyDataSetChanged(); }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tech, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            TechNode t = items.get(pos);
            ((TextView) h.itemView.findViewById(R.id.name)).setText(t.name);
            ((TextView) h.itemView.findViewById(R.id.desc)).setText(t.description);
            String meta = "Cost " + Money.format(t.cost) + " • " + t.researchMonths + "mo";
            if (!t.prereqs.isEmpty()) meta += " • Requires: " + String.join(", ", t.prereqs);
            ((TextView) h.itemView.findViewById(R.id.meta)).setText(meta);

            Button btn = h.itemView.findViewById(R.id.btn);
            CountryState p = state == null ? null : state.player();
            boolean done = p != null && p.researched.contains(t.id);
            boolean inQueue = false;
            if (p != null) for (ResearchProgress rp : p.researchQueue) if (rp.techId.equals(t.id)) { inQueue = true; break; }
            btn.setEnabled(!done && !inQueue);
            btn.setText(done ? "Researched" : inQueue ? "In progress" : "Research");
            btn.setOnClickListener(v -> vm.research(t));
        }

        @Override public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder { VH(@NonNull View v) { super(v); } }
    }
}
