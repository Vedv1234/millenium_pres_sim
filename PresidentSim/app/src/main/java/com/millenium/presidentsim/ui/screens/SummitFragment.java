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

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.Summit;
import com.millenium.presidentsim.domain.model.SummitTopic;
import com.millenium.presidentsim.ui.GameViewModel;

public class SummitFragment extends Fragment {

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_summit, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        GameViewModel vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        LinearLayout topicCol = v.findViewById(R.id.topicButtons);
        LinearLayout history = v.findViewById(R.id.history);

        for (SummitTopic topic : SummitTopic.values()) {
            Button b = new Button(getContext());
            b.setText("Host: " + topic.label);
            b.setOnClickListener(view -> vm.summit(topic));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = 8;
            topicCol.addView(b, lp);
        }

        vm.state().observe(getViewLifecycleOwner(), state -> {
            if (state == null) return;
            history.removeAllViews();
            if (state.summits.isEmpty()) {
                TextView empty = new TextView(getContext());
                empty.setText("(no summits yet)");
                empty.setTextColor(0xB3FFFFFF);
                history.addView(empty);
                return;
            }
            for (Summit summit : state.summits) {
                LinearLayout row = new LinearLayout(getContext());
                row.setOrientation(LinearLayout.VERTICAL);
                row.setBackgroundResource(R.drawable.bg_card);
                row.setPadding(20, 20, 20, 20);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = 10;
                history.addView(row, lp);

                TextView title = new TextView(getContext());
                title.setText(summit.topic.label + " (month " + summit.monthHeld + ")");
                title.setTextColor(0xFFFFFFFF);
                title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
                row.addView(title);

                TextView sub = new TextView(getContext());
                sub.setText("Attendees: " + summit.attendees.size()
                    + (summit.resolved
                        ? (" • " + (Boolean.TRUE.equals(summit.passed) ? "PASSED" : "FAILED"))
                        : " • Awaiting vote"));
                sub.setTextColor(0xB3FFFFFF);
                row.addView(sub);

                if (!summit.resolved) {
                    LinearLayout btnRow = new LinearLayout(getContext());
                    btnRow.setOrientation(LinearLayout.HORIZONTAL);
                    Button yes = new Button(getContext());
                    yes.setText("Vote YES");
                    yes.setOnClickListener(view -> vm.voteSummit(summit.id, true));
                    Button no = new Button(getContext());
                    no.setText("Vote NO");
                    no.setOnClickListener(view -> vm.voteSummit(summit.id, false));
                    btnRow.addView(yes);
                    btnRow.addView(no);
                    row.addView(btnRow);
                }
            }
        });
    }
}
