package com.airbiquity.hap;

import android.content.Context;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CursorAdapter;
import android.widget.TextView;
import com.airbiquity.c.b;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class CursorAdapterCarSub extends CursorAdapter {
    private final LayoutInflater mInflater;

    public CursorAdapterCarSub(Context context, Cursor cursor) {
        super(context, cursor);
        this.mInflater = LayoutInflater.from(context);
    }

    @Override // android.widget.CursorAdapter
    public void bindView(View view, Context context, Cursor cursor) {
        MetaCar b2 = b.b(cursor);
        TextView textView = (TextView) view.findViewById(R.id.line1);
        TextView textView2 = (TextView) view.findViewById(R.id.line2);
        TextView textView3 = (TextView) view.findViewById(R.id.line3);
        textView.setTypeface(A.a().fontBold);
        textView2.setTypeface(A.a().fontBold);
        textView3.setTypeface(A.a().fontNorm);
        int i = b2.isActivated ? R.string.Activated : R.string.NotActivated;
        textView.setText(b2.nickname);
        textView2.setText(i);
        textView2.setVisibility(8);
    }

    @Override // android.widget.CursorAdapter
    public View newView(Context context, Cursor cursor, ViewGroup viewGroup) {
        return this.mInflater.inflate(R.layout.list_item_car_sub, viewGroup, false);
    }
}
