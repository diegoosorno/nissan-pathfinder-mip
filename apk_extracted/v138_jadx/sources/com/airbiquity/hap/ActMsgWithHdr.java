package com.airbiquity.hap;

import android.os.Bundle;
import android.support.v4.a.e;
import android.widget.TextView;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActMsgWithHdr extends e {
    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_msg_with_hdr);
        Bundle extras = getIntent().getExtras();
        String string = extras.getString(A.KEY_MSG);
        String string2 = extras.getString(A.KEY_HDR);
        TextView textView = (TextView) findViewById(R.id.tvMsg);
        TextView textView2 = (TextView) findViewById(R.id.tvHdr);
        textView.setTypeface(A.a().fontNorm);
        textView2.setTypeface(A.a().fontNorm);
        textView.setText(string);
        textView2.setText(string2);
    }
}
