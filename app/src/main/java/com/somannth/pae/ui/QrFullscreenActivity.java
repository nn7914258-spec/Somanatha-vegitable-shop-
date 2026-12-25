package com.somannth.pae.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.somannth.pae.R;
import com.somannth.pae.data.PrefsManager;

import java.util.Locale;

/**
 * Full-screen generated payment poster matching #qrFullscreenView.
 * Keeps the screen awake so customers can comfortably scan the enlarged QR code.
 */
public class QrFullscreenActivity extends AppCompatActivity {

    private static final String EXTRA_ACCOUNT = "extra_account";
    private static final String EXTRA_BANK = "extra_bank";
    private static final String EXTRA_UPI_ID = "extra_upi_id";
    private static final String EXTRA_AMOUNT = "extra_amount";
    private static final String EXTRA_MESSAGE = "extra_message";
    private static final String EXTRA_COLOR = "extra_color";
    private static final String EXTRA_LIVE_TIMER = "extra_live_timer";

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private PrefsManager prefs;
    private TextView tvTimer;
    private boolean showLiveTimer;

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            long expiry = prefs.getQrExpiryTime();
            if (expiry <= 0L) {
                tvTimer.setVisibility(View.GONE);
                return;
            }
            long diff = expiry - System.currentTimeMillis();
            if (diff <= 0L) {
                prefs.clearQrExpiryTime();
                tvTimer.setVisibility(View.VISIBLE);
                tvTimer.setText("Timer: Expired");
                finish();
                return;
            }
            long totalSec = (long) Math.ceil(diff / 1000.0);
            long min = totalSec / 60;
            long sec = totalSec % 60;
            tvTimer.setVisibility(View.VISIBLE);
            tvTimer.setText(String.format(Locale.US, "Expiry: %02d:%02d", min, sec));
            timerHandler.postDelayed(this, 1000L);
        }
    };

    public static void start(
            Context context,
            String accountLabel,
            String bankName,
            String upiId,
            String amount,
            String paymentMessage,
            String qrColorHex,
            boolean showLiveTimer
    ) {
        Intent intent = new Intent(context, QrFullscreenActivity.class);
        intent.putExtra(EXTRA_ACCOUNT, accountLabel);
        intent.putExtra(EXTRA_BANK, bankName);
        intent.putExtra(EXTRA_UPI_ID, upiId);
        intent.putExtra(EXTRA_AMOUNT, amount);
        intent.putExtra(EXTRA_MESSAGE, paymentMessage);
        intent.putExtra(EXTRA_COLOR, qrColorHex);
        intent.putExtra(EXTRA_LIVE_TIMER, showLiveTimer);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_qr_fullscreen);

        prefs = new PrefsManager(this);
        tvTimer = findViewById(R.id.tvFullscreenTimer);
        showLiveTimer = getIntent().getBooleanExtra(EXTRA_LIVE_TIMER, false);

        findViewById(R.id.btnPosterBack).setOnClickListener(v -> finish());

        View posterRoot = findViewById(R.id.fullscreenPosterInclude);
        // Make QR image larger in full-screen view for effortless scanning
        ImageView qrImg = posterRoot.findViewById(R.id.posterQrImage);
        if (qrImg != null && qrImg.getLayoutParams() != null) {
            int desiredHeightPx = (int) (235 * getResources().getDisplayMetrics().density);
            qrImg.getLayoutParams().height = desiredHeightPx;
            qrImg.requestLayout();
        }
        ImageView logoImg = posterRoot.findViewById(R.id.posterShopLogo);
        if (logoImg != null && logoImg.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            int desiredSize = (int) (130 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) logoImg.getLayoutParams();
            lp.width = desiredSize;
            lp.height = desiredSize;
            logoImg.setLayoutParams(lp);
        }

        PosterViewHelper.bindPoster(
                posterRoot,
                getIntent().getStringExtra(EXTRA_ACCOUNT),
                getIntent().getStringExtra(EXTRA_BANK),
                getIntent().getStringExtra(EXTRA_UPI_ID),
                getIntent().getStringExtra(EXTRA_AMOUNT),
                getIntent().getStringExtra(EXTRA_MESSAGE),
                getIntent().getStringExtra(EXTRA_COLOR),
                720
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (showLiveTimer && prefs.getQrExpiryTime() > 0L) {
            timerHandler.post(timerRunnable);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        timerHandler.removeCallbacks(timerRunnable);
    }
}
