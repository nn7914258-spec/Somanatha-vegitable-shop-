package com.somannth.pae.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.somannth.pae.R;
import com.somannth.pae.data.FirebaseRepository;
import com.somannth.pae.model.VegCalculation;
import com.somannth.pae.util.FormatUtils;
import com.somannth.pae.util.ToastHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Vegetable Profit / Loss Calculator reproducing the exact light-green UI,
 * live gradient profit/loss card, summary tiles, and Firebase Realtime Database sync.
 */
public class VegCalculatorActivity extends AppCompatActivity {

    private FirebaseRepository firebaseRepo;
    private TextView toastBanner;

    private EditText etVegName, etPurchaseCost, etQuantity, etSellingRate;
    private TextView tvFormMsg;
    private LinearLayout liveResultCard;
    private TextView tvResultTitle, tvResultTag, tvNetAmount, tvResultSub, tvPurchaseRate, tvPerKg;
    private TextView tvTotalInvestment, tvTotalSales, tvTotalProfit, tvTotalLoss;
    private TextView tvEmpty;
    private LinearLayout historyContainer;

    private List<VegCalculation> calculations = new ArrayList<>();
    private String editingId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_veg_calculator);

        firebaseRepo = new FirebaseRepository();
        toastBanner = findViewById(R.id.toastBanner);

        etVegName = findViewById(R.id.etVegName);
        etPurchaseCost = findViewById(R.id.etPurchaseCost);
        etQuantity = findViewById(R.id.etQuantity);
        etSellingRate = findViewById(R.id.etSellingRate);
        tvFormMsg = findViewById(R.id.tvVegFormMsg);
        liveResultCard = findViewById(R.id.vegLiveResult);
        tvResultTitle = findViewById(R.id.tvVegResultTitle);
        tvResultTag = findViewById(R.id.tvVegResultTag);
        tvNetAmount = findViewById(R.id.tvVegNetAmount);
        tvResultSub = findViewById(R.id.tvVegResultSub);
        tvPurchaseRate = findViewById(R.id.tvPurchaseRate);
        tvPerKg = findViewById(R.id.tvPerKg);
        tvTotalInvestment = findViewById(R.id.tvTotalInvestment);
        tvTotalSales = findViewById(R.id.tvTotalSales);
        tvTotalProfit = findViewById(R.id.tvTotalProfit);
        tvTotalLoss = findViewById(R.id.tvTotalLoss);
        tvEmpty = findViewById(R.id.tvVegEmpty);
        historyContainer = findViewById(R.id.vegHistoryContainer);

        findViewById(R.id.btnVegBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnVegCalculate).setOnClickListener(v -> calculateVeg());
        findViewById(R.id.btnVegClear).setOnClickListener(v -> clearForm());
        findViewById(R.id.btnVegSave).setOnClickListener(v -> saveCalculation());
        findViewById(R.id.btnVegDeleteAll).setOnClickListener(v -> deleteAllCalculations());

        loadVegData();
    }

    private void loadVegData() {
        firebaseRepo.loadVegCalculations(new FirebaseRepository.VegListCallback() {
            @Override
            public void onLoaded(List<VegCalculation> items) {
                calculations = items;
                renderHistory();
                updateSummary();
            }

            @Override
            public void onError(String message) {
                renderHistory();
                updateSummary();
            }
        });
    }

    private void showMsg(String text, boolean isError) {
        if (text == null || text.isEmpty()) {
            tvFormMsg.setVisibility(View.GONE);
            return;
        }
        tvFormMsg.setText(text);
        tvFormMsg.setTextColor(ContextCompat.getColor(this, isError ? R.color.veg_red : R.color.veg_title));
        tvFormMsg.setVisibility(View.VISIBLE);
    }

    private double parsePositive(EditText field) {
        String raw = field.getText().toString().trim();
        if (raw.isEmpty()) {
            return -1;
        }
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private VegCalculation calculateVeg() {
        String name = etVegName.getText().toString().trim();
        double cost = parsePositive(etPurchaseCost);
        double qty = parsePositive(etQuantity);
        double sellingRate = parsePositive(etSellingRate);

        if (name.isEmpty()) {
            showMsg("Enter vegetable name.", true);
            return null;
        }
        if (!(cost > 0)) {
            showMsg("Enter valid purchase cost.", true);
            return null;
        }
        if (!(qty > 0)) {
            showMsg("Enter valid quantity.", true);
            return null;
        }
        if (!(sellingRate > 0)) {
            showMsg("Enter valid selling price per kg.", true);
            return null;
        }

        double purchaseRate = cost / qty;
        double totalSale = sellingRate * qty;
        double profit = totalSale - cost;
        double profitPerKg = profit / qty;
        double profitPct = (profit / cost) * 100.0;
        double loss = profit >= 0 ? 0.0 : Math.abs(profit);

        long now = System.currentTimeMillis();
        long createdAt = now;
        String id = editingId != null ? editingId : now + "_" + UUID.randomUUID().toString().substring(0, 7);
        if (editingId != null) {
            for (VegCalculation existing : calculations) {
                if (editingId.equals(existing.getId())) {
                    createdAt = existing.getCreatedAt();
                    break;
                }
            }
        }

        VegCalculation calc = new VegCalculation();
        calc.setId(id);
        calc.setName(name);
        calc.setPurchaseCost(cost);
        calc.setQuantity(qty);
        calc.setSellingRate(sellingRate);
        calc.setPurchaseRate(purchaseRate);
        calc.setTotalSale(totalSale);
        calc.setProfit(profit);
        calc.setProfitPerKg(profitPerKg);
        calc.setProfitPercentage(profitPct);
        calc.setLoss(loss);
        calc.setCreatedAt(createdAt);
        calc.setUpdatedAt(now);

        renderLiveResult(calc);
        showMsg(profit >= 0 ? "Calculation completed successfully." : "Loss calculated successfully.", false);
        return calc;
    }

    private void renderLiveResult(VegCalculation r) {
        liveResultCard.setVisibility(View.VISIBLE);
        boolean isProfit = r.getProfit() >= 0;
        liveResultCard.setBackgroundResource(
                isProfit ? R.drawable.bg_veg_result_profit : R.drawable.bg_veg_result_loss
        );
        tvResultTitle.setText(isProfit ? "NET PROFIT" : "NET LOSS");
        tvResultTag.setText(isProfit ? "Profit" : "Loss");
        tvNetAmount.setText("₹" + FormatUtils.formatInr(isProfit ? r.getProfit() : r.getLoss()));
        tvResultSub.setText("🌿 Vegetable: " + r.getName()
                + " | Purchase: ₹" + FormatUtils.formatInr(r.getPurchaseCost())
                + " | Quantity: " + FormatUtils.formatInr(r.getQuantity()) + " Kg"
                + " | Selling: ₹" + FormatUtils.formatInr(r.getSellingRate()) + "/Kg");
        tvPurchaseRate.setText("₹" + FormatUtils.formatInr(r.getPurchaseRate()) + " / Kg");
        tvPerKg.setText("₹" + FormatUtils.formatInr(r.getProfitPerKg()) + " / Kg");
        tvPerKg.setTextColor(ContextCompat.getColor(this, isProfit ? R.color.veg_purple : R.color.veg_red));

        tvTotalInvestment.setText("₹" + FormatUtils.formatInr(r.getPurchaseCost()));
        tvTotalSales.setText("₹" + FormatUtils.formatInr(r.getTotalSale()));
        tvTotalProfit.setText("₹" + FormatUtils.formatInr(Math.max(0, r.getProfit())));
        tvTotalLoss.setText("₹" + FormatUtils.formatInr(Math.max(0, -r.getProfit())));
    }

    private void saveCalculation() {
        VegCalculation result = calculateVeg();
        if (result == null) {
            return;
        }
        int existingIndex = -1;
        for (int i = 0; i < calculations.size(); i++) {
            if (result.getId().equals(calculations.get(i).getId())) {
                existingIndex = i;
                break;
            }
        }
        if (existingIndex >= 0) {
            calculations.set(existingIndex, result);
        } else {
            calculations.add(0, result);
        }

        firebaseRepo.saveVegCalculations(calculations, new FirebaseRepository.SimpleCallback() {
            @Override
            public void onSuccess() {
                editingId = null;
                renderHistory();
                updateSummary();
                showMsg("Calculation saved to Firebase.", false);
                ToastHelper.show(toastBanner, "Calculation saved");
            }

            @Override
            public void onError(String message) {
                showMsg(message != null ? message : "Please login first.", true);
            }
        });
    }

    private void editCalculation(VegCalculation item) {
        editingId = item.getId();
        etVegName.setText(item.getName());
        etPurchaseCost.setText(FormatUtils.formatPlainNumber(item.getPurchaseCost()));
        etQuantity.setText(FormatUtils.formatPlainNumber(item.getQuantity()));
        etSellingRate.setText(FormatUtils.formatPlainNumber(item.getSellingRate()));
        calculateVeg();
    }

    private void deleteCalculation(VegCalculation item) {
        if (firebaseRepo.getCurrentUser() == null) {
            showMsg("Login required.", true);
            return;
        }
        List<VegCalculation> updated = new ArrayList<>();
        for (VegCalculation c : calculations) {
            if (!c.getId().equals(item.getId())) {
                updated.add(c);
            }
        }
        calculations = updated;
        firebaseRepo.saveVegCalculations(calculations, new FirebaseRepository.SimpleCallback() {
            @Override
            public void onSuccess() {
                renderHistory();
                updateSummary();
                if (item.getId().equals(editingId)) {
                    clearForm();
                }
                showMsg("Calculation deleted.", false);
            }

            @Override
            public void onError(String message) {
                showMsg("Delete failed.", true);
            }
        });
    }

    private void deleteAllCalculations() {
        if (firebaseRepo.getCurrentUser() == null) {
            showMsg("Login required.", true);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Delete All")
                .setMessage("Delete all saved calculations?")
                .setPositiveButton("Delete All", (dialog, which) -> {
                    calculations.clear();
                    editingId = null;
                    firebaseRepo.saveVegCalculations(calculations, new FirebaseRepository.SimpleCallback() {
                        @Override
                        public void onSuccess() {
                            renderHistory();
                            updateSummary();
                            clearForm();
                            showMsg("All calculations deleted.", false);
                        }

                        @Override
                        public void onError(String message) {
                            showMsg("Delete failed.", true);
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void renderHistory() {
        historyContainer.removeAllViews();
        if (calculations.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvEmpty.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (VegCalculation item : calculations) {
            View row = inflater.inflate(R.layout.item_veg_history, historyContainer, false);
            TextView tvName = row.findViewById(R.id.tvVegItemName);
            TextView tvMeta = row.findViewById(R.id.tvVegItemMeta);
            TextView tvPL = row.findViewById(R.id.tvVegItemProfitLoss);
            TextView tvDate = row.findViewById(R.id.tvVegItemDate);
            TextView chipRate = row.findViewById(R.id.chipPurchaseRate);
            TextView chipSale = row.findViewById(R.id.chipSale);
            TextView chipPerKg = row.findViewById(R.id.chipProfitPerKg);
            TextView chipPct = row.findViewById(R.id.chipProfitPercent);

            boolean isProfit = item.getProfit() >= 0;
            tvName.setText(item.getName());
            tvMeta.setText("Purchase: ₹" + FormatUtils.formatInr(item.getPurchaseCost())
                    + " • Qty: " + FormatUtils.formatInr(item.getQuantity()) + " Kg"
                    + " • Selling: ₹" + FormatUtils.formatInr(item.getSellingRate()) + "/Kg");
            tvPL.setText((isProfit ? "Profit: ₹" : "Loss: ₹")
                    + FormatUtils.formatInr(isProfit ? item.getProfit() : item.getLoss()));
            tvPL.setTextColor(ContextCompat.getColor(this, isProfit ? R.color.veg_green : R.color.veg_red));
            tvDate.setText(FormatUtils.formatDateTime(item.getCreatedAt()));

            chipRate.setText("Purchase Rate: ₹" + FormatUtils.formatInr(item.getPurchaseRate()) + "/Kg");
            chipSale.setText("Sale: ₹" + FormatUtils.formatInr(item.getTotalSale()));
            chipPerKg.setText("Profit/Kg: ₹" + FormatUtils.formatInr(item.getProfitPerKg()) + "/Kg");
            chipPct.setText("Profit %: " + FormatUtils.formatInr(item.getProfitPercentage()) + "%");

            row.findViewById(R.id.btnVegEditItem).setOnClickListener(v -> editCalculation(item));
            row.findViewById(R.id.btnVegDeleteItem).setOnClickListener(v -> deleteCalculation(item));

            historyContainer.addView(row);
        }
    }

    private void updateSummary() {
        double investment = 0, sales = 0, profit = 0, loss = 0;
        for (VegCalculation item : calculations) {
            investment += item.getPurchaseCost();
            sales += item.getTotalSale();
            profit += Math.max(0, item.getProfit());
            loss += Math.max(0, -item.getProfit());
        }
        tvTotalInvestment.setText("₹" + FormatUtils.formatInr(investment));
        tvTotalSales.setText("₹" + FormatUtils.formatInr(sales));
        tvTotalProfit.setText("₹" + FormatUtils.formatInr(profit));
        tvTotalLoss.setText("₹" + FormatUtils.formatInr(loss));
    }

    private void clearForm() {
        etVegName.setText("");
        etPurchaseCost.setText("");
        etQuantity.setText("");
        etSellingRate.setText("");
        editingId = null;
        liveResultCard.setVisibility(View.GONE);
        showMsg("", false);
    }
}
