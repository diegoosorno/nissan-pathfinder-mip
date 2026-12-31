package org.openit5.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Safe reflection bridge to Nissan/Infiniti IT Gen 5 OEM APIs:
 *  - VirtualHDTManager.getService().hdtNotifyPressingNativeSwitch(id)
 *  - VirtualVehicleClockManager.getLocTime()
 *  - Reversible .HomeAlias toggle and explicit fallback to OEM App Garage
 */
public final class OemBridge {

    public static final int HDT_CARWINGS     = 9;
    public static final int HDT_INFO         = 10;
    public static final int HDT_PHONE        = 11;
    public static final int HDT_SETTINGS     = 12;
    public static final int HDT_SXMINFO      = 13;
    public static final int HDT_DRIVEMODE    = 14;
    public static final int HDT_EDITUSER     = 17;
    public static final int HDT_DRIVING_AIDS = 18;
    public static final int HDT_INFINITI     = 19;

    public static final class OemScreen {
        public final int id;
        public final String labelEs;
        public final String labelEn;
        public final String tag;

        public OemScreen(int id, String labelEs, String labelEn, String tag) {
            this.id = id;
            this.labelEs = labelEs;
            this.labelEn = labelEn;
            this.tag = tag;
        }

        public String getLabel() {
            return I18n.isSpanish() ? labelEs : labelEn;
        }
    }

    public static final OemScreen[] OEM_SCREENS = new OemScreen[]{
        new OemScreen(HDT_PHONE,        "Teléfono",         "Phone",        "TEL"),
        new OemScreen(HDT_SETTINGS,     "Ajustes OEM",      "OEM Settings", "CFG"),
        new OemScreen(HDT_INFO,         "Información",      "Info Menu",    "INF"),
        new OemScreen(HDT_DRIVEMODE,    "Modo Manejo",      "Drive Mode",   "DRV"),
        new OemScreen(HDT_DRIVING_AIDS, "Asistencias",      "Driving Aids", "AID"),
        new OemScreen(HDT_SXMINFO,      "SiriusXM Info",    "SiriusXM",     "SXM"),
        new OemScreen(HDT_CARWINGS,     "Servicios Conect.","Carwings",     "CAR"),
        new OemScreen(HDT_EDITUSER,     "Editar Usuario",   "Edit User",    "USR"),
        new OemScreen(HDT_INFINITI,     "Pantalla Infiniti","Infiniti",     "INF")
    };

    private static final SimpleDateFormat CLOCK_FMT = new SimpleDateFormat("HH:mm", Locale.US);

    private OemBridge() {}

    public static boolean openNativeScreen(Context ctx, int eventId) {
        try {
            Class<?> mgrCls = Class.forName("com.ygomi.ivi.VirtualHDTManager");
            Object mgr = mgrCls.getConstructor().newInstance();
            Method getSvc = mgrCls.getMethod("getService");
            Object svc = getSvc.invoke(mgr);
            if (svc == null) {
                toast(ctx, I18n.t("Servicio OEM HDT no disponible", "OEM HDT service unavailable"));
                return false;
            }
            Method notify = svc.getClass().getMethod("hdtNotifyPressingNativeSwitch", int.class);
            notify.invoke(svc, Integer.valueOf(eventId));
            return true;
        } catch (Throwable t) {
            toast(ctx, I18n.t("Pantalla OEM no disponible en este dispositivo",
                    "OEM screen unavailable on this device"));
            return false;
        }
    }

    public static String getVehicleClockText() {
        try {
            Class<?> clkCls = Class.forName("com.ygomi.ivi.VirtualVehicleClockManager");
            Object clk = clkCls.getConstructor().newInstance();
            Method m = clkCls.getMethod("getLocTime");
            Object val = m.invoke(clk);
            if (val != null) {
                String s = String.valueOf(val).trim();
                if (s.length() >= 4 && s.contains(":")) {
                    return s.length() > 5 ? s.substring(0, 5) : s;
                }
            }
        } catch (Throwable ignored) {}
        return CLOCK_FMT.format(new Date());
    }

    public static void notifyHomeReady(Context ctx) {
        try {
            Intent i = new Intent("com.ygomi.intent.action.CURRENT_HOME_PAGE");
            i.putExtra("page", 0);
            ctx.sendBroadcast(i);
        } catch (Exception ignored) {}
    }

    public static void openOemAppGarage(Context ctx) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.setComponent(new ComponentName("com.connexis.launcher", "com.connexis.launcher.Launcher"));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            ctx.startActivity(i);
        } catch (Exception e) {
            toast(ctx, I18n.t("App Garage OEM no encontrado", "OEM App Garage not found"));
        }
    }

    public static void openAndroidSettings(Context ctx) {
        try {
            Intent i = new Intent(Settings.ACTION_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            toast(ctx, I18n.t("No se pudo abrir Ajustes", "Unable to open Settings"));
        }
    }

    public static boolean isHomeAliasEnabled(Context ctx) {
        try {
            ComponentName cn = new ComponentName(ctx, "org.openit5.launcher.HomeAlias");
            int state = ctx.getPackageManager().getComponentEnabledSetting(cn);
            return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean setHomeAliasEnabled(Context ctx, boolean enabled) {
        try {
            ComponentName cn = new ComponentName(ctx, "org.openit5.launcher.HomeAlias");
            int newState = enabled
                    ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
            ctx.getPackageManager().setComponentEnabledSetting(
                    cn, newState, PackageManager.DONT_KILL_APP);
            return true;
        } catch (Exception e) {
            toast(ctx, I18n.t("Error cambiando estado Home", "Failed toggling Home alias"));
            return false;
        }
    }

    public static String getCurrentDefaultHomePackage(Context ctx) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = ctx.getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null && ri.activityInfo.packageName != null) {
                return ri.activityInfo.packageName;
            }
        } catch (Exception ignored) {}
        return I18n.t("desconocido", "unknown");
    }

    public static void promptHomeChooser(Context ctx) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(Intent.createChooser(i,
                    I18n.t("Seleccionar Home / Launcher", "Select Home / Launcher")));
        } catch (Exception e) {
            toast(ctx, I18n.t("No se pudo abrir selector Home", "Unable to open Home chooser"));
        }
    }

    private static void toast(Context ctx, String msg) {
        try {
            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {}
    }
}
