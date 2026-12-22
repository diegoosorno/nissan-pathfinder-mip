package com.airbiquity.hap;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import com.airbiquity.h.e;
import com.airbiquity.h.h;
import com.airbiquity.h.m;
import com.nissan.nissanconnect.R;
import java.util.ArrayList;
import java.util.Iterator;

/* loaded from: classes.dex */
public class ActProcessCarList extends Activity {
    private static final int REQ_ADD_CAR = 5;
    private static final int REQ_IS_OWNER_CAR_NOT_IN_LIST = 10;
    private static final String TAG = "ActProcessCarList";
    private MetaCarInfo ci;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.ci = A.a().lastCarInfo;
        if (this.ci != null && this.ci.idCar != 0) {
            int intValue = A.a().justAddedCarId != null ? A.a().justAddedCarId.intValue() : this.ci.idCar;
            MetaCar a2 = A.a().dbCars.a(intValue);
            if (a2 != null) {
                Log.d(TAG, "In the list " + a2);
                Intent intent = new Intent(this, (Class<?>) ActActivateCar.class);
                intent.putExtra("DbCars.KEY_CAR_ID", intValue);
                startActivity(intent);
                finish();
                return;
            }
            Log.d(TAG, "Not in the list " + intValue);
            Intent intent2 = new Intent(this, (Class<?>) ActNoYes.class);
            intent2.putExtra(A.KEY_MSG, getString(R.string.NewVehicleDetected));
            startActivityForResult(intent2, 10);
            return;
        }
        ArrayList<MetaCar> d = A.a().dbCars.d();
        Log.d(TAG, "we don't have car ID. List size=" + d.size());
        if (d.size() > 0) {
            if (1 == d.size() && !P.isAmie()) {
                MetaCar metaCar = d.get(0);
                Intent intent3 = new Intent(this, (Class<?>) ActActivateCar.class);
                intent3.putExtra("DbCars.KEY_CAR_ID", metaCar.idCar);
                startActivity(intent3);
            } else {
                startActivity(new Intent(this, (Class<?>) ActChooseCar.class));
            }
        } else if (P.isAmie()) {
            Intent intent4 = new Intent(this, (Class<?>) ActMsg.class);
            intent4.putExtra(A.KEY_MSG, getString(R.string.NotActivatedAMIE));
            startActivity(intent4);
        } else {
            Intent intent5 = new Intent(this, (Class<?>) ActNoYes.class);
            intent5.putExtra(A.KEY_MSG, getString(R.string.NewVehicleDetected));
            intent5.putExtra(A.KEY_NEXT_CLASS, ActStartFillAddCar.class);
            startActivity(intent5);
        }
        finish();
    }

    private String getDefNick() {
        ArrayList<MetaCar> c = A.a().dbCars.c();
        if (!hasNick(c, "My Car")) {
            return "My Car";
        }
        int i = 2;
        while (true) {
            int i2 = i;
            if (i2 < 10000) {
                String str = "My Car " + i2;
                if (hasNick(c, str)) {
                    i = i2 + 1;
                } else {
                    return str;
                }
            } else {
                return "";
            }
        }
    }

    private boolean hasNick(ArrayList<MetaCar> arrayList, String str) {
        Iterator<MetaCar> it = arrayList.iterator();
        while (it.hasNext()) {
            if (it.next().nickname.equals(str)) {
                return true;
            }
        }
        return false;
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        Log.e(TAG, "onActivityResult " + i + " " + i2);
        if (i == 10) {
            if (i2 == -1) {
                h hVar = new h(m.r(), e.a("" + this.ci.year, this.ci.modl, getDefNick(), this.ci.vin));
                Intent intent2 = new Intent(this, (Class<?>) ActPostAddCar.class);
                intent2.putExtra("NetReq.KEY_REQ", hVar);
                startActivityForResult(intent2, 5);
            } else {
                finish();
            }
        }
        if (i == 5) {
            if (i2 == -1) {
                Intent intent3 = new Intent(this, (Class<?>) ActGetCarList.class);
                intent3.putExtra(A.KEY_NEXT_CLASS, ActProcessCarList.class);
                startActivity(intent3);
            }
            finish();
        }
    }
}
