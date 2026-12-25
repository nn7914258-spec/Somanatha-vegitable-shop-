package com.somannth.pae.ui;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.somannth.pae.R;
import com.somannth.pae.util.FormatUtils;
import com.somannth.pae.util.QrGenerator;

/**
 * Populates the reusable Somanatha Vegetable Shop payment poster XML layout with dynamic account details,
 * custom-colored ZXing QR bitmap, payment message/reference, and Indian-formatted amount.
 */
public final class PosterViewHelper {

    private PosterViewHelper() {
    }

    public static void bindPoster(
            View posterRoot,
            String accountLabel,
            String bankName,
            String upiId,
            String amount,
            String paymentMessage,
            String qrColorHex,
            int qrSizePx
    ) {
        if (posterRoot == null) {
            return;
        }
        TextView tvAccount = posterRoot.findViewById(R.id.posterAccountName);
        TextView tvBank = posterRoot.findViewById(R.id.posterBankName);
        ImageView ivQr = posterRoot.findViewById(R.id.posterQrImage);
        LinearLayout msgBox = posterRoot.findViewById(R.id.posterMessageBox);
        TextView tvMsg = posterRoot.findViewById(R.id.posterMessageText);
        TextView tvAmount = posterRoot.findViewById(R.id.posterAmount);
        TextView tvUpi = posterRoot.findViewById(R.id.posterUpiId);
        TextView tvBenefit2 = posterRoot.findViewById(R.id.posterBenefit2);

        tvAccount.setText(accountLabel != null && !accountLabel.trim().isEmpty() ? accountLabel.trim() : "UPI Account");
        tvBank.setText(bankName != null && !bankName.trim().isEmpty()
                ? bankName.trim()
                : posterRoot.getContext().getString(R.string.not_specified));

        String formattedAmount = FormatUtils.formatInrString(amount);
        tvAmount.setText("₹ " + formattedAmount);
        tvUpi.setText(upiId != null ? upiId.trim() : "");

        if (paymentMessage != null && !paymentMessage.trim().isEmpty()) {
            msgBox.setVisibility(View.VISIBLE);
            tvMsg.setText(paymentMessage.trim());
        } else {
            msgBox.setVisibility(View.GONE);
        }

        // Highlight "BEST QUALITY" in orange matching .sm-benefit b { color: #b45b17 }
        if (tvBenefit2 != null) {
            String full = posterRoot.getContext().getString(R.string.poster_benefit_2);
            int idx = full.indexOf("BEST QUALITY");
            if (idx >= 0) {
                SpannableString span = new SpannableString(full);
                int orange = ContextCompat.getColor(posterRoot.getContext(), R.color.poster_highlight_orange);
                span.setSpan(new ForegroundColorSpan(orange), idx, idx + "BEST QUALITY".length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                tvBenefit2.setText(span);
            }
        }

        // Generate crisp ZXing QR code
        String upiIntent = QrGenerator.buildUpiIntent(upiId != null ? upiId : "", amount, paymentMessage);
        Bitmap bitmap = QrGenerator.generateQrBitmap(upiIntent, qrSizePx, qrColorHex != null ? qrColorHex : "#000000");
        if (bitmap != null) {
            ivQr.setImageBitmap(bitmap);
            ivQr.setBackgroundColor(Color.WHITE);
        }
    }
}
