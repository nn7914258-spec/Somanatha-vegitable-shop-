package com.somannth.pae.model;

import com.google.firebase.database.Exclude;
import com.google.firebase.database.PropertyName;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Represents a generated UPI payment request saved locally and in Firebase Realtime Database.
 * Field names match the original Firebase schema under payment_history/{uid}.
 */
public class PaymentHistoryItem {
    private String key;
    private String local_id;
    private String upi_id;
    private String amount;
    private long timestamp;
    private String account_label;
    private String bank_name;
    private int upi_slot;
    private String qr_color;
    private String reference_number;
    private String payment_message;

    public PaymentHistoryItem() {
        // Required default constructor for Firebase Realtime Database
    }

    @Exclude
    public String getKey() {
        return key;
    }

    @Exclude
    public void setKey(String key) {
        this.key = key;
    }

    @PropertyName("local_id")
    public String getLocal_id() {
        return local_id;
    }

    @PropertyName("local_id")
    public void setLocal_id(String local_id) {
        this.local_id = local_id;
    }

    @PropertyName("upi_id")
    public String getUpi_id() {
        return upi_id;
    }

    @PropertyName("upi_id")
    public void setUpi_id(String upi_id) {
        this.upi_id = upi_id;
    }

    @PropertyName("amount")
    public String getAmount() {
        return amount;
    }

    @PropertyName("amount")
    public void setAmount(String amount) {
        this.amount = amount;
    }

    @PropertyName("timestamp")
    public long getTimestamp() {
        return timestamp;
    }

    @PropertyName("timestamp")
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    @PropertyName("account_label")
    public String getAccount_label() {
        return account_label;
    }

    @PropertyName("account_label")
    public void setAccount_label(String account_label) {
        this.account_label = account_label;
    }

    @PropertyName("bank_name")
    public String getBank_name() {
        return bank_name;
    }

    @PropertyName("bank_name")
    public void setBank_name(String bank_name) {
        this.bank_name = bank_name;
    }

    @PropertyName("upi_slot")
    public int getUpi_slot() {
        return upi_slot;
    }

    @PropertyName("upi_slot")
    public void setUpi_slot(int upi_slot) {
        this.upi_slot = upi_slot;
    }

    @PropertyName("qr_color")
    public String getQr_color() {
        return qr_color;
    }

    @PropertyName("qr_color")
    public void setQr_color(String qr_color) {
        this.qr_color = qr_color;
    }

    @PropertyName("reference_number")
    public String getReference_number() {
        return reference_number;
    }

    @PropertyName("reference_number")
    public void setReference_number(String reference_number) {
        this.reference_number = reference_number;
    }

    @PropertyName("payment_message")
    public String getPayment_message() {
        return payment_message;
    }

    @PropertyName("payment_message")
    public void setPayment_message(String payment_message) {
        this.payment_message = payment_message;
    }

    public double getAmountValue() {
        if (amount == null || amount.trim().isEmpty()) {
            return 0.0;
        }
        try {
            return Double.parseDouble(amount.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public JSONObject toJson() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("local_id", local_id != null ? local_id : "");
            obj.put("upi_id", upi_id != null ? upi_id : "");
            obj.put("amount", amount != null ? amount : "0");
            obj.put("timestamp", timestamp);
            obj.put("account_label", account_label != null ? account_label : "");
            obj.put("bank_name", bank_name != null ? bank_name : "");
            obj.put("upi_slot", upi_slot);
            obj.put("qr_color", qr_color != null ? qr_color : "#000000");
            obj.put("reference_number", reference_number != null ? reference_number : "");
            obj.put("payment_message", payment_message != null ? payment_message : "");
        } catch (JSONException ignored) {
        }
        return obj;
    }

    public static PaymentHistoryItem fromJson(JSONObject obj) {
        PaymentHistoryItem item = new PaymentHistoryItem();
        item.setLocal_id(obj.optString("local_id", ""));
        item.setUpi_id(obj.optString("upi_id", ""));
        item.setAmount(obj.optString("amount", "0"));
        item.setTimestamp(obj.optLong("timestamp", System.currentTimeMillis()));
        item.setAccount_label(obj.optString("account_label", ""));
        item.setBank_name(obj.optString("bank_name", ""));
        item.setUpi_slot(obj.optInt("upi_slot", 1));
        item.setQr_color(obj.optString("qr_color", "#000000"));
        item.setReference_number(obj.optString("reference_number", ""));
        item.setPayment_message(obj.optString("payment_message", ""));
        item.setKey(item.getLocal_id().isEmpty() ? "local-" + item.getTimestamp() : item.getLocal_id());
        return item;
    }
}
