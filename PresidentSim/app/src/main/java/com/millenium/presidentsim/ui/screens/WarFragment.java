package com.millenium.presidentsim.ui.screens;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.CountryState;
import com.millenium.presidentsim.domain.model.CyberOp;
import com.millenium.presidentsim.domain.model.GameState;
import com.millenium.presidentsim.domain.model.War;
import com.millenium.presidentsim.ui.GameViewModel;

import java.util.ArrayList;
import java.util.List;

public class WarFragment extends Fragment {

    private GameViewModel vm;
    private TextView activeLabel;
    private Adapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_war, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        activeLabel = v.findViewById(R.id.activeLabel);
        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new Adapter();
        list.setAdapter(adapter);

        Button btnExileGov = v.findViewById(R.id.btnExileGov);
        btnExileGov.setOnClickListener(view -> vm.formExileGovernment());

        vm.state().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            boolean losing = false;
            for (War w : state.wars) if (w.playerWarScore < -50) { losing = true; break; }
            btnExileGov.setVisibility(losing && !state.exileGovernmentActive ? View.VISIBLE : View.GONE);
            StringBuilder sb = new StringBuilder("Active wars: ");
            if (state.wars.isEmpty()) sb.append("(none)");
            else {
                for (int i = 0; i < state.wars.size(); i++) {
                    War w = state.wars.get(i);
                    CountryState cs = state.countries.get(w.opponentId);
                    sb.append(cs != null ? cs.country.name : w.opponentId)
                      .append(" (score ").append(w.playerWarScore).append(")");
                    if (i < state.wars.size() - 1) sb.append(", ");
                }
            }
            activeLabel.setText(sb.toString());
            adapter.setState(state);
        });
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private GameState state;
        private final List<CountryState> others = new ArrayList<>();

        void setState(GameState s) {
            state = s;
            others.clear();
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId)) others.add(cs);
            }
            others.sort((a, b) -> Integer.compare(b.military, a.military));
            notifyDataSetChanged();
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_war_target, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            CountryState cs = others.get(pos);
            ((TextView) h.itemView.findViewById(R.id.flag)).setText(cs.country.flagEmoji);
            ((TextView) h.itemView.findViewById(R.id.name)).setText(cs.country.name);
            int rel = state.relations.get(state.playerCountryId, cs.country.id);
            String info = "Military " + cs.military + " • Relations " + (rel >= 0 ? "+" : "") + rel;
            ((TextView) h.itemView.findViewById(R.id.info)).setText(info);

            Button btn = h.itemView.findViewById(R.id.btn);
            boolean atWar = false;
            for (War w : state.wars) if (w.opponentId.equals(cs.country.id)) { atWar = true; break; }
            btn.setText(atWar ? "Sue for Peace" : "Declare War");
            boolean finalAtWar = atWar;
            btn.setOnClickListener(v -> {
                if (finalAtWar) vm.peace(cs.country.id);
                else vm.declareWar(cs.country.id);
            });

            // Cyber attack
            Button btnCyber = h.itemView.findViewById(R.id.btnCyber);
            btnCyber.setOnClickListener(v -> vm.cyberAttack(cs.country.id, CyberOp.DISRUPT_ECONOMY));

            // Arms deal
            Button btnArms = h.itemView.findViewById(R.id.btnArms);
            btnArms.setOnClickListener(v -> vm.armsDeal(cs.country.id));

            // Proxy war
            Button btnProxy = h.itemView.findViewById(R.id.btnProxy);
            boolean inProxy = false;
            for (com.millenium.presidentsim.domain.model.ProxyWar pw : state.proxyWars) {
                if (pw.targetId.equals(cs.country.id)) { inProxy = true; break; }
            }
            boolean finalProxy = inProxy;
            btnProxy.setText(finalProxy ? "End Proxy" : "Proxy War");
            btnProxy.setOnClickListener(v -> {
                if (finalProxy) vm.endProxyWar(cs.country.id);
                else vm.startProxyWar(cs.country.id);
            });

            // Leaflets (only during war) — repurpose Arms button text when at war
            if (finalAtWar) {
                btnArms.setText("Leaflets");
                btnArms.setOnClickListener(v -> vm.dropLeaflets(cs.country.id));
            }

            // Reparations (contextual — only if target weakened)
            if (cs.gdp < cs.country.baseGdp && cs.military < state.player().military) {
                btnProxy.setText("Demand $5M");
                btnProxy.setOnClickListener(v -> vm.demandReparations(cs.country.id));
            }

            // Back-channel diplomacy (visible only during war)
            Button btnBackChannel = h.itemView.findViewById(R.id.btnBackChannel);
            if (finalAtWar) {
                btnBackChannel.setVisibility(View.VISIBLE);
                btnBackChannel.setOnClickListener(v -> vm.backChannelPeace(cs.country.id));
            } else {
                btnBackChannel.setVisibility(View.GONE);
            }

            Button btnSabotageRoute = h.itemView.findViewById(R.id.btnSabotage);
            if (finalAtWar) {
                btnSabotageRoute.setVisibility(View.VISIBLE);
                btnSabotageRoute.setOnClickListener(v -> vm.sabotageTradeRoutes(cs.country.id));
            } else {
                btnSabotageRoute.setVisibility(View.GONE);
            }

            Button btnSurrender = h.itemView.findViewById(R.id.btnSurrender);
            if (finalAtWar) {
                btnSurrender.setVisibility(View.VISIBLE);
                btnSurrender.setOnClickListener(v -> vm.surrenderWar(cs.country.id));
            } else {
                btnSurrender.setVisibility(View.GONE);
            }

            Button btnBlockade = h.itemView.findViewById(R.id.btnBlockade);
            if (finalAtWar && !state.navalBlockades.contains(cs.country.id)) {
                btnBlockade.setVisibility(View.VISIBLE);
                btnBlockade.setOnClickListener(v -> vm.navalBlockade(cs.country.id));
            } else {
                btnBlockade.setVisibility(View.GONE);
            }

            Button btnBattle = h.itemView.findViewById(R.id.btnBattle);
            if (finalAtWar) {
                btnBattle.setVisibility(View.VISIBLE);
                btnBattle.setOnClickListener(v -> showBattlePlanner(cs.country.id));
            } else {
                btnBattle.setVisibility(View.GONE);
            }
        }

        @Override public int getItemCount() { return others.size(); }

        class VH extends RecyclerView.ViewHolder { VH(@NonNull View v) { super(v); } }
    }

    private void showBattlePlanner(String opponentId) {
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 24, 40, 24);
        final SeekBar army = new SeekBar(getContext()); army.setMax(100); army.setProgress(50);
        final SeekBar navy = new SeekBar(getContext()); navy.setMax(100); navy.setProgress(50);
        final SeekBar air = new SeekBar(getContext()); air.setMax(100); air.setProgress(50);
        final TextView readout = new TextView(getContext());
        Runnable upd = () -> {
            int chance = vm.battleWinChance(opponentId, army.getProgress(), navy.getProgress(), air.getProgress());
            readout.setText("Committed forces — Army " + army.getProgress() + "%, Navy " + navy.getProgress()
                    + "%, Air " + air.getProgress() + "%\n\n⚔ Predicted win chance: " + chance + "%");
        };
        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean u) { upd.run(); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        };
        army.setOnSeekBarChangeListener(l); navy.setOnSeekBarChangeListener(l); air.setOnSeekBarChangeListener(l);
        TextView la = new TextView(getContext()); la.setText("Army commitment:");
        TextView ln = new TextView(getContext()); ln.setText("Navy commitment:");
        TextView lr = new TextView(getContext()); lr.setText("Air Force commitment:");
        box.addView(la); box.addView(army);
        box.addView(ln); box.addView(navy);
        box.addView(lr); box.addView(air);
        box.addView(readout);
        upd.run();
        new AlertDialog.Builder(requireContext())
                .setTitle("⚔ Battle Planner")
                .setView(box)
                .setPositiveButton("ATTACK", (d, w) ->
                        vm.commitBattle(opponentId, army.getProgress(), navy.getProgress(), air.getProgress()))
                .setNegativeButton("Stand Down", null)
                .show();
    }
}
