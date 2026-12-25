package com.somannth.pae.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.somannth.pae.model.PaymentHistoryItem;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * SharedPreferences manager preserving every key and behavior of the original app's localStorage.
 */
public class PrefsManager {

    private static final String PREFS_NAME = "somanatha_pay_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_QR_COLOR_INDEX = "qr_color_index";
    private static final String KEY_QR_EXPIRY_TIME = "qr_expiry_time";
    private static final String KEY_CUSTOM_PAYMENT_MSG = "svs_custom_payment_message";
    private static final String KEY_AUTO_REFERENCE = "svs_auto_reference";
    private static final String KEY_LOCAL_HISTORY = "svs_payment_history_local";
    private static final String KEY_ACTIVE_SLOT = "svs_active_upi_slot";

    public static final String[] QR_COLORS = new String[]{
            "#000000", "#FF3D81", "#00E5FF", "#7C4DFF", "#10B981",
            "#F59E0B", "#EF4444", "#14B8A6", "#8B5CF6", "#EC4899"
    };

    private static final String[] DEFAULT_LABELS = new String[]{
            "", "Super.money", "PhonePe", "Google Pay", "Paytm", "BHIM UPI", "Amazon Pay"
    };

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isLightMode() {
        return "light".equals(prefs.getString(KEY_THEME_MODE, "dark"));
    }

    public void setLightMode(boolean light) {
        prefs.edit().putString(KEY_THEME_MODE, light ? "light" : "dark").apply();
    }

    public int getQrColorIndex() {
        return prefs.getInt(KEY_QR_COLOR_INDEX, 0);
    }

    public String getCurrentQrColor() {
        int idx = Math.abs(getQrColorIndex()) % QR_COLORS.length;
        return QR_COLORS[idx];
    }

    public String cycleQrColor() {
        int next = (getQrColorIndex() + 1) % QR_COLORS.length;
        prefs.edit().putInt(KEY_QR_COLOR_INDEX, next).apply();
        return QR_COLORS[next];
    }

    public int getActiveSlot() {
        int saved = prefs.getInt(KEY_ACTIVE_SLOT, 0);
        if (saved >= 1 && saved <= 6) {
            return saved;
        }
        return findFirstConfiguredOrDefaultSlot();
    }

    public void setActiveSlot(int slot) {
        if (slot >= 1 && slot <= 6) {
            prefs.edit().putInt(KEY_ACTIVE_SLOT, slot).apply();
        }
    }

    public int findFirstConfiguredOrDefaultSlot() {
        for (int i = 1; i <= 6; i++) {
            String upi = getUpiId(i);
            if (upi != null && !upi.trim().isEmpty()) {
                return i;
            }
        }
        return 1;
    }

    public String getSlotLabel(int slot) {
        String saved = prefs.getString("saved_label_slot_" + slot, "");
        if (saved == null || saved.trim().isEmpty()) {
            return (slot >= 1 && slot <= 6) ? DEFAULT_LABELS[slot] : "UPI " + slot;
        }
        return saved.trim();
    }

    public String getUpiId(int slot) {
        return prefs.getString("saved_upi_id_slot_" + slot, "").trim();
    }

    public String getBankName(int slot) {
        return prefs.getString("saved_bank_slot_" + slot, "").trim();
    }

    public void saveUpiSlot(int slot, String label, String upiId, String bankName) {
        prefs.edit()
                .putString("saved_label_slot_" + slot, label.trim())
                .putString("saved_upi_id_slot_" + slot, upiId.trim())
                .putString("saved_bank_slot_" + slot, bankName.trim())
                .apply();
    }

    public boolean isSlotVisible(int slot) {
        String key = "upi_slot_visible_" + slot;
        if (!prefs.contains(key)) {
            // Mirror original behavior: show configured slots; ensure slot 1 is always visible if none configured
            String upi = getUpiId(slot);
            if (!upi.isEmpty()) {
                return true;
            }
            return slot == 1 && !hasAnyConfiguredSlot();
        }
        return prefs.getBoolean(key, false);
    }

    public void setSlotVisible(int slot, boolean visible) {
        prefs.edit().putBoolean("upi_slot_visible_" + slot, visible).apply();
    }

    public boolean hasAnyConfiguredSlot() {
        for (int i = 1; i <= 6; i++) {
            if (!getUpiId(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public long getQrExpiryTime() {
        return prefs.getLong(KEY_QR_EXPIRY_TIME, 0L);
    }

    public void setQrExpiryTime(long epochMillis) {
        prefs.edit().putLong(KEY_QR_EXPIRY_TIME, epochMillis).apply();
    }

    public void clearQrExpiryTime() {
        prefs.edit().remove(KEY_QR_EXPIRY_TIME).apply();
    }

    public String getCustomPaymentMessage() {
        return prefs.getString(KEY_CUSTOM_PAYMENT_MSG, "").trim();
    }

    public void setCustomPaymentMessage(String msg) {
        prefs.edit().putString(KEY_CUSTOM_PAYMENT_MSG, msg != null ? msg.trim() : "").apply();
    }

    public boolean isAutoReferenceEnabled() {
        return prefs.getBoolean(KEY_AUTO_REFERENCE, true);
    }

    public void setAutoReferenceEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_REFERENCE, enabled).apply();
    }

    public String nextPaymentReference() {
        String day = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        String key = "svs_reference_counter_" + day;
        int next = prefs.getInt(key, 0) + 1;
        prefs.edit().putInt(key, next).apply();
        return String.format(Locale.US, "SVS-%s-%04d", day, next);
    }

    public List<PaymentHistoryItem> getLocalHistory() {
        List<PaymentHistoryItem> list = new ArrayList<>();
        String raw = prefs.getString(KEY_LOCAL_HISTORY, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj != null) {
                    list.add(PaymentHistoryItem.fromJson(obj));
                }
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    public void addLocalHistory(PaymentHistoryItem item) {
        List<PaymentHistoryItem> list = getLocalHistory();
        list.add(0, item);
        if (list.size() > 500) {
            list = list.subList(0, 500);
        }
        saveLocalHistory(list);
    }

    public void removeLocalHistory(String keyOrLocalId) {
        List<PaymentHistoryItem> current = getLocalHistory();
        List<PaymentHistoryItem> updated = new ArrayList<>();
        for (PaymentHistoryItem item : current) {
            String itemId = (item.getLocal_id() != null && !item.getLocal_id().isEmpty())
                    ? item.getLocal_id()
                    : "local-" + item.getTimestamp();
            if (!itemId.equals(keyOrLocalId)) {
                updated.add(item);
            }
        }
        saveLocalHistory(updated);
    }

    private void saveLocalHistory(List<PaymentHistoryItem> list) {
        JSONArray array = new JSONArray();
        for (PaymentHistoryItem item : list) {
            array.put(item.toJson());
        }
        prefs.edit().putString(KEY_LOCAL_HISTORY, array.toString()).apply();
    }
}
