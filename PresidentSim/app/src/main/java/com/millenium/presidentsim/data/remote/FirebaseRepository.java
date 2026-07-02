package com.millenium.presidentsim.data.remote;

import androidx.annotation.NonNull;

import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.millenium.presidentsim.data.repo.SaveRepository;
import com.millenium.presidentsim.domain.model.GameState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Spark-plan safe wrapper around Firebase Auth + Firestore.
 *
 * What we use (free on Spark):
 *   - Anonymous sign-in (no Google account required)
 *   - One Firestore document per save under users/{uid}/saves/{saveId}
 *
 * What we deliberately avoid (would require Blaze / paid plan):
 *   - Cloud Functions
 *   - Outbound network calls from the server side
 *   - Cloud Storage above the free quota
 *
 * Uploads and downloads are manual (driven by user button taps) so that
 * Spark's daily read/write quotas (~50k reads, ~20k writes/day) are never approached.
 */
@Singleton
public class FirebaseRepository {

    public interface Callback<T> {
        void onResult(T value, String error);
    }

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final SaveRepository saveRepo;

    @Inject
    public FirebaseRepository(FirebaseAuth auth, FirebaseFirestore db, SaveRepository saveRepo) {
        this.auth = auth;
        this.db = db;
        this.saveRepo = saveRepo;
    }

    private void ensureSignedIn(@NonNull Callback<String> cb) {
        if (auth.getCurrentUser() != null) {
            cb.onResult(auth.getCurrentUser().getUid(), null);
            return;
        }
        auth.signInAnonymously()
            .addOnSuccessListener(result -> {
                AuthResult r = result;
                cb.onResult(r.getUser() != null ? r.getUser().getUid() : null, null);
            })
            .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
    }

    public void upload(GameState state, @NonNull Callback<Void> cb) {
        ensureSignedIn((uid, err) -> {
            if (uid == null) { cb.onResult(null, err); return; }
            Map<String, Object> payload = new HashMap<>();
            payload.put("saveId", state.saveId);
            payload.put("playerCountryId", state.playerCountryId);
            payload.put("month", state.month);
            payload.put("updatedAt", System.currentTimeMillis());
            payload.put("json", saveRepo.exportJson(state));
            db.collection("users").document(uid)
                .collection("saves").document(state.saveId)
                .set(payload)
                .addOnSuccessListener(v -> cb.onResult(null, null))
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
        });
    }

    public void listCloudSaves(@NonNull Callback<List<CloudSaveSummary>> cb) {
        ensureSignedIn((uid, err) -> {
            if (uid == null) { cb.onResult(null, err); return; }
            db.collection("users").document(uid)
                .collection("saves")
                .get()
                .addOnSuccessListener(snap -> {
                    List<CloudSaveSummary> out = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        CloudSaveSummary cs = new CloudSaveSummary();
                        cs.saveId = d.getString("saveId");
                        if (cs.saveId == null) cs.saveId = d.getId();
                        cs.playerCountryId = d.getString("playerCountryId");
                        Long m = d.getLong("month");
                        cs.month = m == null ? 0 : m.intValue();
                        Long u = d.getLong("updatedAt");
                        cs.updatedAt = u == null ? 0 : u;
                        out.add(cs);
                    }
                    cb.onResult(out, null);
                })
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
        });
    }

    public void download(String saveId, @NonNull Callback<GameState> cb) {
        ensureSignedIn((uid, err) -> {
            if (uid == null) { cb.onResult(null, err); return; }
            db.collection("users").document(uid)
                .collection("saves").document(saveId)
                .get()
                .addOnSuccessListener(doc -> {
                    String json = doc.getString("json");
                    if (json == null) { cb.onResult(null, "Not found"); return; }
                    cb.onResult(saveRepo.importJson(json), null);
                })
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
        });
    }

    public void deleteCloud(String saveId, @NonNull Callback<Void> cb) {
        ensureSignedIn((uid, err) -> {
            if (uid == null) { cb.onResult(null, err); return; }
            db.collection("users").document(uid)
                .collection("saves").document(saveId).delete()
                .addOnSuccessListener(v -> cb.onResult(null, null))
                .addOnFailureListener(e -> cb.onResult(null, e.getMessage()));
        });
    }
}
