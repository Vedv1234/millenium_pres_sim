package com.millenium.presidentsim.ui.screens;

import android.app.AlertDialog;
import android.graphics.Color;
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
import com.millenium.presidentsim.domain.engine.EspionageOp;
import com.millenium.presidentsim.domain.model.CountryState;
import com.millenium.presidentsim.domain.model.GameState;
import com.millenium.presidentsim.domain.model.Sanction;
import com.millenium.presidentsim.domain.model.Treaty;
import com.millenium.presidentsim.domain.model.TreatyType;
import com.millenium.presidentsim.ui.GameViewModel;

import java.util.ArrayList;
import java.util.List;

public class DiplomacyFragment extends Fragment {

    private GameViewModel vm;
    private Adapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_diplomacy, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new Adapter();
        list.setAdapter(adapter);

        vm.state().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            adapter.setState(state);
        });
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private GameState state;
        private final List<CountryState> others = new ArrayList<>();

        void setState(GameState s) {
            this.state = s;
            others.clear();
            for (CountryState cs : s.countries.values()) {
                if (!cs.country.id.equals(s.playerCountryId)) others.add(cs);
            }
            others.sort((a, b) -> Integer.compare(
                s.relations.get(s.playerCountryId, b.country.id),
                s.relations.get(s.playerCountryId, a.country.id)));
            notifyDataSetChanged();
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_relation, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            CountryState cs = others.get(pos);
            int rel = state.relations.get(state.playerCountryId, cs.country.id);
            ((TextView) h.itemView.findViewById(R.id.flag)).setText(cs.country.flagEmoji);
            ((TextView) h.itemView.findViewById(R.id.name)).setText(cs.country.name);

            StringBuilder details = new StringBuilder();
            details.append("Military ").append(cs.military);
            List<String> tlabels = new ArrayList<>();
            for (Treaty t : state.treaties) if (t.withCountryId.equals(cs.country.id)) tlabels.add(t.type.label);
            if (!tlabels.isEmpty()) details.append(" • Treaties: ").append(String.join(", ", tlabels));
            boolean sanctioned = false;
            for (Sanction sx : state.sanctions) if (sx.targetId.equals(cs.country.id)) { sanctioned = true; break; }
            if (sanctioned) details.append(" • SANCTIONED");
            ((TextView) h.itemView.findViewById(R.id.details)).setText(details.toString());

            TextView relTv = h.itemView.findViewById(R.id.rel);
            relTv.setText((rel >= 0 ? "+" : "") + rel);
            relTv.setTextColor(rel >= 30 ? Color.parseColor("#7CFC9C")
                    : rel <= -30 ? Color.parseColor("#FF7B7B")
                    : Color.parseColor("#FFD27A"));

            Button btnTrade = h.itemView.findViewById(R.id.btnTrade);
            Button btnNAP   = h.itemView.findViewById(R.id.btnNAP);
            Button btnAlly  = h.itemView.findViewById(R.id.btnAlly);

            Button btnSanction  = h.itemView.findViewById(R.id.btnSanction);
            Button btnSpy       = h.itemView.findViewById(R.id.btnSpy);
            Button btnSabotage  = h.itemView.findViewById(R.id.btnSabotage);
            Button btnStealTech = h.itemView.findViewById(R.id.btnStealTech);

            btnTrade.setOnClickListener(v -> vm.propose(TreatyType.TRADE, cs.country.id));
            btnNAP.setOnClickListener(v -> vm.propose(TreatyType.NON_AGGRESSION, cs.country.id));
            btnAlly.setOnClickListener(v -> vm.propose(TreatyType.ALLIANCE, cs.country.id));
            boolean sanctionedClosure = sanctioned;
            btnSanction.setText(sanctionedClosure ? "Lift" : "Sanction");
            btnSanction.setOnClickListener(v -> vm.toggleSanction(cs.country.id));
            btnSpy.setOnClickListener(v -> vm.espionage(cs.country.id, EspionageOp.SPY));
            btnSabotage.setOnClickListener(v -> vm.espionage(cs.country.id, EspionageOp.SABOTAGE));
            btnStealTech.setOnClickListener(v -> vm.espionage(cs.country.id, EspionageOp.STEAL));

            Button btnEmbargo = h.itemView.findViewById(R.id.btnEmbargo);
            boolean embargoed = state.multiEmbargoes.contains(cs.country.id);
            btnEmbargo.setText(embargoed ? "Lift Embargo" : "Embargo");
            btnEmbargo.setOnClickListener(v -> {
                if (embargoed) vm.liftMultiEmbargo(cs.country.id);
                else vm.multiEmbargo(cs.country.id);
            });

            h.itemView.findViewById(R.id.btnVisit).setOnClickListener(v -> vm.diplomaticVisit(cs.country.id));
            h.itemView.findViewById(R.id.btnAid).setOnClickListener(v -> showAidNegotiation(cs));
            h.itemView.findViewById(R.id.btnCoup).setOnClickListener(v -> vm.covertRegimeChange(cs.country.id));

            Button btnEmbassy = h.itemView.findViewById(R.id.btnEmbassy);
            boolean hasEmbassy = state.embassies.contains(cs.country.id);
            btnEmbassy.setText(hasEmbassy ? "Close Emb" : "Embassy");
            btnEmbassy.setOnClickListener(v -> {
                if (hasEmbassy) vm.closeEmbassy(cs.country.id);
                else vm.openEmbassy(cs.country.id);
            });

            h.itemView.findViewById(R.id.btnScandal).setOnClickListener(v -> vm.leakScandal(cs.country.id));

            Button btnAsylum = h.itemView.findViewById(R.id.btnAsylum);
            boolean alreadyGranted = state.asylumGrants.containsKey(cs.country.id);
            btnAsylum.setEnabled(!alreadyGranted);
            btnAsylum.setText(alreadyGranted ? "Granted" : "Asylum");
            btnAsylum.setOnClickListener(v -> vm.grantAsylum(cs.country.id));

            Button btnEnvoy = h.itemView.findViewById(R.id.btnEnvoy);
            boolean hasEnvoy = state.envoys.containsKey(cs.country.id);
            btnEnvoy.setText(hasEnvoy ? "Recall" : "Envoy");
            btnEnvoy.setEnabled(hasEnvoy || state.envoys.size() < 3);
            btnEnvoy.setOnClickListener(v -> {
                if (hasEnvoy) vm.recallEnvoy(cs.country.id);
                else vm.sendEnvoy(cs.country.id);
            });

            Button btnCoalition = h.itemView.findViewById(R.id.btnCoalition);
            boolean inCoalition = state.sanctionCoalitionTargets.contains(cs.country.id);
            btnCoalition.setText(inCoalition ? "Lift Coal" : "Coalition");
            btnCoalition.setOnClickListener(v -> {
                if (inCoalition) vm.liftSanctionCoalition(cs.country.id);
                else vm.formSanctionCoalition(cs.country.id);
            });

            Button btnGift = h.itemView.findViewById(R.id.btnGift);
            Integer lastGift = state.giftCooldowns.get(cs.country.id);
            boolean giftReady = lastGift == null || state.month - lastGift >= 6;
            btnGift.setEnabled(giftReady);
            btnGift.setText(giftReady ? "Gift $1M" : "Gift (" + (6 - (state.month - lastGift)) + "mo)");
            btnGift.setOnClickListener(v -> vm.sendDiplomaticGift(cs.country.id));

            // Assassination
            Button btnAssassinate = h.itemView.findViewById(R.id.btnAssassinate);
            boolean assassinReady = state.month - state.lastAssassinationAttemptMonth >= 24;
            btnAssassinate.setEnabled(assassinReady);
            btnAssassinate.setText(assassinReady ? "Assassinate" : "Cooldown");
            btnAssassinate.setOnClickListener(v -> vm.covertAssassination(cs.country.id));

            // Tech Ban
            Button btnTechBan = h.itemView.findViewById(R.id.btnTechBan);
            boolean banned = state.techExportBans.contains(cs.country.id);
            btnTechBan.setText(banned ? "Lift Ban" : "Tech Ban");
            btnTechBan.setEnabled(banned || state.techExportBans.size() < 3);
            btnTechBan.setOnClickListener(v -> vm.toggleTechExportBan(cs.country.id));

            // Court Case
            Button btnCourt = h.itemView.findViewById(R.id.btnCourt);
            boolean courtReady = state.month - state.lastCourtCaseMonth >= 12;
            btnCourt.setEnabled(courtReady);
            btnCourt.setText(courtReady ? "Court $2M" : "Court CD");
            btnCourt.setOnClickListener(v -> vm.fileCourtCase(cs.country.id));

            // Boycott
            Button btnBoycott = h.itemView.findViewById(R.id.btnBoycott);
            boolean boycotting = state.diplomaticBoycotts.contains(cs.country.id);
            btnBoycott.setText(boycotting ? "End Boy" : "Boycott");
            btnBoycott.setEnabled(boycotting || state.diplomaticBoycotts.size() < 2);
            btnBoycott.setOnClickListener(v -> vm.toggleDiplomaticBoycott(cs.country.id));

            // Cultural Exchange
            Button btnCultureEx = h.itemView.findViewById(R.id.btnCultureEx);
            Integer lastExchange = state.culturalExchangeCooldowns.get(cs.country.id);
            boolean exReady = lastExchange == null || state.month - lastExchange >= 3;
            btnCultureEx.setEnabled(exReady);
            btnCultureEx.setText(exReady ? "Exchange" : "Ex(" + (3 - (state.month - lastExchange)) + "mo)");
            btnCultureEx.setOnClickListener(v -> vm.culturalExchange(cs.country.id));

            // Trade War
            Button btnTradeWar = h.itemView.findViewById(R.id.btnTradeWar);
            boolean inTradeWar = state.tradeWarTargets.contains(cs.country.id);
            btnTradeWar.setText(inTradeWar ? "End TW" : "Trade War");
            btnTradeWar.setEnabled(inTradeWar || state.tradeWarTargets.size() < 3);
            btnTradeWar.setOnClickListener(v -> {
                if (inTradeWar) vm.endTradeWar(cs.country.id);
                else vm.declareTradeWar(cs.country.id);
            });

            // Econ Espionage
            Button btnEconSpy = h.itemView.findViewById(R.id.btnEconSpy);
            boolean espReady = state.month - state.lastEconEspionageMonth >= 18;
            btnEconSpy.setEnabled(espReady);
            btnEconSpy.setText(espReady ? "Econ Spy" : "EcoSpy CD");
            btnEconSpy.setOnClickListener(v -> vm.launchEconEspionage(cs.country.id));

            // Recall
            Button btnRecall = h.itemView.findViewById(R.id.btnRecall);
            boolean recalled = state.recalledAmbassadors.contains(cs.country.id);
            btnRecall.setText(recalled ? "Restore" : "Recall");
            btnRecall.setOnClickListener(v -> {
                if (recalled) vm.restoreAmbassador(cs.country.id);
                else vm.recallAmbassador(cs.country.id);
            });

            // Secret Treaty
            Button btnSecret = h.itemView.findViewById(R.id.btnSecret);
            boolean isSecretAlly = cs.country.id.equals(state.secretAllyId);
            btnSecret.setText(isSecretAlly ? "Secret Ally" : "Secret");
            btnSecret.setEnabled(state.secretAllyId == null && !isSecretAlly);
            btnSecret.setOnClickListener(v -> vm.formSecretTreaty(cs.country.id));

            // Renegotiate
            Button btnRenegotiate = h.itemView.findViewById(R.id.btnRenegotiate);
            Integer victMonth = state.peaceRenegotiationWindows.get(cs.country.id);
            if (victMonth != null && state.month - victMonth <= 12) {
                btnRenegotiate.setVisibility(View.VISIBLE);
                btnRenegotiate.setOnClickListener(v -> vm.renegotiatePeace(cs.country.id));
            } else {
                btnRenegotiate.setVisibility(View.GONE);
            }

            h.itemView.findViewById(R.id.btnNegotiate).setOnClickListener(v -> showTreatyNegotiation(cs));
            h.itemView.findViewById(R.id.btnPoker).setOnClickListener(v -> showPoker(cs));
        }

        @Override public int getItemCount() { return others.size(); }

        class VH extends RecyclerView.ViewHolder { VH(@NonNull View v) { super(v); } }
    }

    private void showPoker(CountryState cs) {
        final long[] bet = {2_000_000L};
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 24, 40, 24);
        final SeekBar bar = new SeekBar(getContext());
        bar.setMax(9); bar.setProgress(1);
        final TextView readout = new TextView(getContext());
        Runnable upd = () -> {
            bet[0] = (bar.getProgress() + 1) * 1_000_000L;
            readout.setText("Stake: $" + (bet[0] / 1_000_000) + "M\n\nHonest play: 55% win (×1)\nBluff: 40% win (×2 payout, bigger relation risk)");
        };
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean u) { upd.run(); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        TextView t = new TextView(getContext());
        t.setText("High-stakes diplomacy with " + cs.country.name + ". Set your stake:");
        box.addView(t); box.addView(bar); box.addView(readout);
        upd.run();
        new AlertDialog.Builder(requireContext())
                .setTitle("🃏 Diplomatic Poker")
                .setView(box)
                .setPositiveButton("Play Safe", (d, w) -> vm.diplomaticPoker(cs.country.id, bet[0], false))
                .setNeutralButton("BLUFF", (d, w) -> vm.diplomaticPoker(cs.country.id, bet[0], true))
                .setNegativeButton("Fold", null)
                .show();
    }

    private void showTreatyNegotiation(CountryState cs) {
        final TreatyType[] types = TreatyType.values();
        final int[] typeIdx = {0};
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 24, 40, 24);
        final TextView typeLabel = new TextView(getContext());
        Button cycleType = new Button(getContext());
        cycleType.setAllCaps(false);
        final SeekBar sweet = new SeekBar(getContext());
        sweet.setMax(10); sweet.setProgress(0);
        final TextView readout = new TextView(getContext());
        Runnable upd = () -> {
            int chance = vm.treatyAcceptChance(cs.country.id, sweet.getProgress());
            typeLabel.setText("Treaty type: " + types[typeIdx[0]]);
            cycleType.setText("◄ change type ►");
            readout.setText("Sweetener: $" + sweet.getProgress() + "M\n\n🕊 Acceptance likelihood: " + chance + "%");
        };
        cycleType.setOnClickListener(view -> { typeIdx[0] = (typeIdx[0] + 1) % types.length; upd.run(); });
        sweet.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean u) { upd.run(); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        TextView title = new TextView(getContext());
        title.setText("Negotiate with " + cs.country.name + ":");
        box.addView(title); box.addView(typeLabel); box.addView(cycleType);
        box.addView(sweet); box.addView(readout);
        upd.run();
        new AlertDialog.Builder(requireContext())
                .setTitle("🕊 Treaty Negotiation Table")
                .setView(box)
                .setPositiveButton("Propose", (d, w) ->
                        vm.negotiateTreaty(cs.country.id, types[typeIdx[0]], sweet.getProgress()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAidNegotiation(CountryState cs) {
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 24, 40, 24);
        final SeekBar bar = new SeekBar(getContext());
        bar.setMax(9); // maps to $1M..$10M
        bar.setProgress(2);
        final TextView readout = new TextView(getContext());
        Runnable update = () -> {
            int amt = bar.getProgress() + 1;
            readout.setText("Aid: $" + amt + "M  →  +" + (amt * 3) + " relations\n(current relations boost preview)");
        };
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean u) { update.run(); }
            public void onStartTrackingTouch(SeekBar sb) {}
            public void onStopTrackingTouch(SeekBar sb) {}
        });
        TextView label = new TextView(getContext());
        label.setText("Drag to choose aid for " + cs.country.name + ":");
        box.addView(label);
        box.addView(bar);
        box.addView(readout);
        update.run();
        new AlertDialog.Builder(requireContext())
                .setTitle("🤝 Foreign Aid Negotiation")
                .setView(box)
                .setPositiveButton("Send Aid", (d, w) ->
                        vm.sendForeignAidAmount(cs.country.id, (bar.getProgress() + 1) * 1_000_000L))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
