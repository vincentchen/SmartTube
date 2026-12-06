package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import android.annotation.SuppressLint;
import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;

public class SignInPresenter extends BasePresenter<SignInView> {
    private static final String TAG = SignInPresenter.class.getSimpleName();

    @SuppressLint("StaticFieldLeak")
    private static SignInPresenter sInstance;

    protected SignInPresenter(Context context) {
        super(context);
    }

    public static SignInPresenter instance(Context context) {
        if (sInstance == null) {
            sInstance = new SignInPresenter(context);
        }

        sInstance.setContext(context);

        return sInstance;
    }

    @Override
    public void onViewDestroyed() {
        super.onViewDestroyed();
        unhold();
    }

    @Override
    public void onViewInitialized() {
        if (this.getClass() != SignInPresenter.class) {
            doWait(false);
            return;
        }

        // For local login, immediately complete the sign-in process
        if (getView() != null) {
            getView().close();
        }
    }

    public void onActionClicked() {
        if (getView() != null) {
            getView().close();
        }
    }

    private void doWait(boolean doWait) {
        // No-op for local login
    }

    protected final boolean isWaiting() {
        return false;
    }

    public void start() {
        getViewManager().startView(SignInView.class);
        // For local login, immediately complete
        if (getView() != null) {
            getView().close();
        }
    }
}