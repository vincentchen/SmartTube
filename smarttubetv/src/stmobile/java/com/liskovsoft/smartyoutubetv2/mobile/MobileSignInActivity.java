package com.liskovsoft.smartyoutubetv2.mobile;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.liskovsoft.mediaserviceinterfaces.SignInService;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

/**
 * Local (on-device) sign-in for the mobile build.
 * <p>
 * Unlike the TV flow, which shows a QR code for a second device to scan, this screen asks
 * the sign-in service for a device code and opens the activation page
 * ({@code https://yt.be/activate}, the same page used by the TV build) right here in a
 * WebView. The user signs in with their Google account on this device and enters the code.
 * The service keeps polling in the background ({@code signInObserve()}); as soon as the
 * activation completes, this screen automatically continues to {@link MobileBrowseActivity}.
 */
public class MobileSignInActivity extends AppCompatActivity {
    private static final String TAG = MobileSignInActivity.class.getSimpleName();
    private static final String ACTIVATE_URL = "https://yt.be/activate";

    private WebView mWebView;
    private TextView mCode;
    private TextView mStatus;
    private ProgressBar mProgress;
    private Button mRetryButton;
    private Disposable mSignInAction;
    private boolean mActivationPageLoaded;
    private boolean mFinished;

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
        mWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                Log.e(TAG, "WebView error: %s", error.getDescription());
            }
        });

        if (browserButton != null) {
            browserButton.setOnClickListener(v -> openInBrowser());
        }

        if (mRetryButton != null) {
            mRetryButton.setOnClickListener(v -> startSignIn());
        }

        startSignIn();
    }

    private void startSignIn() {
        disposeAction();

        mRetryButton.setVisibility(View.GONE);
        mProgress.setVisibility(View.VISIBLE);
        mStatus.setText(R.string.mobile_signin_waiting_code);
        mCode.setText("");

        SignInService signInService = YouTubeServiceManager.instance().getSignInService();

        mSignInAction = signInService.signInObserve()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        userCode -> {
                            mProgress.setVisibility(View.GONE);
                            mCode.setText(userCode);
                            mStatus.setText(R.string.mobile_signin_enter_code);

                            if (!mActivationPageLoaded) {
                                mActivationPageLoaded = true;
                                mWebView.loadUrl(ACTIVATE_URL);
                            }
                        },
                        error -> {
                            Log.e(TAG, "Sign in error: %s", error.getMessage());
                            mProgress.setVisibility(View.GONE);
                            mStatus.setText(error.getMessage());
                            mRetryButton.setVisibility(View.VISIBLE);
                        },
                        () -> {
                            // Activation finished on this device: continue automatically.
                            if (mFinished) {
                                return;
                            }
                            mFinished = true;

                            mProgress.setVisibility(View.GONE);
                            Toast.makeText(this, R.string.mobile_signin_success, Toast.LENGTH_SHORT).show();

                            Intent intent = new Intent(this, MobileBrowseActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                            startActivity(intent);
                            finish();
                        });
    }

    private void openInBrowser() {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(ACTIVATE_URL));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(this, R.string.mobile_signin_no_browser, Toast.LENGTH_LONG).show();
        }
    }

    private void disposeAction() {
        if (mSignInAction != null && !mSignInAction.isDisposed()) {
            mSignInAction.dispose();
        }
        mSignInAction = null;
    }

    @Override
    protected void onDestroy() {
        disposeAction();

        if (mWebView != null) {
            mWebView.stopLoading();
            mWebView.destroy();
        }

        super.onDestroy();
    }
}
