package com.airbiquity.hap;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.support.v4.a.e;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import com.airbiquity.h.g;
import com.airbiquity.h.h;
import com.airbiquity.h.i;
import com.airbiquity.h.k;
import com.nissan.nissanconnect.R;
import java.util.Arrays;

/* loaded from: classes.dex */
public abstract class AbstractActNet extends e {
    private static final String TAG = "AbstractActNet";
    private static final int[] errsWithCallBtn = {20021, 20024};
    private Button btnCall;
    private Button btnRetry;
    private boolean canRetry;
    private final g listener = new g() { // from class: com.airbiquity.hap.AbstractActNet.1
        @Override // com.airbiquity.h.g
        public void onDone(i iVar) {
            AbstractActNet.this.task = null;
            if (iVar.f360a / 100 != 2) {
                AbstractActNet.this.onError(iVar);
            } else {
                AbstractActNet.this.onSuccess(iVar);
            }
        }
    };
    private k task;
    private TextView tvErrMsg;
    private View v_error;
    private View v_progress;

    protected abstract h getReq();

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(getContentViewId());
        this.v_progress = findViewById(R.id.v_progress);
        this.v_error = findViewById(R.id.v_error);
        this.tvErrMsg = (TextView) findViewById(R.id.err_msg);
        this.btnRetry = (Button) findViewById(R.id.btnRetry);
        this.btnCall = (Button) findViewById(R.id.btnCall);
        this.btnRetry.setTypeface(A.a().fontNorm);
        if (this.btnCall != null) {
            this.btnCall.setTypeface(A.a().fontNorm);
        }
        showProgess();
        startTask();
    }

    protected int getContentViewId() {
        return R.layout.act_net_req;
    }

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onPause() {
        if (this.task != null) {
            this.task.a((g) null);
        }
        super.onPause();
    }

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.task != null) {
            this.task.a(this.listener);
        }
    }

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onDestroy() {
        if (this.task != null) {
            this.task.cancel(true);
        }
        super.onDestroy();
    }

    public void btnRetry(View view) {
        if (this.canRetry) {
            showProgess();
            startTask();
        } else {
            finish();
        }
    }

    public void btnCall(View view) {
        String str = "tel:" + P.getS(P.KEY_SUPPORT_PHONE).trim().replaceAll("[^0-9|\\+]", "");
        Intent intent = new Intent("android.intent.action.DIAL");
        intent.setData(Uri.parse(str));
        startActivity(intent);
    }

    protected boolean isCompleted() {
        return false;
    }

    private void startTask() {
        if (isCompleted()) {
            moveOn();
            return;
        }
        if (!A.isOnline()) {
            this.btnRetry.setText(R.string.Retry);
            this.canRetry = true;
            this.tvErrMsg.setText(R.string.err_0_offline);
            hideAll();
            this.v_error.setVisibility(0);
            return;
        }
        h req = getReq();
        if (this.task != null) {
            this.task.a((g) null);
        }
        this.task = new k();
        this.task.a(this.listener);
        this.task.execute(req);
    }

    protected void onSuccess(i iVar) {
        moveOn();
    }

    protected void moveOn() {
        setResult(-1, getIntent());
        finish();
    }

    private void showProgess() {
        hideAll();
        this.v_progress.setVisibility(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onError(i iVar) {
        Log.e(TAG, "onError: " + iVar);
        int msgCode = ErrMsgConverter.getMsgCode(iVar);
        String code2msg = ErrMsgConverter.code2msg(msgCode);
        if (400 == iVar.f360a || 20033 == msgCode) {
            this.btnRetry.setText(android.R.string.ok);
            this.canRetry = false;
        } else {
            this.btnRetry.setText(R.string.Retry);
            this.canRetry = true;
        }
        if (this.btnCall != null) {
            this.btnCall.setVisibility(Arrays.binarySearch(errsWithCallBtn, msgCode) >= 0 ? 0 : 8);
        }
        this.tvErrMsg.setText(code2msg);
        hideAll();
        this.v_error.setVisibility(0);
        if (20036 == msgCode) {
            startActivity(new Intent(this, (Class<?>) ActErr20036.class));
            finish();
        }
    }

    private void hideAll() {
        this.v_progress.setVisibility(8);
        this.v_error.setVisibility(8);
    }
}
