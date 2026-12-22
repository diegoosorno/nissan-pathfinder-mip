package com.airbiquity.hap;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.support.v4.a.e;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;
import com.nissan.nissanconnect.R;
import java.io.IOException;
import java.util.ArrayList;
import org.json.JSONException;

/* loaded from: classes.dex */
public class ActCountry extends e {
    private static final String TAG = "ActCountry";
    private MyAdapter aa;
    private ArrayList<MetaCountry> countries;
    private LayoutInflater inflater;
    private ListView list;

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_country);
        this.inflater = getLayoutInflater();
        if (P.getCountryId().length() > 0) {
            moveOn();
            return;
        }
        ((Button) findViewById(R.id.btnConfirm)).setTypeface(A.a().fontNorm);
        this.list = (ListView) findViewById(R.id.listCountries);
        try {
            this.countries = MetaCountry.parseList(P.getCountries());
            String defaultCountry = A.getDefaultCountry();
            int i = 0;
            while (true) {
                if (i >= this.countries.size()) {
                    i = 0;
                    break;
                } else if (this.countries.get(i).id.equals(defaultCountry)) {
                    break;
                } else {
                    i++;
                }
            }
            this.aa = new MyAdapter(this.inflater, this.countries, i);
            this.list.setAdapter((ListAdapter) this.aa);
            this.list.setChoiceMode(1);
        } catch (JSONException e) {
            Log.e(TAG, "", e);
            throw new IllegalStateException(e);
        }
    }

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onPause() {
        super.onPause();
    }

    public void btnConfirm(View view) {
        int selectedIdx = this.aa.getSelectedIdx();
        if (selectedIdx >= 0) {
            MetaCountry metaCountry = this.countries.get(selectedIdx);
            P.setCountry(metaCountry.id, metaCountry.isNeedZip, metaCountry.isNeedVin, metaCountry.isNop, metaCountry.isLinkAway, metaCountry.isUserIdEmail, metaCountry.isFactoryFeed, metaCountry.isAmei, metaCountry.name);
            moveOn();
            return;
        }
        A.toast(R.string.choose_country);
    }

    private void moveOn() {
        startActivity(new Intent(this, (Class<?>) ActGetStatic.class));
        finish();
    }

    private static class MyAdapter extends BaseAdapter {
        private ArrayList<MetaCountry> countries;
        private int idxSelected;
        private LayoutInflater inflater;

        public MyAdapter(LayoutInflater layoutInflater, ArrayList<MetaCountry> arrayList, int i) {
            this.countries = arrayList;
            this.idxSelected = i;
            this.inflater = layoutInflater;
        }

        public int getSelectedIdx() {
            return this.idxSelected;
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return this.countries.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return Integer.valueOf(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(final int i, View view, ViewGroup viewGroup) {
            ViewHolder viewHolder;
            if (view == null) {
                view = this.inflater.inflate(R.layout.list_item_country, (ViewGroup) null);
                viewHolder = new ViewHolder();
                viewHolder.icon = (ImageView) view.findViewById(R.id.icon);
                viewHolder.tt = (TextView) view.findViewById(R.id.tv);
                viewHolder.rb = (RadioButton) view.findViewById(R.id.rb);
                view.setTag(viewHolder);
            } else {
                viewHolder = (ViewHolder) view.getTag();
            }
            MetaCountry metaCountry = this.countries.get(i);
            viewHolder.id = metaCountry.id;
            viewHolder.tt.setText(metaCountry.name);
            viewHolder.rb.setChecked(i == this.idxSelected);
            try {
                int i2 = (int) (A.getContext().getResources().getDisplayMetrics().density * 36.0f);
                viewHolder.icon.setImageBitmap(Bitmap.createScaledBitmap(BitmapFactory.decodeStream(A.a().getAssets().open("flags/" + viewHolder.id + ".png")), i2, (int) (i2 / (r0.getWidth() / r0.getHeight())), false));
            } catch (IOException e) {
                e.printStackTrace();
            }
            view.setOnClickListener(new View.OnClickListener() { // from class: com.airbiquity.hap.ActCountry.MyAdapter.1
                @Override // android.view.View.OnClickListener
                public void onClick(View view2) {
                    MyAdapter.this.idxSelected = i;
                    MyAdapter.this.notifyDataSetChanged();
                }
            });
            return view;
        }

        static class ViewHolder {
            ImageView icon;
            String id;
            RadioButton rb;
            TextView tt;

            ViewHolder() {
            }
        }
    }
}
