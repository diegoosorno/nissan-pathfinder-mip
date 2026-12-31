package org.openit5.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Discovers installed Android launcher activities and manages user-pinned OpenIT5 favorites.
 */
public final class AppDiscovery {

    private static final String PREFS = "openit5_launcher_prefs";
    private static final String KEY_PINNED = "pinned_packages_csv";

    public static final class AppItem {
        public final String packageName;
        public final String className;
        public final String label;
        public final Drawable icon;
        public final boolean isOpenIt5;
        public final boolean isPinned;

        public AppItem(String packageName, String className, String label, Drawable icon,
                       boolean isOpenIt5, boolean isPinned) {
            this.packageName = packageName;
            this.className = className;
            this.label = label;
            this.icon = icon;
            this.isOpenIt5 = isOpenIt5;
            this.isPinned = isPinned;
        }
    }

    private AppDiscovery() {}

    public static Set<String> loadPinned(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String csv = p.getString(KEY_PINNED, "");
        Set<String> out = new HashSet<String>();
        if (csv != null && csv.length() > 0) {
            String[] parts = csv.split(",");
            for (int i = 0; i < parts.length; i++) {
                String s = parts[i].trim();
                if (s.length() > 0) out.add(s);
            }
        }
        return out;
    }

    public static boolean togglePinned(Context ctx, String pkg) {
        Set<String> set = loadPinned(ctx);
        boolean nowPinned;
        if (set.contains(pkg)) {
            set.remove(pkg);
            nowPinned = false;
        } else {
            set.add(pkg);
            nowPinned = true;
        }
        StringBuilder sb = new StringBuilder();
        for (String s : set) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s);
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_PINNED, sb.toString()).commit();
        return nowPinned;
    }

    public static List<AppItem> queryAllApps(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        Set<String> pinned = loadPinned(ctx);
        String selfPkg = ctx.getPackageName();

        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(main, 0);
        List<AppItem> out = new ArrayList<AppItem>();
        Set<String> seen = new HashSet<String>();

        if (resolved != null) {
            for (int i = 0; i < resolved.size(); i++) {
                ResolveInfo ri = resolved.get(i);
                if (ri == null || ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                String cls = ri.activityInfo.name;
                if (pkg == null || cls == null) continue;
                if (pkg.equals(selfPkg)) continue;
                String key = pkg + "/" + cls;
                if (seen.contains(key)) continue;
                seen.add(key);

                CharSequence lblCs = ri.loadLabel(pm);
                String label = (lblCs != null && lblCs.length() > 0) ? lblCs.toString() : pkg;
                Drawable icon = null;
                try { icon = ri.loadIcon(pm); } catch (Exception ignored) {}

                boolean isEcosystem = isEcosystemPkg(pkg);
                out.add(new AppItem(pkg, cls, label, icon, isEcosystem, pinned.contains(pkg)));
            }
        }

        Collections.sort(out, new Comparator<AppItem>() {
            @Override
            public int compare(AppItem a, AppItem b) {
                int pa = a.isPinned ? 0 : (a.isOpenIt5 ? 1 : 2);
                int pb = b.isPinned ? 0 : (b.isOpenIt5 ? 1 : 2);
                if (pa != pb) return pa - pb;
                return a.label.toLowerCase(Locale.US).compareTo(b.label.toLowerCase(Locale.US));
            }
        });
        return out;
    }

    public static List<AppItem> filterEcosystemAndPinned(List<AppItem> all) {
        List<AppItem> out = new ArrayList<AppItem>();
        for (int i = 0; i < all.size(); i++) {
            AppItem item = all.get(i);
            if (item.isOpenIt5 || item.isPinned) {
                out.add(item);
            }
        }
        return out;
    }

    public static boolean isEcosystemPkg(String pkg) {
        return pkg.startsWith("org.openit5.")
                || pkg.startsWith("com.pathfinder.")
                || pkg.startsWith("com.appgarage.");
    }

    public static boolean launchPackageOrItem(Context ctx, AppItem item) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_LAUNCHER);
            i.setComponent(new ComponentName(item.packageName, item.className));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            ctx.startActivity(i);
            return true;
        } catch (Exception e) {
            Toast.makeText(ctx, I18n.t("No se pudo abrir: ", "Unable to open: ") + item.label,
                    Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    public static boolean launchByPackage(Context ctx, String pkg, String fallbackName) {
        try {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                return true;
            }
        } catch (Exception ignored) {}
        Toast.makeText(ctx, fallbackName + " " + I18n.t("no instalada (bájala en Store)", "not installed (get it in Store)"),
                Toast.LENGTH_SHORT).show();
        return false;
    }
}
