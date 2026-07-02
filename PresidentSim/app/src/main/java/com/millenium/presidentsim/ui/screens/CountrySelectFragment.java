package com.millenium.presidentsim.ui.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.Country;
import com.millenium.presidentsim.domain.model.Difficulty;
import com.millenium.presidentsim.domain.model.Ideology;
import com.millenium.presidentsim.ui.GameViewModel;

import java.util.ArrayList;

import java.util.List;

public class CountrySelectFragment extends Fragment {

    private GameViewModel vm;
    private RadioGroup difficultyGroup;
    private Spinner ideologySpinner;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle s) {
        return i.inflate(R.layout.fragment_country_select, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        vm = new ViewModelProvider(requireActivity()).get(GameViewModel.class);
        difficultyGroup = v.findViewById(R.id.difficulty);
        ideologySpinner = v.findViewById(R.id.ideologySpinner);
        TextView ideoDesc = v.findViewById(R.id.ideologyDesc);

        ArrayList<String> labels = new ArrayList<>();
        for (Ideology id : Ideology.values()) labels.add(id.label);
        ArrayAdapter<String> sa = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, labels);
        ideologySpinner.setAdapter(sa);
        ideologySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View vv, int pos, long id) {
                ideoDesc.setText(Ideology.values()[pos].description);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        list.setAdapter(new Adapter(vm.countries()));
    }

    private Ideology selectedIdeology() {
        int pos = ideologySpinner.getSelectedItemPosition();
        if (pos < 0 || pos >= Ideology.values().length) return Ideology.DEMOCRACY;
        return Ideology.values()[pos];
    }

    private Difficulty selectedDifficulty() {
        int id = difficultyGroup.getCheckedRadioButtonId();
        if (id == R.id.diffEasy) return Difficulty.EASY;
        if (id == R.id.diffHard) return Difficulty.HARD;
        return Difficulty.NORMAL;
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private final List<Country> items;
        Adapter(List<Country> items) { this.items = items; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_country, parent, false);
            return new VH(row);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Country c = items.get(pos);
            ((android.widget.TextView) h.itemView.findViewById(R.id.flag)).setText(c.flagEmoji);
            ((android.widget.TextView) h.itemView.findViewById(R.id.name))
                .setText(c.name + " — pop " + (c.population / 1_000_000) + "M");
            ((android.widget.TextView) h.itemView.findViewById(R.id.tagline)).setText(c.tagline);
            h.itemView.setOnClickListener(view -> {
                vm.newGame(c.id, selectedDifficulty(), selectedIdeology());
                NavHostFragment.findNavController(CountrySelectFragment.this)
                    .navigate(R.id.action_country_to_hud);
            });
        }

        @Override public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder { VH(@NonNull View v) { super(v); } }
    }
}
