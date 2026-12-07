package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Phone rendering of the original sign-in screen.
 * <p>
 * Implements the same {@link SignInView} contract as the TV sign-in fragment and is
 * driven by the original sign-in presenters. Instead of showing a QR code for a second
 * device, it displays the device code and opens the activation page in a WebView on this
 * device (local sign-in). When activation completes, the presenter calls {@link #close()}
 * and the user returns to the browse screen with the account signed in; a browser
 * fallback button mirrors the original "login from browser" action.
 */
public class MobileSignInActivity extends AppCompatActivity implements SignInView {
    private static final String TAG = MobileSignInActivity.class.getSimpleName();

    private SignInPresenter mSignInPresenter;
    private WebView mWebView;
    private TextView mCode;
    private TextView mStatus;
    private ProgressBar mProgress;
    private Button mRetryButton;
    private String mSignInUrl;
    private boolean mActivationPageLoaded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_mobile_signin);

        mWebView = findViewById(R.id.webView);
        mCode = findViewById(R.id.userCode);
        mStatus = findViewById(R.id.status);
        mProgress = findViewById(R.id.progress);
        mRetryButton = findViewById(R.id.btnRetry);
        Button browserButton = findViewById(R.id.btnOpenBrowser);

        mWebView.getSettings().setJavaScriptEnabled(true);
        mWebView.getSettings().setDomStorageEnabled(true);
        mWebView.setWebViewClient(new WebViewClient());

        // Back inside the activation/login pages must stay inside the WebView.
        // Finishing here would destroy the presenter and cancel the sign-in polling.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (mWebView.canGoBack()) {
                    mWebView.goBack();
                } else {
                    finish();
                }
            }
        });

        if (browserButton != null) {
            browserButton.setOnClickListener(v -> openInBrowser());
        }

        if (mRetryButton != null) {
            mRetryButton.setOnClickListener(v -> {
                mRetryButton.setVisibility(View.GONE);
                mProgress.setVisibility(View.VISIBLE);
                mActivationPageLoaded = false;
                mSignInPresenter.onViewInitialized();
            });
        }

        mSignInPresenter = SignInPresenter.instance(this);
        mSignInPresenter.setView(this);
        mSignInPresenter.onViewInitialized();
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Register as the top view (like LeanbackActivity does) so the ViewManager
        // stack-based navigation recognizes this screen.
        ViewManager.instance(this).addTop(this);
    }

    @Override
    public void showCode(String userCode, String signInUrl) {
        showCodeInternal(userCode, signInUrl);
    }

    @Override
    public void showCode(String userCode, String signInUrl, String fullSignInUrl) {
        // Local sign-in: use the plain activation page, not the QR link.
        showCodeInternal(userCode, signInUrl);
    }

    private void showCodeInternal(String userCode, String signInUrl) {
        mProgress.setVisibility(View.GONE);

        if (TextUtils.isEmpty(signInUrl)) {
            // The presenter reports errors through showCode(message, "").
            Log.e(TAG, "Sign-in error: %s", userCode);
            mCode.setText("");
            mStatus.setText(userCode);
            mRetryButton.setVisibility(View.VISIBLE);
            return;
        }

        mSignInUrl = signInUrl;
        mCode.setText(userCode);
        mStatus.setText(R.string.mobile_signin_enter_code);
        mRetryButton.setVisibility(View.GONE);

        if (!mActivationPageLoaded) {
            mActivationPageLoaded = true;
            mWebView.loadUrl(signInUrl);
        }
    }

    @Override
    public void close() {
        finish();
    }

    private void openInBrowser() {
        if (TextUtils.isEmpty(mSignInUrl)) {
            return;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(mSignInUrl));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(this, R.string.mobile_signin_no_browser, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (mSignInPresenter != null) {
            mSignInPresenter.onViewDestroyed();
        }

        if (mWebView != null) {
            mWebView.stopLoading();
            mWebView.destroy();
        }

        super.onDestroy();
    }
}
