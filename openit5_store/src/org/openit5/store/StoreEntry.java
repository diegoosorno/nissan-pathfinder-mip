package org.openit5.store;

/**
 * Representa una aplicación publicada por OpenIT5 Companion (desde GitHub Releases
 * o cargada localmente en el teléfono).
 */
public final class StoreEntry {
    public String id;
    public String name;
    public String packageName;
    public String author;
    public String category;
    public String githubRepo;
    public String versionName;
    public int versionCode;
    public long sizeBytes;
    public boolean cached;
    public boolean localSideload;
    public boolean hasApk;
    public String sha256;
    public String summaryEs;
    public String summaryEn;

    public String getSummary() {
        String s = I18n.isSpanish() ? summaryEs : summaryEn;
        if (s == null || s.length() == 0) {
            s = (summaryEn != null && summaryEn.length() > 0) ? summaryEn : summaryEs;
        }
        return s != null ? s : "";
    }
}
