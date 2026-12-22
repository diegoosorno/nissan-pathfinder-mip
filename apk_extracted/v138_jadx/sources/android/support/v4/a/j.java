package android.support.v4.a;

import android.os.Parcelable;
import android.view.View;
import android.view.ViewGroup;

/* loaded from: classes.dex */
public abstract class j extends android.support.v4.view.h {
    private static final boolean DEBUG = false;
    private static final String TAG = "FragmentPagerAdapter";
    private l mCurTransaction = null;
    private d mCurrentPrimaryItem = null;
    private final g mFragmentManager;

    public abstract d getItem(int i);

    public j(g gVar) {
        this.mFragmentManager = gVar;
    }

    @Override // android.support.v4.view.h
    public void startUpdate(ViewGroup viewGroup) {
    }

    @Override // android.support.v4.view.h
    public Object instantiateItem(ViewGroup viewGroup, int i) {
        if (this.mCurTransaction == null) {
            this.mCurTransaction = this.mFragmentManager.a();
        }
        long itemId = getItemId(i);
        d a2 = this.mFragmentManager.a(makeFragmentName(viewGroup.getId(), itemId));
        if (a2 != null) {
            this.mCurTransaction.b(a2);
        } else {
            a2 = getItem(i);
            this.mCurTransaction.a(viewGroup.getId(), a2, makeFragmentName(viewGroup.getId(), itemId));
        }
        if (a2 != this.mCurrentPrimaryItem) {
            a2.setMenuVisibility(DEBUG);
            a2.setUserVisibleHint(DEBUG);
        }
        return a2;
    }

    @Override // android.support.v4.view.h
    public void destroyItem(ViewGroup viewGroup, int i, Object obj) {
        if (this.mCurTransaction == null) {
            this.mCurTransaction = this.mFragmentManager.a();
        }
        this.mCurTransaction.a((d) obj);
    }

    @Override // android.support.v4.view.h
    public void setPrimaryItem(ViewGroup viewGroup, int i, Object obj) {
        d dVar = (d) obj;
        if (dVar != this.mCurrentPrimaryItem) {
            if (this.mCurrentPrimaryItem != null) {
                this.mCurrentPrimaryItem.setMenuVisibility(DEBUG);
                this.mCurrentPrimaryItem.setUserVisibleHint(DEBUG);
            }
            if (dVar != null) {
                dVar.setMenuVisibility(true);
                dVar.setUserVisibleHint(true);
            }
            this.mCurrentPrimaryItem = dVar;
        }
    }

    @Override // android.support.v4.view.h
    public void finishUpdate(ViewGroup viewGroup) {
        if (this.mCurTransaction != null) {
            this.mCurTransaction.a();
            this.mCurTransaction = null;
            this.mFragmentManager.b();
        }
    }

    @Override // android.support.v4.view.h
    public boolean isViewFromObject(View view, Object obj) {
        if (((d) obj).getView() == view) {
            return true;
        }
        return DEBUG;
    }

    @Override // android.support.v4.view.h
    public Parcelable saveState() {
        return null;
    }

    @Override // android.support.v4.view.h
    public void restoreState(Parcelable parcelable, ClassLoader classLoader) {
    }

    public long getItemId(int i) {
        return i;
    }

    private static String makeFragmentName(int i, long j) {
        return "android:switcher:" + i + ":" + j;
    }
}
