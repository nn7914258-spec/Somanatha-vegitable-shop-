package com.somannth.pae.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.google.firebase.auth.FirebaseUser;
import com.somannth.pae.R;
import com.somannth.pae.SomanathaApp;
import com.somannth.pae.data.FirebaseRepository;
import com.somannth.pae.data.PrefsManager;
import com.somannth.pae.model.PaymentHistoryItem;
import com.somannth.pae.util.ExpressionEvaluator;
import com.somannth.pae.util.FormatUtils;
import com.somannth.pae.util.ToastHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Main UPI Payment screen for Somanatha Vegetable Shop Pay.
 * Implements all 12 requested features in pure native Java + XML without WebView.
 */
public class MainActivity extends AppCompatActivity {

    private PrefsManager prefs;
    private FirebaseRepository firebaseRepo;
    private TextView toastBanner;
    private ScrollView mainScrollView;

    private final LinearLayout[] pills = new LinearLayout[7];
    private final TextView[] pillTitles = new TextView[7];
    private final TextView[] pillBanks = new TextView[7];
    private final SwitchCompat[] visSwitches = new SwitchCompat[7];

    private EditText etAmount, etPricePerKg, etGramInput, etRupeesInput, etExpirySeconds;
    private EditText etVerifyPassword, etAccountLabel, etUpiId, etBankName, etPaymentMessage;
    private TextView tvErrorMessage, tvConvertResult, tvExpiryStatus, tvQrTimer, tvPlatformText, tvCalcScreen, tvAccountStatus;
    private AppCompatButton btnThemeQuickToggle, btnLockAmount, btnUpiAction, btnSaveUpiDetails;
    private ImageView ivColorTriangle;
    private CheckBox cbAutoReference;

    private View panelSettingsMenu, panelLoginMenu, panelPaymentMessage, panelUpiVisibility;
    private View panelConvert, panelExpiry, panelPasswordVerify, panelUpiDetails, panelCalculator, panelPaymentQr;
    private View mainPosterInclude;
    private TextView btnMenuLogout;

    private int currentActiveSlot = 1;
    private boolean amountLocked = false;
    private boolean updatingSwitches = false;
    private String lastGeneratedAccount = "";
    private String lastGeneratedBank = "";
    private String lastGeneratedUpiId = "";
    private String lastGeneratedAmount = "";
    private String lastGeneratedMsg = "";
    private String lastGeneratedColor = "#000000";

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            long expiry = prefs.getQrExpiryTime();
            if (expiry <= 0L) {
                tvQrTimer.setVisibility(View.GONE);
                return;
            }
            long diff = expiry - System.currentTimeMillis();
            if (diff <= 0L) {
                prefs.clearQrExpiryTime();
                resetQrCode();
                tvExpiryStatus.setText("QR expired.");
                ToastHelper.show(toastBanner, "QR expired");
                return;
            }
            long totalSec = (long) Math.ceil(diff / 1000.0);
            long min = totalSec / 60;
            long sec = totalSec % 60;
            tvQrTimer.setVisibility(View.VISIBLE);
            tvQrTimer.setText(String.format(Locale.US, "QR Expiry Timer: %02d:%02d", min, sec));
            timerHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new PrefsManager(this);
        firebaseRepo = new FirebaseRepository();

        bindViews();
        initPillsAndSwitches();
        initCalculatorButtons();
        initToolButtons();
        updateThemeButtonIcon();
        updateColorTriangle();

        currentActiveSlot = prefs.getActiveSlot();
        applyUpiVisibility();
        refreshUpiDisplay();
        loadPaymentMessageSettings();
        restoreExpiryState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateAuthUi();
        updatePillLabels();
        applyUpiVisibility();
        restoreExpiryState();
        if (firebaseRepo.getCurrentUser() != null) {
            firebaseRepo.syncUserProfileAndCheckDisabled(disabled -> {
                if (disabled) {
                    ToastHelper.show(toastBanner, "Account disabled by admin");
                }
                updateAuthUi();
            });
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        timerHandler.removeCallbacks(timerRunnable);
    }

    private void bindViews() {
        toastBanner = findViewById(R.id.toastBanner);
        mainScrollView = findViewById(R.id.mainScrollView);

        etAmount = findViewById(R.id.etAmount);
        etPricePerKg = findViewById(R.id.etPricePerKg);
        etGramInput = findViewById(R.id.etGramInput);
        etRupeesInput = findViewById(R.id.etRupeesInput);
        etExpirySeconds = findViewById(R.id.etExpirySeconds);
        etVerifyPassword = findViewById(R.id.etVerifyPassword);
        etAccountLabel = findViewById(R.id.etAccountLabel);
        etUpiId = findViewById(R.id.etUpiId);
        etBankName = findViewById(R.id.etBankName);
        etPaymentMessage = findViewById(R.id.etPaymentMessage);

        tvErrorMessage = findViewById(R.id.tvErrorMessage);
        tvConvertResult = findViewById(R.id.tvConvertResult);
        tvExpiryStatus = findViewById(R.id.tvExpiryStatus);
        tvQrTimer = findViewById(R.id.tvQrTimer);
        tvPlatformText = findViewById(R.id.tvPlatformText);
        tvCalcScreen = findViewById(R.id.tvCalcScreen);
        tvAccountStatus = findViewById(R.id.tvAccountStatus);

        btnThemeQuickToggle = findViewById(R.id.btnThemeQuickToggle);
        btnLockAmount = findViewById(R.id.btnLockAmount);
        btnUpiAction = findViewById(R.id.btnUpiAction);
        btnSaveUpiDetails = findViewById(R.id.btnSaveUpiDetails);
        ivColorTriangle = findViewById(R.id.ivColorTriangle);
        cbAutoReference = findViewById(R.id.cbAutoReference);

        panelSettingsMenu = findViewById(R.id.panelSettingsMenu);
        panelLoginMenu = findViewById(R.id.panelLoginMenu);
        panelPaymentMessage = findViewById(R.id.panelPaymentMessage);
        panelUpiVisibility = findViewById(R.id.panelUpiVisibility);
        panelConvert = findViewById(R.id.panelConvert);
        panelExpiry = findViewById(R.id.panelExpiry);
        panelPasswordVerify = findViewById(R.id.panelPasswordVerify);
        panelUpiDetails = findViewById(R.id.panelUpiDetails);
        panelCalculator = findViewById(R.id.panelCalculator);
        panelPaymentQr = findViewById(R.id.panelPaymentQr);
        mainPosterInclude = findViewById(R.id.mainPosterInclude);
        btnMenuLogout = findViewById(R.id.btnMenuLogout);
    }

    private void initPillsAndSwitches() {
        int[] pillIds = {0, R.id.pillUpi1, R.id.pillUpi2, R.id.pillUpi3, R.id.pillUpi4, R.id.pillUpi5, R.id.pillUpi6};
        int[] titleIds = {0, R.id.labelTitle1, R.id.labelTitle2, R.id.labelTitle3, R.id.labelTitle4, R.id.labelTitle5, R.id.labelTitle6};
        int[] bankIds = {0, R.id.labelBank1, R.id.labelBank2, R.id.labelBank3, R.id.labelBank4, R.id.labelBank5, R.id.labelBank6};
        int[] swIds = {0, R.id.switchVis1, R.id.switchVis2, R.id.switchVis3, R.id.switchVis4, R.id.switchVis5, R.id.switchVis6};

        for (int i = 1; i <= 6; i++) {
            final int slot = i;
            pills[i] = findViewById(pillIds[i]);
            pillTitles[i] = findViewById(titleIds[i]);
            pillBanks[i] = findViewById(bankIds[i]);
            visSwitches[i] = findViewById(swIds[i]);

            pills[i].setOnClickListener(v -> switchUpi(slot));
            visSwitches[i].setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (updatingSwitches) {
                    return;
                }
                prefs.setSlotVisible(slot, isChecked);
                applyUpiVisibility();
            });
        }
    }

    private void initToolButtons() {
        btnThemeQuickToggle.setOnClickListener(v -> toggleTheme());

        findViewById(R.id.btnSettingsMenu).setOnClickListener(v -> {
            boolean wasOpen = panelSettingsMenu.getVisibility() == View.VISIBLE;
            hideSubPanels();
            panelSettingsMenu.setVisibility(wasOpen ? View.GONE : View.VISIBLE);
        });

        findViewById(R.id.btnGenerateQr).setOnClickListener(v -> generateQr());
        findViewById(R.id.btnOpenFullscreenQr).setOnClickListener(v -> {
            if (!lastGeneratedUpiId.isEmpty()) {
                QrFullscreenActivity.start(
                        this,
                        lastGeneratedAccount,
                        lastGeneratedBank,
                        lastGeneratedUpiId,
                        lastGeneratedAmount,
                        lastGeneratedMsg,
                        lastGeneratedColor,
                        true
                );
            }
        });

        findViewById(R.id.btnLoginIcon).setOnClickListener(v -> toggleVisibility(panelLoginMenu));
        findViewById(R.id.btnMenuLogin).setOnClickListener(v -> {
            panelLoginMenu.setVisibility(View.GONE);
            AuthActivity.start(this, AuthActivity.MODE_LOGIN);
        });
        findViewById(R.id.btnMenuSignup).setOnClickListener(v -> {
            panelLoginMenu.setVisibility(View.GONE);
            AuthActivity.start(this, AuthActivity.MODE_SIGNUP);
        });
        findViewById(R.id.btnMenuForgot).setOnClickListener(v -> {
            panelLoginMenu.setVisibility(View.GONE);
            AuthActivity.start(this, AuthActivity.MODE_FORGOT);
        });
        btnMenuLogout.setOnClickListener(v -> {
            firebaseRepo.signOut();
            panelLoginMenu.setVisibility(View.GONE);
            updateAuthUi();
            ToastHelper.show(toastBanner, "Logged out");
        });

        btnUpiAction.setOnClickListener(v -> handleUpiActionClick());
        btnSaveUpiDetails.setOnClickListener(v -> saveUpiDetails());
        findViewById(R.id.btnVerifyPassword).setOnClickListener(v -> verifyPassword());
        findViewById(R.id.btnClosePasswordBox).setOnClickListener(v -> {
            panelPasswordVerify.setVisibility(View.GONE);
            etVerifyPassword.setText("");
            panelUpiDetails.setVisibility(View.GONE);
            btnSaveUpiDetails.setVisibility(View.GONE);
        });

        findViewById(R.id.btnToggleCalc).setOnClickListener(v -> toggleVisibility(panelCalculator));
        findViewById(R.id.btnToggleConvert).setOnClickListener(v -> toggleVisibility(panelConvert));
        findViewById(R.id.btnOpenHistory).setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        findViewById(R.id.btnToggleExpiry).setOnClickListener(v -> toggleVisibility(panelExpiry));
        btnLockAmount.setOnClickListener(v -> toggleAmountLock());
        findViewById(R.id.btnColorCycle).setOnClickListener(v -> cycleQrColor());
        findViewById(R.id.btnResetQr).setOnClickListener(v -> resetQrCode());
        findViewById(R.id.btnVegCalc).setOnClickListener(v -> startActivity(new Intent(this, VegCalculatorActivity.class)));
        findViewById(R.id.btnPaymentMsgToggle).setOnClickListener(v -> toggleVisibility(panelPaymentMessage));
        findViewById(R.id.btnVisibilityToggle).setOnClickListener(v -> toggleVisibility(panelUpiVisibility));

        findViewById(R.id.btnSavePaymentMessage).setOnClickListener(v -> {
            prefs.setCustomPaymentMessage(etPaymentMessage.getText().toString().trim());
            ToastHelper.show(toastBanner, "Payment message saved");
        });
        cbAutoReference.setOnCheckedChangeListener((buttonView, isChecked) -> prefs.setAutoReferenceEnabled(isChecked));

        findViewById(R.id.btnRupeeToGram).setOnClickListener(v -> convertRupeeToGram());
        findViewById(R.id.btnGramToRupee).setOnClickListener(v -> convertGramToRupee());
        findViewById(R.id.btnSetExpiry).setOnClickListener(v -> setExpiryTime());
        findViewById(R.id.btnAllTime).setOnClickListener(v -> setAllTime());
    }

    private void initCalculatorButtons() {
        int[] digitIds = {R.id.calcBtn0, R.id.calcBtn1, R.id.calcBtn2, R.id.calcBtn3, R.id.calcBtn4,
                R.id.calcBtn5, R.id.calcBtn6, R.id.calcBtn7, R.id.calcBtn8, R.id.calcBtn9};
        for (int i = 0; i <= 9; i++) {
            final String d = String.valueOf(i);
            findViewById(digitIds[i]).setOnClickListener(v -> appendCalc(d));
        }
        findViewById(R.id.calcBtnDot).setOnClickListener(v -> appendCalc("."));
        findViewById(R.id.calcBtnAdd).setOnClickListener(v -> appendCalc("+"));
        findViewById(R.id.calcBtnSub).setOnClickListener(v -> appendCalc("-"));
        findViewById(R.id.calcBtnMul).setOnClickListener(v -> appendCalc("*"));
        findViewById(R.id.calcBtnDiv).setOnClickListener(v -> appendCalc("/"));
        findViewById(R.id.calcBtnClear).setOnClickListener(v -> tvCalcScreen.setText(""));
        findViewById(R.id.calcBtnBack).setOnClickListener(v -> {
            String cur = tvCalcScreen.getText().toString();
            if (!cur.isEmpty()) {
                tvCalcScreen.setText(cur.substring(0, cur.length() - 1));
            }
        });
        findViewById(R.id.calcBtnEquals).setOnClickListener(v -> {
            String expr = tvCalcScreen.getText().toString();
            if (expr.isEmpty()) {
                return;
            }
            try {
                double res = ExpressionEvaluator.evaluate(expr);
                String formatted = FormatUtils.formatPlainNumber(res);
                tvCalcScreen.setText(formatted);
                if (!amountLocked) {
                    etAmount.setText(formatted);
                }
            } catch (Exception e) {
                ToastHelper.show(toastBanner, "Invalid Expression");
            }
        });
    }

    private void appendCalc(String token) {
        tvCalcScreen.setText(tvCalcScreen.getText().toString() + token);
    }

    private void toggleTheme() {
        boolean nextLight = !prefs.isLightMode();
        prefs.setLightMode(nextLight);
        SomanathaApp.applySavedTheme(nextLight);
    }

    private void updateThemeButtonIcon() {
        btnThemeQuickToggle.setText(prefs.isLightMode() ? "☀️" : "🌙");
    }

    private void updateColorTriangle() {
        int color = Color.parseColor(prefs.getCurrentQrColor());
        ImageViewCompat.setImageTintList(ivColorTriangle, ColorStateList.valueOf(color));
    }

    private void cycleQrColor() {
        prefs.cycleQrColor();
        updateColorTriangle();
        ToastHelper.show(toastBanner, "QR color changed");
    }

    private void toggleAmountLock() {
        amountLocked = !amountLocked;
        etAmount.setEnabled(!amountLocked);
        btnLockAmount.setText(amountLocked ? "🔓" : "🔒");
        ToastHelper.show(toastBanner, amountLocked ? "Amount locked" : "Amount unlocked");
    }

    private void toggleVisibility(View view) {
        view.setVisibility(view.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    }

    private void hideSubPanels() {
        panelLoginMenu.setVisibility(View.GONE);
        panelConvert.setVisibility(View.GONE);
        panelExpiry.setVisibility(View.GONE);
        panelPasswordVerify.setVisibility(View.GONE);
        panelUpiDetails.setVisibility(View.GONE);
        panelCalculator.setVisibility(View.GONE);
        panelPaymentMessage.setVisibility(View.GONE);
        panelUpiVisibility.setVisibility(View.GONE);
        btnSaveUpiDetails.setVisibility(View.GONE);
        etVerifyPassword.setText("");
    }

    private void updateAuthUi() {
        FirebaseUser user = firebaseRepo.getCurrentUser();
        if (user != null && user.getEmail() != null) {
            tvAccountStatus.setText(user.getEmail());
            btnMenuLogout.setVisibility(View.VISIBLE);
        } else {
            tvAccountStatus.setText("Not logged in");
            btnMenuLogout.setVisibility(View.GONE);
        }
    }

    private void updatePillLabels() {
        for (int i = 1; i <= 6; i++) {
            String label = prefs.getSlotLabel(i);
            String bank = prefs.getBankName(i);
            pillTitles[i].setText(label);
            visSwitches[i].setText(label);
            if (!bank.isEmpty()) {
                pillBanks[i].setText("Bank: " + bank);
                pillBanks[i].setVisibility(View.VISIBLE);
            } else {
                pillBanks[i].setVisibility(View.GONE);
            }
        }
    }

    private void applyUpiVisibility() {
        updatingSwitches = true;
        List<Integer> visibleSlots = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            boolean visible = prefs.isSlotVisible(i);
            pills[i].setVisibility(visible ? View.VISIBLE : View.GONE);
            visSwitches[i].setChecked(visible);
            if (visible) {
                visibleSlots.add(i);
            }
        }
        if (visibleSlots.isEmpty()) {
            prefs.setSlotVisible(1, true);
            pills[1].setVisibility(View.VISIBLE);
            visSwitches[1].setChecked(true);
            visibleSlots.add(1);
            ToastHelper.show(toastBanner, "At least one UPI option must remain ON");
        }
        updatingSwitches = false;

        if (!prefs.isSlotVisible(currentActiveSlot)) {
            switchUpi(visibleSlots.get(0));
        } else {
            highlightActivePill();
        }
    }

    private void switchUpi(int slot) {
        if (slot < 1 || slot > 6) {
            return;
        }
        currentActiveSlot = slot;
        prefs.setActiveSlot(slot);
        highlightActivePill();
        panelPasswordVerify.setVisibility(View.GONE);
        etVerifyPassword.setText("");
        panelUpiDetails.setVisibility(View.GONE);
        btnSaveUpiDetails.setVisibility(View.GONE);
        refreshUpiDisplay();
    }

    private void highlightActivePill() {
        int activeColor = ContextCompat.getColor(this, R.color.accent_cyan);
        int defaultColor = ContextCompat.getColor(this, R.color.text_primary);
        for (int i = 1; i <= 6; i++) {
            boolean active = (i == currentActiveSlot);
            pills[i].setBackgroundResource(active ? R.drawable.bg_pill_active : R.drawable.bg_icon_btn);
            pillTitles[i].setTextColor(active ? activeColor : defaultColor);
        }
    }

    private void refreshUpiDisplay() {
        updatePillLabels();
        String savedUpi = prefs.getUpiId(currentActiveSlot);
        if (!savedUpi.isEmpty()) {
            etAccountLabel.setText(prefs.getSlotLabel(currentActiveSlot));
            etUpiId.setText(savedUpi);
            etBankName.setText(prefs.getBankName(currentActiveSlot));
            setUpiFieldsEnabled(false);
        } else {
            etAccountLabel.setText("");
            etUpiId.setText("");
            etBankName.setText("");
            setUpiFieldsEnabled(true);
        }
        btnUpiAction.setText("⚙️");
    }

    private void setUpiFieldsEnabled(boolean enabled) {
        etAccountLabel.setEnabled(enabled);
        etUpiId.setEnabled(enabled);
        etBankName.setEnabled(enabled);
        btnSaveUpiDetails.setVisibility(enabled ? View.VISIBLE : View.GONE);
    }

    private void handleUpiActionClick() {
        if (firebaseRepo.getCurrentUser() == null) {
            ToastHelper.show(toastBanner, "Please create or login account first");
            return;
        }
        panelUpiDetails.setVisibility(View.VISIBLE);
        if (!etAccountLabel.isEnabled()) {
            if (prefs.getUpiId(currentActiveSlot).isEmpty()) {
                setUpiFieldsEnabled(true);
                btnUpiAction.setText("💾");
                panelPasswordVerify.setVisibility(View.GONE);
                ToastHelper.show(toastBanner, "Add your UPI details now");
            } else {
                panelPasswordVerify.setVisibility(View.VISIBLE);
                etVerifyPassword.requestFocus();
                ToastHelper.show(toastBanner, "Security check. Please enter your password");
            }
            return;
        }
        saveUpiDetails();
    }

    private void verifyPassword() {
        String password = etVerifyPassword.getText().toString().trim();
        if (password.isEmpty()) {
            ToastHelper.show(toastBanner, "Password field cannot be empty");
            return;
        }
        firebaseRepo.reauthenticate(password, new FirebaseRepository.SimpleCallback() {
            @Override
            public void onSuccess() {
                panelPasswordVerify.setVisibility(View.GONE);
                etVerifyPassword.setText("");
                setUpiFieldsEnabled(true);
                panelUpiDetails.setVisibility(View.VISIBLE);
                btnUpiAction.setText("💾");
                ToastHelper.show(toastBanner, "Password verified. You can edit now");
            }

            @Override
            public void onError(String message) {
                ToastHelper.show(toastBanner, message);
            }
        });
    }

    private void saveUpiDetails() {
        String label = etAccountLabel.getText().toString().trim();
        String upi = etUpiId.getText().toString().trim();
        String bank = etBankName.getText().toString().trim();
        if (label.isEmpty() || upi.isEmpty()) {
            ToastHelper.show(toastBanner, "Please fill label and UPI ID");
            return;
        }
        prefs.saveUpiSlot(currentActiveSlot, label, upi, bank);
        prefs.setSlotVisible(currentActiveSlot, true);
        setUpiFieldsEnabled(false);
        btnUpiAction.setText("⚙️");
        panelPasswordVerify.setVisibility(View.GONE);
        panelUpiDetails.setVisibility(View.GONE);
        updatePillLabels();
        applyUpiVisibility();
        ToastHelper.show(toastBanner, "Details saved successfully");
    }

    private void loadPaymentMessageSettings() {
        etPaymentMessage.setText(prefs.getCustomPaymentMessage());
        cbAutoReference.setChecked(prefs.isAutoReferenceEnabled());
    }

    private void convertRupeeToGram() {
        double price = parseDouble(etPricePerKg);
        double rupees = parseDouble(etRupeesInput);
        if (price <= 0 || rupees <= 0) {
            ToastHelper.show(toastBanner, "Enter price and rupees");
            return;
        }
        double grams = (rupees * 1000.0) / price;
        tvConvertResult.setText(String.format(Locale.US, "Result: ₹%s = %.2f gram",
                FormatUtils.formatInr(rupees), grams));
    }

    private void convertGramToRupee() {
        double price = parseDouble(etPricePerKg);
        double grams = parseDouble(etGramInput);
        if (price <= 0 || grams <= 0) {
            ToastHelper.show(toastBanner, "Enter price and gram");
            return;
        }
        double rupees = (grams * price) / 1000.0;
        tvConvertResult.setText(String.format(Locale.US, "Result: %s gram = ₹%.2f",
                FormatUtils.formatPlainNumber(grams), rupees));
    }

    private double parseDouble(EditText field) {
        try {
            String raw = field.getText().toString().trim();
            return raw.isEmpty() ? 0 : Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void setExpiryTime() {
        String raw = etExpirySeconds.getText().toString().trim();
        int seconds;
        try {
            seconds = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            seconds = 0;
        }
        if (seconds <= 0) {
            ToastHelper.show(toastBanner, "Enter valid seconds");
            return;
        }
        prefs.setQrExpiryTime(System.currentTimeMillis() + (seconds * 1000L));
        tvExpiryStatus.setText("QR expires in " + seconds + " second(s).");
        ToastHelper.show(toastBanner, "Expiry time set");
        startQrCountdown();
    }

    private void setAllTime() {
        prefs.clearQrExpiryTime();
        timerHandler.removeCallbacks(timerRunnable);
        tvExpiryStatus.setText(R.string.expiry_all_time);
        tvQrTimer.setVisibility(View.GONE);
        ToastHelper.show(toastBanner, "All time enabled");
    }

    private void restoreExpiryState() {
        long expiry = prefs.getQrExpiryTime();
        if (expiry > 0L && System.currentTimeMillis() < expiry) {
            long remaining = (long) Math.ceil((expiry - System.currentTimeMillis()) / 1000.0);
            tvExpiryStatus.setText("QR expires in " + remaining + " second(s).");
            startQrCountdown();
        } else {
            prefs.clearQrExpiryTime();
            timerHandler.removeCallbacks(timerRunnable);
            tvExpiryStatus.setText(R.string.expiry_all_time);
            tvQrTimer.setVisibility(View.GONE);
        }
    }

    private void startQrCountdown() {
        timerHandler.removeCallbacks(timerRunnable);
        timerHandler.post(timerRunnable);
    }

    private void resetQrCode() {
        timerHandler.removeCallbacks(timerRunnable);
        if (!amountLocked) {
            etAmount.setText("");
        }
        tvErrorMessage.setVisibility(View.GONE);
        panelPaymentQr.setVisibility(View.GONE);
        tvQrTimer.setVisibility(View.GONE);
        tvPlatformText.setVisibility(View.GONE);
        lastGeneratedUpiId = "";
        ToastHelper.show(toastBanner, "QR reset successfully");
    }

    private void generateQr() {
        String upiId = prefs.getUpiId(currentActiveSlot);
        String amountStr = etAmount.getText().toString().trim();
        String accountLabel = prefs.getSlotLabel(currentActiveSlot);
        String bankName = prefs.getBankName(currentActiveSlot);
        String qrColor = prefs.getCurrentQrColor();

        tvErrorMessage.setVisibility(View.GONE);
        if (upiId.isEmpty()) {
            tvErrorMessage.setText("Error: Please add UPI info for this account.");
            tvErrorMessage.setVisibility(View.VISIBLE);
            ToastHelper.show(toastBanner, "⚠️ Please add UPI ID before generating QR code");
            return;
        }
        double amountVal;
        try {
            amountVal = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            amountVal = 0;
        }
        if (amountStr.isEmpty() || !Double.isFinite(amountVal) || amountVal <= 0) {
            tvErrorMessage.setText("Error: Please enter a valid amount.");
            tvErrorMessage.setVisibility(View.VISIBLE);
            ToastHelper.show(toastBanner, "⚠️ Please enter amount before generating QR code");
            return;
        }

        String customMsg = prefs.getCustomPaymentMessage();
        String referenceNumber = prefs.isAutoReferenceEnabled() ? prefs.nextPaymentReference() : "";
        String combinedMsg;
        if (!customMsg.isEmpty() && !referenceNumber.isEmpty()) {
            combinedMsg = customMsg + " | " + referenceNumber;
        } else if (!customMsg.isEmpty()) {
            combinedMsg = customMsg;
        } else {
            combinedMsg = referenceNumber;
        }

        lastGeneratedAccount = accountLabel;
        lastGeneratedBank = bankName;
        lastGeneratedUpiId = upiId;
        lastGeneratedAmount = amountStr;
        lastGeneratedMsg = combinedMsg;
        lastGeneratedColor = qrColor;

        PosterViewHelper.bindPoster(
                mainPosterInclude,
                accountLabel,
                bankName,
                upiId,
                amountStr,
                combinedMsg,
                qrColor,
                560
        );
        panelPaymentQr.setVisibility(View.VISIBLE);
        tvPlatformText.setText("Scanned via " + accountLabel);
        tvPlatformText.setVisibility(View.VISIBLE);

        if (prefs.getQrExpiryTime() > 0L) {
            startQrCountdown();
        }

        // Save to local device history and push to Firebase Realtime Database if signed in
        long now = System.currentTimeMillis();
        PaymentHistoryItem record = new PaymentHistoryItem();
        record.setLocal_id("local-" + now + "-" + UUID.randomUUID().toString().substring(0, 6));
        record.setKey(record.getLocal_id());
        record.setUpi_id(upiId);
        record.setAmount(amountStr);
        record.setTimestamp(now);
        record.setAccount_label(accountLabel);
        record.setBank_name(bankName);
        record.setUpi_slot(currentActiveSlot);
        record.setQr_color(qrColor);
        record.setReference_number(referenceNumber);
        record.setPayment_message(combinedMsg);

        prefs.addLocalHistory(record);

        if (firebaseRepo.getCurrentUser() != null) {
            firebaseRepo.pushPaymentHistory(record, new FirebaseRepository.SimpleCallback() {
                @Override
                public void onSuccess() {
                    ToastHelper.show(toastBanner, "QR generated and history saved for ₹" + amountStr);
                }

                @Override
                public void onError(String message) {
                    ToastHelper.show(toastBanner, "QR generated; saved in this device history only");
                }
            });
        } else {
            ToastHelper.show(toastBanner, "QR generated; history saved on this device (login for cloud sync)");
        }

        // Automatically open full-screen generated payment poster matching the original app
        QrFullscreenActivity.start(
                this,
                accountLabel,
                bankName,
                upiId,
                amountStr,
                combinedMsg,
                qrColor,
                true
        );
    }
}
