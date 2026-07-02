package com.millenium.presidentsim.ui.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.data.remote.CloudSaveSummary;
import com.millenium.presidentsim.domain.model.Achievement;
import com.millenium.presidentsim.domain.model.AchievementId;
import com.millenium.presidentsim.domain.model.Loan;
import com.millenium.presidentsim.ui.GameViewModel;
import com.millenium.presidentsim.ui.Money;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class SettingsFragment extends Fragment {

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_settings, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        GameViewModel vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        LinearLayout cloudList = v.findViewById(R.id.cloudList);

        v.findViewById(R.id.btnUpload).setOnClickListener(view -> vm.uploadCloud(null));

        v.findViewById(R.id.btnList).setOnClickListener(view -> vm.listCloud((list, err) -> {
            requireActivity().runOnUiThread(() -> {
                cloudList.removeAllViews();
                if (err != null) {
                    TextView t = new TextView(getContext());
                    t.setText("Error: " + err);
                    t.setTextColor(0xFFFF7B7B);
                    cloudList.addView(t);
                    return;
                }
                if (list == null || list.isEmpty()) {
                    TextView t = new TextView(getContext());
                    t.setText("(no cloud saves)");
                    t.setTextColor(0xB3FFFFFF);
                    cloudList.addView(t);
                    return;
                }
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
                for (CloudSaveSummary cs : list) {
                    LinearLayout row = new LinearLayout(getContext());
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setBackgroundResource(R.drawable.bg_card);
                    row.setPadding(20, 20, 20, 20);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.topMargin = 8;
                    cloudList.addView(row, lp);

                    TextView info = new TextView(getContext());
                    info.setText(cs.playerCountryId + " • mo " + cs.month
                            + "\n" + sdf.format(new Date(cs.updatedAt)));
                    info.setTextColor(0xFFFFFFFF);
                    LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
                    row.addView(info, ip);

                    Button load = new Button(getContext());
                    load.setText("Load");
                    load.setOnClickListener(view2 -> vm.downloadCloud(cs.saveId, null));
                    row.addView(load);
                }
            });
        }));

        Button reset = v.findViewById(R.id.btnReset);
        reset.setOnClickListener(view ->
            NavHostFragment.findNavController(this).navigate(R.id.countryFragment));

        v.findViewById(R.id.btnLoan).setOnClickListener(view -> vm.takeLoan());
        v.findViewById(R.id.btnRankings).setOnClickListener(view ->
            NavHostFragment.findNavController(this).navigate(R.id.rankingsFragment));

        TextView loanInfo = v.findViewById(R.id.loanInfo);
        LinearLayout achievementsList = v.findViewById(R.id.achievementsList);

        vm.state().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            long outstanding = 0;
            for (Loan l : state.loans) outstanding += l.remainingPrincipal;
            loanInfo.setText("Outstanding debt: " + Money.format(outstanding)
                    + "  •  Active loans: " + state.loans.size() + " / 5");

            achievementsList.removeAllViews();
            Set<AchievementId> unlocked = new HashSet<>();
            for (Achievement a : state.achievements) unlocked.add(a.id);
            for (AchievementId id : AchievementId.values()) {
                TextView t = new TextView(getContext());
                boolean has = unlocked.contains(id);
                t.setText((has ? "★ " : "☆ ") + id.title + " — " + id.description);
                t.setTextColor(has ? 0xFFD4AF37 : 0xFF888888);
                t.setPadding(0, 4, 0, 4);
                achievementsList.addView(t);
            }
        });
    }
}
