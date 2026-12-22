package com.airbiquity.f.c;

import android.util.Log;
import com.airbiquity.h.h;
import com.airbiquity.h.i;
import com.airbiquity.h.m;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.zip.CRC32;

/* loaded from: classes.dex */
public class a {

    /* renamed from: a, reason: collision with root package name */
    private String f343a;

    /* renamed from: b, reason: collision with root package name */
    private String f344b;
    private long c;
    private File d;

    public a(String str, String str2, long j) {
        this.f343a = str;
        this.f344b = str2;
        this.c = j;
        try {
            this.d = new File(com.airbiquity.f.a.a.b(), str.concat(".zip"));
            if (!this.d.exists()) {
                this.d.createNewFile();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void a() {
        do {
            try {
                Log.d("PanAppDownloader", "app download url = " + c().toString());
                long currentTimeMillis = System.currentTimeMillis();
                Log.d("PanAppDownloader", "Download App = " + this.f343a + "--Start at = " + currentTimeMillis);
                i a2 = com.airbiquity.h.c.a(new h(c(), (String) null));
                Log.d("PanAppDownloader", "resp.code = " + a2.f360a);
                if (a2.f360a != 200) {
                    break;
                }
                BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(new FileOutputStream(this.d, true));
                bufferedOutputStream.write(a2.f361b);
                bufferedOutputStream.flush();
                bufferedOutputStream.close();
                long currentTimeMillis2 = System.currentTimeMillis();
                Log.d("PanAppDownloader", "Download App = " + this.f343a + "--End at = " + currentTimeMillis2);
                Log.d("PanAppDownloader", "Download App = " + this.f343a + "--Spend = " + (currentTimeMillis2 - currentTimeMillis));
                Log.d("PanAppDownloader", "---check crc---" + b());
            } catch (FileNotFoundException e) {
                e.printStackTrace();
                return;
            } catch (IOException e2) {
                e2.printStackTrace();
                return;
            }
        } while (!b());
        if (b()) {
            long currentTimeMillis3 = System.currentTimeMillis();
            Log.d("PanAppDownloader", "Unzip App = " + this.f343a + "--Start at = " + currentTimeMillis3);
            File file = new File(com.airbiquity.f.a.a.c(), this.f343a);
            com.airbiquity.b.d.c.a(this.d, file);
            File[] listFiles = file.listFiles();
            if (listFiles != null) {
                for (File file2 : listFiles) {
                    if (file2.getName().endsWith("zip")) {
                        com.airbiquity.b.d.c.a(file2, com.airbiquity.f.a.a.d());
                    }
                }
            }
            long currentTimeMillis4 = System.currentTimeMillis();
            Log.d("PanAppDownloader", "Unzip App = " + this.f343a + "--End at = " + currentTimeMillis4);
            Log.d("PanAppDownloader", "Unzip App = " + this.f343a + "--Spend = " + (currentTimeMillis4 - currentTimeMillis3));
        }
    }

    private boolean b() {
        CRC32 crc32 = new CRC32();
        try {
            FileInputStream fileInputStream = new FileInputStream(this.d);
            byte[] bArr = new byte[1024];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read == -1) {
                    break;
                }
                crc32.update(bArr, 0, read);
            }
            fileInputStream.close();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e2) {
            e2.printStackTrace();
        }
        return crc32.getValue() == this.c;
    }

    private URL c() {
        StringBuffer stringBuffer = new StringBuffer();
        String query = m.b(this.f344b).getQuery();
        if (query != null) {
            String[] split = query.split("&");
            for (String str : split) {
                if (str.contains("starting-index=")) {
                    stringBuffer.append(str.substring(0, str.lastIndexOf("=") + 1) + this.d.length());
                } else {
                    stringBuffer.append(str);
                }
                stringBuffer.append("&");
            }
        }
        Log.d("PanAppDownloader", ((Object) this.f344b.subSequence(0, this.f344b.lastIndexOf("?") + 1)) + stringBuffer.toString());
        return m.b(((Object) this.f344b.subSequence(0, this.f344b.lastIndexOf("?") + 1)) + stringBuffer.toString());
    }
}
