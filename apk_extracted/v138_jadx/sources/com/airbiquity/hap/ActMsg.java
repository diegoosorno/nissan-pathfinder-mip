package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import android.support.v4.a.e;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActMsg extends e {
    public static final String KEY_NEXT_BUNDLE = "ActMsg.KEY_NEXT_BUNDLE";
    private Bundle bundleNext;
    private Class<?> classNext;

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_msg);
        Bundle extras = getIntent().getExtras();
        String string = extras.getString(A.KEY_MSG);
        this.classNext = (Class) extras.getSerializable(A.KEY_NEXT_CLASS);
        this.bundleNext = extras.getBundle(KEY_NEXT_BUNDLE);
        ((Button) findViewById(R.id.btnOk)).setTypeface(A.a().fontNorm);
        TextView textView = (TextView) findViewById(R.id.tvMsg);
        textView.setTypeface(A.a().fontNorm);
        textView.setText(string);
    }

    public void btnOk(View view) {
        if (this.classNext != null) {
            Intent intent = new Intent(this, this.classNext);
            if (this.bundleNext != null) {
                intent.putExtra(KEY_NEXT_BUNDLE, this.bundleNext);
            }
            startActivity(intent);
        }
        finish();
    }
}
