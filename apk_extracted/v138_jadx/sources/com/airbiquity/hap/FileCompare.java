package com.airbiquity.hap;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.math.BigInteger;
import java.security.MessageDigest;

/* loaded from: classes.dex */
public class FileCompare {
    private static String MD5 = "MD5";

    public static String getFileMD5(File file) {
        if (!file.isFile()) {
            return null;
        }
        byte[] bArr = new byte[1024];
        MessageDigest messageDigest = MessageDigest.getInstance(MD5);
        FileInputStream fileInputStream = new FileInputStream(file);
        while (true) {
            int read = fileInputStream.read(bArr, 0, 1024);
            if (read != -1) {
                messageDigest.update(bArr, 0, read);
            } else {
                fileInputStream.close();
                return new BigInteger(1, messageDigest.digest()).toString(16);
            }
        }
    }

    public static String getFileMD5(InputStream inputStream) {
        byte[] bArr = new byte[1024];
        MessageDigest messageDigest = MessageDigest.getInstance(MD5);
        while (true) {
            int read = inputStream.read(bArr, 0, 1024);
            if (read != -1) {
                messageDigest.update(bArr, 0, read);
            } else {
                inputStream.close();
                return new BigInteger(1, messageDigest.digest()).toString(16);
            }
        }
    }
}
