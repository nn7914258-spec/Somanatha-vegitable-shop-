package com.somannth.pae.data;

import androidx.annotation.NonNull;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.somannth.pae.model.PaymentHistoryItem;
import com.somannth.pae.model.VegCalculation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Handles Firebase Authentication and Realtime Database operations using the exact schema
 * from the uploaded project:
 * - users/{uid}
 * - payment_history/{uid}
 * - veg_profit_history/{uid}
 */
public class FirebaseRepository {

    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    public interface HistoryCallback {
        void onLoaded(List<PaymentHistoryItem> items);
        void onError(String message);
    }

    public interface VegListCallback {
        void onLoaded(List<VegCalculation> items);
        void onError(String message);
    }

    public interface UserCheckCallback {
        void onResult(boolean disabled);
    }

    private final FirebaseAuth auth;
    private final DatabaseReference db;

    public FirebaseRepository() {
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseDatabase.getInstance().getReference();
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public void signOut() {
        auth.signOut();
    }

    public void login(String email, String password, SimpleCallback callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(e.getMessage() != null ? e.getMessage() : "Login failed"));
    }

    public void signup(String email, String password, SimpleCallback callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user != null) {
                        Map<String, Object> profile = new HashMap<>();
                        profile.put("email", user.getEmail() != null ? user.getEmail() : email);
                        profile.put("disabled", false);
                        profile.put("timestamp", System.currentTimeMillis());
                        profile.put("createdAt", System.currentTimeMillis());
                        profile.put("updatedAt", System.currentTimeMillis());
                        db.child("users").child(user.getUid()).setValue(profile);
                    }
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage() != null ? e.getMessage() : "Signup failed"));
    }

    public void sendPasswordReset(String email, SimpleCallback callback) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(e.getMessage() != null ? e.getMessage() : "Reset failed"));
    }

    public void reauthenticate(String password, SimpleCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            callback.onError("Login required first");
            return;
        }
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), password);
        user.reauthenticate(credential)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError("Wrong password. Access denied"));
    }

    public void syncUserProfileAndCheckDisabled(UserCheckCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onResult(false);
            return;
        }
        DatabaseReference userRef = db.child("users").child(user.getUid());
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean disabled = Boolean.TRUE.equals(snapshot.child("disabled").getValue(Boolean.class));
                Long existingCreated = snapshot.child("createdAt").getValue(Long.class);
                long now = System.currentTimeMillis();
                Map<String, Object> updates = new HashMap<>();
                updates.put("email", user.getEmail() != null ? user.getEmail() : "");
                updates.put("disabled", disabled);
                updates.put("updatedAt", now);
                updates.put("createdAt", existingCreated != null ? existingCreated : now);
                userRef.updateChildren(updates);
                if (disabled) {
                    auth.signOut();
                }
                callback.onResult(disabled);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onResult(false);
            }
        });
    }

    public void pushPaymentHistory(PaymentHistoryItem item, SimpleCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onError("Not logged in");
            return;
        }
        db.child("payment_history").child(user.getUid()).push().setValue(item)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(e.getMessage() != null ? e.getMessage() : "Cloud sync failed"));
    }

    public void fetchMergedPaymentHistory(List<PaymentHistoryItem> localItems, HistoryCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            List<PaymentHistoryItem> sorted = new ArrayList<>(localItems);
            Collections.sort(sorted, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
            callback.onLoaded(sorted);
            return;
        }
        db.child("payment_history").child(user.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<PaymentHistoryItem> merged = new ArrayList<>();
                Set<String> seenLocalIds = new HashSet<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    PaymentHistoryItem item = child.getValue(PaymentHistoryItem.class);
                    if (item != null) {
                        item.setKey(child.getKey());
                        merged.add(item);
                        if (item.getLocal_id() != null && !item.getLocal_id().isEmpty()) {
                            seenLocalIds.add(item.getLocal_id());
                        }
                    }
                }

                for (PaymentHistoryItem local : localItems) {
                    String lid = local.getLocal_id();
                    if (lid == null || lid.isEmpty() || !seenLocalIds.contains(lid)) {
                        merged.add(local);
                    }
                }

                Collections.sort(merged, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                callback.onLoaded(merged);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    public void deletePaymentHistory(String key, SimpleCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || key == null || key.startsWith("local-")) {
            callback.onSuccess();
            return;
        }
        db.child("payment_history").child(user.getUid()).child(key).removeValue()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(e.getMessage() != null ? e.getMessage() : "Delete failed"));
    }

    public void loadVegCalculations(VegListCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onLoaded(new ArrayList<>());
            return;
        }
        db.child("veg_profit_history").child(user.getUid()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<VegCalculation> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    VegCalculation calc = child.getValue(VegCalculation.class);
                    if (calc != null) {
                        if (calc.getId() == null || calc.getId().isEmpty()) {
                            calc.setId(child.getKey());
                        }
                        list.add(calc);
                    }
                }
                Collections.sort(list, (a, b) -> Long.compare(b.getUpdatedAt(), a.getUpdatedAt()));
                callback.onLoaded(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    public void saveVegCalculations(List<VegCalculation> list, SimpleCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onError("Please login first.");
            return;
        }
        Map<String, Object> map = new HashMap<>();
        for (VegCalculation item : list) {
            if (item.getId() != null) {
                map.put(item.getId(), item);
            }
        }
        db.child("veg_profit_history").child(user.getUid()).setValue(map)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(e.getMessage() != null ? e.getMessage() : "Save failed"));
    }
}
