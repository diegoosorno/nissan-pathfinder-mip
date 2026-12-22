package a;

import java.net.Socket;

/* loaded from: classes.dex */
public class b implements a {
    @Override // a.a
    public Object[] a(int i, Socket socket) {
        if (i != 0) {
            return null;
        }
        return new Object[]{socket.getInputStream(), socket.getOutputStream()};
    }
}
