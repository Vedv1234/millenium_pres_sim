package com.millenium.presidentsim.ui;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.millenium.presidentsim.R;
import com.millenium.presidentsim.domain.model.GameState;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private GameViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_PresidentSim);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        vm = new ViewModelProvider(this).get(GameViewModel.class);

        NavHostFragment nav = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        NavController controller = nav.getNavController();

        // Toast plumbing — shows engine error messages / cloud sync status.
        vm.toast().observe(this, msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                vm.clearToast();
            }
        });

        // First-launch routing: if no save exists yet, send the user to country select.
        vm.state().observe(this, s -> {
            if (s == null && controller.getCurrentDestination() != null
                    && controller.getCurrentDestination().getId() == R.id.hudFragment) {
                controller.navigate(R.id.countryFragment);
            }
        });
    }
}
