package com.airbiquity.hap;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.support.v4.a.d;
import android.support.v4.a.e;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class FragAppHeader extends d {
    private static final String TAG = "FragAppHeader";
    private static Activity act;
    private static boolean needActivation;
    private static boolean showSubscriptionExpiredMsg;
    private static boolean showSubscriptionExpiredMsgAndLogout;
    private HuConStateListener conListenerHu = new HuConStateListener() { // from class: com.airbiquity.hap.FragAppHeader.1
        @Override // com.airbiquity.hap.HuConStateListener
        public void conStateChanged() {
            FragAppHeader.this.setConStateHu();
        }
    };
    private StateListenerNet conListenerNet = new StateListenerNet() { // from class: com.airbiquity.hap.FragAppHeader.2
        @Override // com.airbiquity.hap.StateListenerNet
        public void conStateChanged() {
            FragAppHeader.this.setConStateNet();
        }
    };
    private ImageView icCon;
    private TextView tvCon;

    public static void activateCar() {
        if (act == null) {
            needActivation = true;
            Log.d(TAG, "Car Activation postponed.");
            return;
        }
        needActivation = false;
        if (P.isAmie()) {
        }
        Intent intent = new Intent(act, (Class<?>) ActGetCarList.class);
        intent.putExtra(A.KEY_NEXT_CLASS, ActProcessCarList.class);
        act.startActivity(intent);
    }

    public static void showUserSubscriptionExpirationAndLogout() {
        if (act == null) {
            showSubscriptionExpiredMsgAndLogout = true;
            Log.d(TAG, "showSubscriptionExpiredMsgAndLogout postponed.");
            return;
        }
        showSubscriptionExpiredMsgAndLogout = false;
        P.setLoginInfo("", "");
        Intent intent = new Intent(act, (Class<?>) ActWelcome.class);
        intent.putExtra(A.KEY_MSG, C.SUBSCRIPTION_EXPIRED_MSG);
        intent.addFlags(67108864);
        act.startActivity(intent);
    }

    public static void showUserSubscriptionExpiration() {
        if (act == null) {
            showSubscriptionExpiredMsg = true;
            Log.d(TAG, "showSubscriptionExpiredMsgAndLogout postponed.");
        } else {
            showSubscriptionExpiredMsg = false;
            Intent intent = new Intent(act, (Class<?>) ActMsg.class);
            intent.putExtra(A.KEY_MSG, act.getString(R.string.ExpiredSubscriptionMessage));
            act.startActivity(intent);
        }
    }

    private void finishIfNeeded() {
        if (act != null) {
            String name = act.getClass().getName();
            if ((name.endsWith("ActMyApps") || name.endsWith("ActAppInfo") || name.endsWith("ActHome")) && !P.isUserNorm() && A.a().curHuInfo == null) {
                act.finish();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setConStateHu() {
        if (A.a().isBtHuConnected()) {
            if (A.a().isLogHuConnected()) {
                this.tvCon.setText(R.string.con_yes);
                this.icCon.setImageResource(R.drawable.ic_con_yes);
                return;
            } else {
                this.tvCon.setText(R.string.con_ye);
                this.icCon.setImageResource(R.drawable.ic_con_ye);
                return;
            }
        }
        this.tvCon.setText(R.string.con_no);
        this.icCon.setImageResource(R.drawable.ic_con_no);
        finishIfNeeded();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setConStateNet() {
        e activity = getActivity();
        boolean endsWith = activity.getClass().getName().endsWith("ActMsgNoNetwork");
        if (A.isOnline()) {
            if (endsWith) {
                activity.finish();
            }
        } else if (!endsWith) {
            startActivity(new Intent(activity, (Class<?>) ActMsgNoNetwork.class));
        }
    }

    @Override // android.support.v4.a.d
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        View inflate = layoutInflater.inflate(R.layout.frag_app_header, viewGroup, false);
        this.icCon = (ImageView) inflate.findViewById(R.id.ic_con_state);
        this.tvCon = (TextView) inflate.findViewById(R.id.tv_con_state);
        this.tvCon.setTypeface(A.a().fontBold);
        String name = getActivity().getClass().getName();
        RelativeLayout relativeLayout = (RelativeLayout) inflate.findViewById(R.id.header_bg);
        ImageView imageView = (ImageView) inflate.findViewById(R.id.ic_help);
        ImageView imageView2 = (ImageView) inflate.findViewById(R.id.ic_home);
        View.OnClickListener onClickListener = new View.OnClickListener() { // from class: com.airbiquity.hap.FragAppHeader.3
            @Override // android.view.View.OnClickListener
            public void onClick(View view) {
                FragAppHeader.this.clicked(view);
            }
        };
        imageView2.setOnClickListener(onClickListener);
        imageView.setOnClickListener(onClickListener);
        this.icCon.setOnClickListener(onClickListener);
        if (!name.endsWith("ActAbout")) {
            relativeLayout.setOnClickListener(onClickListener);
        }
        if (P.getMipId().length() > 0 && !name.endsWith("ActHome") && !name.endsWith("ActLogin") && !name.endsWith("ActGetStatic") && !name.endsWith("ActRentalActivation") && !name.endsWith("ActMsg") && !name.endsWith("ActPost") && !name.endsWith("ActGetAccInfo") && !name.endsWith("ActGetCarList") && !name.endsWith("ActWelcomeAddCar") && !name.endsWith("ActGuestIntro") && !name.endsWith("ActCheckHuConGest")) {
            imageView2.setVisibility(0);
        }
        if (P.getCountryId().length() < 1) {
            imageView.setVisibility(4);
        }
        return inflate;
    }

    @Override // android.support.v4.a.d
    public void onResume() {
        super.onResume();
        act = getActivity();
        A.a().addHuConStateListener(this.conListenerHu);
        A.a().addBtConStateListener(this.conListenerHu);
        NetworkStateReceiver.setListener(this.conListenerNet);
        setConStateHu();
        setConStateNet();
        if (needActivation) {
            activateCar();
        }
        if (showSubscriptionExpiredMsg) {
            showUserSubscriptionExpiration();
        }
        if (showSubscriptionExpiredMsgAndLogout) {
            showUserSubscriptionExpirationAndLogout();
        }
        finishIfNeeded();
    }

    @Override // android.support.v4.a.d
    public void onPause() {
        A.a().removeHuConStateListener(this.conListenerHu);
        A.a().removeBtConStateListener(this.conListenerHu);
        NetworkStateReceiver.setListener(null);
        act = null;
        super.onPause();
    }

    public void clicked(View view) {
        if (act != null) {
            switch (view.getId()) {
                case R.id.header_bg /* 2131230811 */:
                    startActivity(new Intent(act, (Class<?>) ActAbout.class));
                    break;
                case R.id.ic_help /* 2131230812 */:
                    startActivity(new Intent(act, (Class<?>) ActGetFaqUrl.class));
                    break;
                case R.id.ic_home /* 2131230813 */:
                    act.finish();
                    Intent intent = new Intent(act, (Class<?>) ActHome.class);
                    intent.addFlags(67108864);
                    startActivity(intent);
                    break;
                case R.id.ic_con_state /* 2131230815 */:
                    MetaHuInfo metaHuInfo = A.a().curHuInfo;
                    if (metaHuInfo != null && metaHuInfo.sn.length() > 0) {
                        startActivity(new Intent(act, (Class<?>) ActShowBarCode.class));
                        break;
                    }
                    break;
            }
        }
    }
}
