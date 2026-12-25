package com.somannth.pae.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.somannth.pae.R;
import com.somannth.pae.data.FirebaseRepository;
import com.somannth.pae.util.ToastHelper;

/**
 * Handles Login, Create Password (Signup), and Reset Pin (Forgot Password) panes via Firebase Auth.
 */
public class AuthActivity extends AppCompatActivity {

    public static final String MODE_LOGIN = "login";
    public static final String MODE_SIGNUP = "signup";
    public static final String MODE_FORGOT = "forgot";
    private static final String EXTRA_MODE = "extra_mode";

    private FirebaseRepository firebaseRepo;
    private TextView toastBanner;

    public static void start(Context context, String mode) {
        Intent intent = new Intent(context, AuthActivity.class);
        intent.putExtra(EXTRA_MODE, mode);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        firebaseRepo = new FirebaseRepository();
        toastBanner = findViewById(R.id.toastBanner);

        View paneLogin = findViewById(R.id.paneLogin);
        View paneSignup = findViewById(R.id.paneSignup);
        View paneForgot = findViewById(R.id.paneForgot);

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        if (MODE_SIGNUP.equals(mode)) {
            paneSignup.setVisibility(View.VISIBLE);
        } else if (MODE_FORGOT.equals(mode)) {
            paneForgot.setVisibility(View.VISIBLE);
        } else {
            paneLogin.setVisibility(View.VISIBLE);
        }

        View.OnClickListener backListener = v -> finish();
        findViewById(R.id.btnGlobalBack).setOnClickListener(backListener);
        findViewById(R.id.tvBackFromLogin).setOnClickListener(backListener);
        findViewById(R.id.tvBackFromSignup).setOnClickListener(backListener);
        findViewById(R.id.tvBackFromForgot).setOnClickListener(backListener);

        EditText etLoginEmail = findViewById(R.id.etLoginEmail);
        EditText etLoginPassword = findViewById(R.id.etLoginPassword);
        TextView tvLoginEye = findViewById(R.id.tvLoginEye);
        bindPasswordToggle(etLoginPassword, tvLoginEye);

        findViewById(R.id.btnLoginSubmit).setOnClickListener(v -> {
            String email = etLoginEmail.getText().toString().trim();
            String password = etLoginPassword.getText().toString();
            if (email.isEmpty() || password.isEmpty()) {
                ToastHelper.show(toastBanner, "Please fill all fields");
                return;
            }
            v.setEnabled(false);
            firebaseRepo.login(email, password, new FirebaseRepository.SimpleCallback() {
                @Override
                public void onSuccess() {
                    ToastHelper.show(toastBanner, "Login successful");
                    v.postDelayed(() -> finish(), 450);
                }

                @Override
                public void onError(String message) {
                    v.setEnabled(true);
                    ToastHelper.show(toastBanner, message);
                }
            });
        });

        EditText etSignupEmail = findViewById(R.id.etSignupEmail);
        EditText etSignupPassword = findViewById(R.id.etSignupPassword);
        TextView tvSignupEye = findViewById(R.id.tvSignupEye);
        bindPasswordToggle(etSignupPassword, tvSignupEye);

        findViewById(R.id.btnSignupSubmit).setOnClickListener(v -> {
            String email = etSignupEmail.getText().toString().trim();
            String password = etSignupPassword.getText().toString();
            if (email.isEmpty() || password.isEmpty()) {
                ToastHelper.show(toastBanner, "Please fill all fields");
                return;
            }
            v.setEnabled(false);
            firebaseRepo.signup(email, password, new FirebaseRepository.SimpleCallback() {
                @Override
                public void onSuccess() {
                    ToastHelper.show(toastBanner, "Account created successfully");
                    v.postDelayed(() -> finish(), 450);
                }

                @Override
                public void onError(String message) {
                    v.setEnabled(true);
                    ToastHelper.show(toastBanner, message);
                }
            });
        });

        EditText etForgotEmail = findViewById(R.id.etForgotEmail);
        findViewById(R.id.btnForgotSubmit).setOnClickListener(v -> {
            String email = etForgotEmail.getText().toString().trim();
            if (email.isEmpty()) {
                ToastHelper.show(toastBanner, "Please enter your email");
                return;
            }
            v.setEnabled(false);
            firebaseRepo.sendPasswordReset(email, new FirebaseRepository.SimpleCallback() {
                @Override
                public void onSuccess() {
                    ToastHelper.show(toastBanner, "Reset link sent to your email");
                    v.postDelayed(() -> finish(), 700);
                }

                @Override
                public void onError(String message) {
                    v.setEnabled(true);
                    ToastHelper.show(toastBanner, message);
                }
            });
        });
    }

    private void bindPasswordToggle(EditText field, TextView toggle) {
        toggle.setOnClickListener(v -> {
            boolean isHidden = (field.getInputType() & InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)
                    != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;
            if (isHidden) {
                field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                toggle.setText(R.string.action_hide);
            } else {
                field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                toggle.setText(R.string.action_show);
            }
            field.setSelection(field.getText().length());
        });
    }
}
