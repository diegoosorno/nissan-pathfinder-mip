package a;

import java.io.DataInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;

/* loaded from: classes.dex */
class i extends e {
    static boolean i = true;
    public int g;
    byte[] h;

    public i(int i2) {
        super(i2, null, 0);
        this.h = new byte[3];
        this.h[0] = 5;
        this.h[1] = (byte) i2;
        this.h[2] = 0;
    }

    public i(int i2, InetAddress inetAddress, int i3) {
        super(i2, inetAddress, i3);
        byte[] address;
        this.e = inetAddress == null ? "0.0.0.0" : inetAddress.getHostName();
        this.f7b = 5;
        if (inetAddress == null) {
            address = new byte[]{0, 0, 0, 0};
        } else {
            address = inetAddress.getAddress();
        }
        this.g = address.length == 4 ? 1 : 4;
        this.h = new byte[address.length + 6];
        this.h[0] = 5;
        this.h[1] = (byte) this.d;
        this.h[2] = 0;
        this.h[3] = (byte) this.g;
        System.arraycopy(address, 0, this.h, 4, address.length);
        this.h[this.h.length - 2] = (byte) (i3 >> 8);
        this.h[this.h.length - 1] = (byte) i3;
    }

    public i(int i2, String str, int i3) {
        super(i2, null, i3);
        this.e = str;
        this.f7b = 5;
        this.g = 3;
        byte[] bytes = str.getBytes();
        this.h = new byte[bytes.length + 7];
        this.h[0] = 5;
        this.h[1] = (byte) this.d;
        this.h[2] = 0;
        this.h[3] = 3;
        this.h[4] = (byte) bytes.length;
        System.arraycopy(bytes, 0, this.h, 5, bytes.length);
        this.h[this.h.length - 2] = (byte) (i3 >> 8);
        this.h[this.h.length - 1] = (byte) i3;
    }

    public i(InputStream inputStream) {
        this(inputStream, true);
    }

    public i(InputStream inputStream, boolean z) {
        a(inputStream, z);
    }

    public void a(InputStream inputStream, boolean z) {
        this.h = null;
        this.f6a = null;
        DataInputStream dataInputStream = new DataInputStream(inputStream);
        this.f7b = dataInputStream.readUnsignedByte();
        this.d = dataInputStream.readUnsignedByte();
        if (z && this.d != 0) {
            throw new k(this.d);
        }
        dataInputStream.readUnsignedByte();
        this.g = dataInputStream.readUnsignedByte();
        switch (this.g) {
            case 1:
                byte[] bArr = new byte[4];
                dataInputStream.readFully(bArr);
                this.e = a(bArr, 0);
                break;
            case 2:
            default:
                throw new k(393216);
            case 3:
                byte[] bArr2 = new byte[dataInputStream.readUnsignedByte()];
                dataInputStream.readFully(bArr2);
                this.e = new String(bArr2);
                break;
            case 4:
                byte[] bArr3 = new byte[16];
                dataInputStream.readFully(bArr3);
                this.e = b(bArr3, 0);
                break;
        }
        this.c = dataInputStream.readUnsignedShort();
        if (this.g != 3 && i) {
            try {
                this.f6a = InetAddress.getByName(this.e);
            } catch (UnknownHostException e) {
            }
        }
    }

    @Override // a.e
    public void a(OutputStream outputStream) {
        i iVar;
        if (this.h == null) {
            if (this.g == 3) {
                iVar = new i(this.d, this.e, this.c);
            } else {
                if (this.f6a == null) {
                    try {
                        this.f6a = InetAddress.getByName(this.e);
                    } catch (UnknownHostException e) {
                        throw new k(393216);
                    }
                }
                iVar = new i(this.d, this.f6a, this.c);
            }
            this.h = iVar.h;
        }
        outputStream.write(this.h);
    }

    @Override // a.e
    public InetAddress a() {
        if (this.f6a != null) {
            return this.f6a;
        }
        InetAddress byName = InetAddress.getByName(this.e);
        this.f6a = byName;
        return byName;
    }

    @Override // a.e
    public String toString() {
        return "Socks5Message:\nVN   " + this.f7b + "\nCMD  " + this.d + "\nATYP " + this.g + "\nADDR " + this.e + "\nPORT " + this.c + "\n";
    }
}
