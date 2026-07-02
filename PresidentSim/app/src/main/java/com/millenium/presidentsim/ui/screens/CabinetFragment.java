package com.millenium.presidentsim.ui.screens;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.AdvisorType;
import com.millenium.presidentsim.domain.model.GameState;
import com.millenium.presidentsim.ui.GameViewModel;
import com.millenium.presidentsim.ui.Money;

public class CabinetFragment extends Fragment {

    private GameViewModel vm;
    private Adapter adapter;
    private TextView summary;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_cabinet, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        summary = v.findViewById(R.id.summary);
        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new Adapter();
        list.setAdapter(adapter);

        v.findViewById(R.id.btnDraft).setOnClickListener(view -> showAdvisorDraft());

        vm.state().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            long salaries = 0;
            for (AdvisorType a : state.advisors) salaries += a.monthlySalary;
            summary.setText("Hired: " + state.advisors.size() + " / 3"
                    + "  •  Monthly salaries: " + Money.format(salaries));
            adapter.setState(state);
        });
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private final AdvisorType[] items = AdvisorType.values();
        private GameState state;
        void setState(GameState s) { state = s; notifyDataSetChanged(); }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_advisor, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            AdvisorType a = items[pos];
            ((TextView) h.itemView.findViewById(R.id.name)).setText(a.displayName);
            ((TextView) h.itemView.findViewById(R.id.desc)).setText(a.description);
            ((TextView) h.itemView.findViewById(R.id.salary))
                .setText("Salary: " + Money.format(a.monthlySalary) + " / mo");
            boolean hired = state != null && state.advisors.contains(a);
            Button btn = h.itemView.findViewById(R.id.btn);
            btn.setText(hired ? "Fire" : "Hire");
            btn.setOnClickListener(v -> {
                if (hired) vm.fireAdvisor(a); else vm.hireAdvisor(a);
            });
        }

        @Override public int getItemCount() { return items.length; }

        class VH extends RecyclerView.ViewHolder { VH(@NonNull View v) { super(v); } }
    }

    private void showAdvisorDraft() {
        GameState st = vm.state().getValue();
        if (st == null) return;
        // Draw 3 random candidates not already hired
        List<AdvisorType> pool = new ArrayList<>();
        for (AdvisorType a : AdvisorType.values()) if (!st.advisors.contains(a)) pool.add(a);
        if (pool.isEmpty()) {
            new AlertDialog.Builder(requireContext()).setTitle("🎴 Advisor Draft")
                    .setMessage("All advisors already hired!").setPositiveButton("OK", null).show();
            return;
        }
        Collections.shuffle(pool, new Random());
        int n = Math.min(3, pool.size());
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 24, 40, 24);
        TextView info = new TextView(getContext());
        info.setText("Three candidates step forward. Choose one to recruit:");
        box.addView(info);
        AlertDialog.Builder b = new AlertDialog.Builder(requireContext()).setTitle("🎴 Advisor Draft");
        for (int i = 0; i < n; i++) {
            AdvisorType a = pool.get(i);
            Button card = new Button(getContext());
            card.setAllCaps(false);
            card.setText("🎴 " + a.displayName + "\n" + a.description + "\nSalary: " + Money.format(a.monthlySalary) + "/mo");
            box.addView(card);
            card.setOnClickListener(view -> { /* set below */ });
        }
        b.setView(box);
        b.setNegativeButton("Pass", null);
        AlertDialog dialog = b.create();
        for (int i = 0; i < n; i++) {
            AdvisorType a = pool.get(i);
            Button card = (Button) box.getChildAt(i + 1);
            card.setOnClickListener(view -> { vm.hireAdvisor(a); dialog.dismiss(); });
        }
        dialog.show();
    }
}
