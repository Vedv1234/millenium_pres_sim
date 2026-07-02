package com.millenium.presidentsim.data.repo;

import com.google.gson.Gson;
import com.millenium.presidentsim.data.local.SaveDao;
import com.millenium.presidentsim.data.local.SaveEntity;
import com.millenium.presidentsim.domain.model.GameState;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class SaveRepository {

    private final SaveDao dao;
    private final Gson gson = new Gson();
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    @Inject
    public SaveRepository(SaveDao dao) { this.dao = dao; }

    /** Loads the most recently saved game synchronously — called from a background thread. */
    public GameState loadLatestBlocking() {
        SaveEntity e = dao.latest();
        if (e == null) return null;
        return gson.fromJson(e.json, GameState.class);
    }

    public GameState loadBlocking(String saveId) {
        SaveEntity e = dao.get(saveId);
        if (e == null) return null;
        return gson.fromJson(e.json, GameState.class);
    }

    /** Fire-and-forget save on a background thread. Auto-saves after every turn. */
    public void save(GameState state) {
        SaveEntity e = new SaveEntity();
        e.saveId = state.saveId;
        e.playerCountryId = state.playerCountryId;
        e.month = state.month;
        e.updatedAt = System.currentTimeMillis();
        e.json = gson.toJson(state);
        io.execute(() -> dao.upsert(e));
    }

    public void delete(String saveId) {
        io.execute(() -> dao.delete(saveId));
    }

    public String exportJson(GameState s) { return gson.toJson(s); }
    public GameState importJson(String json) { return gson.fromJson(json, GameState.class); }
}
