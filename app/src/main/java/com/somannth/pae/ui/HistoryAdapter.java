package com.somannth.pae.ui;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.somannth.pae.R;
import com.somannth.pae.model.PaymentHistoryItem;
import com.somannth.pae.util.FormatUtils;
import com.somannth.pae.util.QrGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying saved payment requests with mini Somanatha poster previews.
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    public interface OnItemActionListener {
        void onViewPoster(PaymentHistoryItem item);
        void onDelete(PaymentHistoryItem item);
    }

    private final List<PaymentHistoryItem> items = new ArrayList<>();
    private final OnItemActionListener listener;

    public HistoryAdapter(OnItemActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<PaymentHistoryItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PaymentHistoryItem item = items.get(position);
        holder.tvAccount.setText(item.getAccount_label() != null ? item.getAccount_label() : "");
        holder.tvAmount.setText("Amount: ₹" + FormatUtils.formatInrString(item.getAmount()));
        holder.tvUpiId.setText("UPI ID: " + (item.getUpi_id() != null ? item.getUpi_id() : ""));
        holder.tvMiniAmountPill.setText("₹ " + FormatUtils.formatInrString(item.getAmount()));
        holder.tvDate.setText(FormatUtils.formatDateTime(item.getTimestamp()));

        String ref = item.getReference_number();
        if (ref != null && !ref.trim().isEmpty()) {
            holder.tvRef.setVisibility(View.VISIBLE);
            holder.tvRef.setText("Reference No: " + ref.trim());
        } else {
            holder.tvRef.setVisibility(View.GONE);
        }

        String msg = item.getPayment_message();
        if (msg != null && !msg.trim().isEmpty()) {
            holder.tvMsg.setVisibility(View.VISIBLE);
            holder.tvMsg.setText("Message: " + msg.trim());
        } else {
            holder.tvMsg.setVisibility(View.GONE);
        }

        String upiIntent = QrGenerator.buildUpiIntent(
                item.getUpi_id() != null ? item.getUpi_id() : "",
                item.getAmount(),
                item.getPayment_message()
        );
        Bitmap qrBitmap = QrGenerator.generateQrBitmap(
                upiIntent,
                220,
                item.getQr_color() != null ? item.getQr_color() : "#000000"
        );
        if (qrBitmap != null) {
            holder.ivMiniQr.setImageBitmap(qrBitmap);
        }

        holder.btnViewPoster.setOnClickListener(v -> listener.onViewPoster(item));
        holder.btnDelete.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvAccount;
        final TextView tvAmount;
        final TextView tvUpiId;
        final TextView tvRef;
        final TextView tvMsg;
        final ImageView ivMiniQr;
        final TextView tvMiniAmountPill;
        final View btnViewPoster;
        final TextView tvDate;
        final View btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAccount = itemView.findViewById(R.id.tvItemAccount);
            tvAmount = itemView.findViewById(R.id.tvItemAmount);
            tvUpiId = itemView.findViewById(R.id.tvItemUpiId);
            tvRef = itemView.findViewById(R.id.tvItemRef);
            tvMsg = itemView.findViewById(R.id.tvItemMsg);
            ivMiniQr = itemView.findViewById(R.id.ivMiniQr);
            tvMiniAmountPill = itemView.findViewById(R.id.tvMiniAmountPill);
            btnViewPoster = itemView.findViewById(R.id.btnViewPoster);
            tvDate = itemView.findViewById(R.id.tvItemDate);
            btnDelete = itemView.findViewById(R.id.btnDeleteHistory);
        }
    }
}
