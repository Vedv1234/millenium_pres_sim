package com.millenium.presidentsim.ui.screens;

import android.graphics.Typeface;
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

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.EventChoice;
import com.millenium.presidentsim.domain.model.GameEvent;
import com.millenium.presidentsim.ui.GameViewModel;
import com.millenium.presidentsim.ui.Money;

public class EventsFragment extends Fragment {

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_events, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        GameViewModel vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        LinearLayout col = v.findViewById(R.id.col);

        vm.state().observe(getViewLifecycleOwner(), state -> {
            col.removeAllViews();
            if (state == null || state.pendingEvents.isEmpty()) {
                TextView empty = new TextView(getContext());
                empty.setText("No pending events. Advance to the next turn to encounter new ones.");
                empty.setTextColor(0xB3FFFFFF);
                col.addView(empty);
                return;
            }
            for (GameEvent ev : state.pendingEvents) {
                LinearLayout card = new LinearLayout(getContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.bg_card);
                card.setPadding(24, 24, 24, 24);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = 12;
                col.addView(card, lp);

                TextView title = new TextView(getContext());
                title.setText(ev.title);
                title.setTextColor(0xFFFFFFFF);
                title.setTypeface(title.getTypeface(), Typeface.BOLD);
                title.setTextSize(16);
                card.addView(title);

                TextView body = new TextView(getContext());
                body.setText(ev.body);
                body.setTextColor(0xB3FFFFFF);
                body.setPadding(0, 8, 0, 12);
                card.addView(body);

                for (int idx = 0; idx < ev.choices.size(); idx++) {
                    EventChoice ch = ev.choices.get(idx);
                    Button b = new Button(getContext());
                    StringBuilder desc = new StringBuilder(ch.label);
                    if (ch.treasuryDelta != 0) desc.append("  [").append(Money.format(ch.treasuryDelta)).append("]");
                    if (ch.approvalDelta != 0) desc.append("  [").append(signed(ch.approvalDelta)).append(" approval]");
                    if (ch.militaryDelta != 0) desc.append("  [").append(signed(ch.militaryDelta)).append(" mil]");
                    if (ch.relationDeltaAll != 0) desc.append("  [global relations ").append(signed(ch.relationDeltaAll)).append("]");
                    b.setText(desc.toString());
                    final int choiceIndex = idx;
                    b.setOnClickListener(view -> vm.resolveEvent(ev.id, choiceIndex));
                    card.addView(b);
                }
            }
        });
    }

    private static String signed(int n) { return (n > 0 ? "+" : "") + n; }
}
