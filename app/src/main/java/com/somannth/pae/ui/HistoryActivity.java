package com.somannth.pae.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.somannth.pae.R;
import com.somannth.pae.data.FirebaseRepository;
import com.somannth.pae.data.PrefsManager;
import com.somannth.pae.model.PaymentHistoryItem;
import com.somannth.pae.util.FormatUtils;
import com.somannth.pae.util.ToastHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Payment History screen displaying 6 tappable UPI summary cards, slot filtering,
 * cloud + local history merge, full-screen poster replay, and deletion.
 */
public class HistoryActivity extends AppCompatActivity implements HistoryAdapter.OnItemActionListener {

    private PrefsManager prefs;
    private FirebaseRepository firebaseRepo;
    private HistoryAdapter adapter;
    private TextView toastBanner;
    private TextView tvStatus;

    private final LinearLayout[] summaryCards = new LinearLayout[7];
    private final TextView[] summaryTitles = new TextView[7];
    private final TextView[] summaryCounts = new TextView[7];
    private final TextView[] summaryTotals = new TextView[7];

    private List<PaymentHistoryItem> cachedHistory = new ArrayList<>();
    private int selectedSlot = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        prefs = new PrefsManager(this);
        firebaseRepo = new FirebaseRepository();
        toastBanner = findViewById(R.id.toastBanner);
        tvStatus = findViewById(R.id.tvHistoryStatus);

        findViewById(R.id.btnHistoryBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnRefreshHistory).setOnClickListener(v -> fetchHistory());

        initSummaryCards();

        RecyclerView rv = findViewById(R.id.rvHistory);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HistoryAdapter(this);
        rv.setAdapter(adapter);

        fetchHistory();
    }

    private void initSummaryCards() {
        int[] cardIds = {0, R.id.summaryCard1, R.id.summaryCard2, R.id.summaryCard3, R.id.summaryCard4, R.id.summaryCard5, R.id.summaryCard6};
        int[] titleIds = {0, R.id.summaryTitle1, R.id.summaryTitle2, R.id.summaryTitle3, R.id.summaryTitle4, R.id.summaryTitle5, R.id.summaryTitle6};
        int[] countIds = {0, R.id.summaryCount1, R.id.summaryCount2, R.id.summaryCount3, R.id.summaryCount4, R.id.summaryCount5, R.id.summaryCount6};
        int[] totalIds = {0, R.id.summaryTotal1, R.id.summaryTotal2, R.id.summaryTotal3, R.id.summaryTotal4, R.id.summaryTotal5, R.id.summaryTotal6};

        for (int i = 1; i <= 6; i++) {
            final int slot = i;
            summaryCards[i] = findViewById(cardIds[i]);
            summaryTitles[i] = findViewById(titleIds[i]);
            summaryCounts[i] = findViewById(countIds[i]);
            summaryTotals[i] = findViewById(totalIds[i]);
            summaryTitles[i].setText(prefs.getSlotLabel(i));
            summaryCards[i].setOnClickListener(v -> filterBySlot(slot));
        }
        updateSummaryCardStyles();
    }

    private void filterBySlot(int slot) {
        selectedSlot = (selectedSlot == slot) ? 0 : slot;
        updateSummaryCardStyles();
        renderFilteredHistory();
    }

    private void updateSummaryCardStyles() {
        for (int i = 1; i <= 6; i++) {
            boolean visible = prefs.isSlotVisible(i);
            summaryCards[i].setVisibility(visible ? View.VISIBLE : View.GONE);
            summaryTitles[i].setText(prefs.getSlotLabel(i));
            summaryCards[i].setBackgroundResource(
                    selectedSlot == i ? R.drawable.bg_history_card_selected : R.drawable.bg_soft_panel
            );
        }
    }

    private void fetchHistory() {
        tvStatus.setText(R.string.history_loading);
        tvStatus.setVisibility(View.VISIBLE);
        adapter.setItems(new ArrayList<>());

        List<PaymentHistoryItem> localItems = prefs.getLocalHistory();
        firebaseRepo.fetchMergedPaymentHistory(localItems, new FirebaseRepository.HistoryCallback() {
            @Override
            public void onLoaded(List<PaymentHistoryItem> items) {
                cachedHistory = items;
                updateSummaryMetrics();
                renderFilteredHistory();
            }

            @Override
            public void onError(String message) {
                cachedHistory = localItems;
                updateSummaryMetrics();
                renderFilteredHistory();
                ToastHelper.show(toastBanner, "Showing device history");
            }
        });
    }

    private void updateSummaryMetrics() {
        for (int slot = 1; slot <= 6; slot++) {
            boolean visible = prefs.isSlotVisible(slot);
            int count = 0;
            double total = 0.0;
            if (visible) {
                for (PaymentHistoryItem item : cachedHistory) {
                    if (item.getUpi_slot() == slot) {
                        count++;
                        total += item.getAmountValue();
                    }
                }
            }
            summaryCounts[slot].setText("Count: " + count);
            summaryTotals[slot].setText("₹" + FormatUtils.formatInr(total));
        }
        updateSummaryCardStyles();
    }

    private void renderFilteredHistory() {
        List<PaymentHistoryItem> filtered = new ArrayList<>();
        for (PaymentHistoryItem item : cachedHistory) {
            if (!prefs.isSlotVisible(item.getUpi_slot())) {
                continue;
            }
            if (selectedSlot == 0 || item.getUpi_slot() == selectedSlot) {
                filtered.add(item);
            }
        }
        if (filtered.isEmpty()) {
            tvStatus.setText(selectedSlot != 0 ? R.string.history_empty_slot : R.string.history_empty);
            tvStatus.setVisibility(View.VISIBLE);
        } else {
            tvStatus.setVisibility(View.GONE);
        }
        adapter.setItems(filtered);
    }

    @Override
    public void onViewPoster(PaymentHistoryItem item) {
        QrFullscreenActivity.start(
                this,
                item.getAccount_label(),
                item.getBank_name(),
                item.getUpi_id(),
                item.getAmount(),
                item.getPayment_message(),
                item.getQr_color(),
                false
        );
    }

    @Override
    public void onDelete(PaymentHistoryItem item) {
        new AlertDialog.Builder(this)
                .setTitle("Delete History")
                .setMessage("Delete this payment history item?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    String localKey = (item.getLocal_id() != null && !item.getLocal_id().isEmpty())
                            ? item.getLocal_id()
                            : "local-" + item.getTimestamp();
                    prefs.removeLocalHistory(localKey);
                    firebaseRepo.deletePaymentHistory(item.getKey(), new FirebaseRepository.SimpleCallback() {
                        @Override
                        public void onSuccess() {
                            ToastHelper.show(toastBanner, "History deleted");
                            fetchHistory();
                        }

                        @Override
                        public void onError(String message) {
                            ToastHelper.show(toastBanner, "Failed to delete history");
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
