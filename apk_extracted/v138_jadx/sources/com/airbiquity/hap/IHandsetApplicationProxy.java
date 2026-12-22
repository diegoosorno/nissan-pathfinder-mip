package com.airbiquity.hap;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import com.airbiquity.hap.IHapCallback;

/* loaded from: classes.dex */
public interface IHandsetApplicationProxy extends IInterface {
    int aqHapInit(String str, String str2, String str3, IHapCallback iHapCallback);

    boolean aqSendMsg(int i, int i2, byte[] bArr, String str);

    int getBrandCode();

    String getHuType();

    public static abstract class Stub extends Binder implements IHandsetApplicationProxy {
        private static final String DESCRIPTOR = "com.airbiquity.hap.IHandsetApplicationProxy";
        static final int TRANSACTION_aqHapInit = 1;
        static final int TRANSACTION_aqSendMsg = 2;
        static final int TRANSACTION_getBrandCode = 3;
        static final int TRANSACTION_getHuType = 4;

        public Stub() {
            attachInterface(this, DESCRIPTOR);
        }

        public static IHandsetApplicationProxy asInterface(IBinder iBinder) {
            if (iBinder == null) {
                return null;
            }
            IInterface queryLocalInterface = iBinder.queryLocalInterface(DESCRIPTOR);
            if (queryLocalInterface != null && (queryLocalInterface instanceof IHandsetApplicationProxy)) {
                return (IHandsetApplicationProxy) queryLocalInterface;
            }
            return new Proxy(iBinder);
        }

        @Override // android.os.IInterface
        public IBinder asBinder() {
            return this;
        }

        @Override // android.os.Binder
        public boolean onTransact(int i, Parcel parcel, Parcel parcel2, int i2) {
            switch (i) {
                case 1:
                    parcel.enforceInterface(DESCRIPTOR);
                    int aqHapInit = aqHapInit(parcel.readString(), parcel.readString(), parcel.readString(), IHapCallback.Stub.asInterface(parcel.readStrongBinder()));
                    parcel2.writeNoException();
                    parcel2.writeInt(aqHapInit);
                    return true;
                case 2:
                    parcel.enforceInterface(DESCRIPTOR);
                    boolean aqSendMsg = aqSendMsg(parcel.readInt(), parcel.readInt(), parcel.createByteArray(), parcel.readString());
                    parcel2.writeNoException();
                    parcel2.writeInt(aqSendMsg ? 1 : 0);
                    return true;
                case 3:
                    parcel.enforceInterface(DESCRIPTOR);
                    int brandCode = getBrandCode();
                    parcel2.writeNoException();
                    parcel2.writeInt(brandCode);
                    return true;
                case 4:
                    parcel.enforceInterface(DESCRIPTOR);
                    String huType = getHuType();
                    parcel2.writeNoException();
                    parcel2.writeString(huType);
                    return true;
                case 1598968902:
                    parcel2.writeString(DESCRIPTOR);
                    return true;
                default:
                    return super.onTransact(i, parcel, parcel2, i2);
            }
        }

        private static class Proxy implements IHandsetApplicationProxy {
            private IBinder mRemote;

            Proxy(IBinder iBinder) {
                this.mRemote = iBinder;
            }

            @Override // android.os.IInterface
            public IBinder asBinder() {
                return this.mRemote;
            }

            public String getInterfaceDescriptor() {
                return Stub.DESCRIPTOR;
            }

            @Override // com.airbiquity.hap.IHandsetApplicationProxy
            public int aqHapInit(String str, String str2, String str3, IHapCallback iHapCallback) {
                Parcel obtain = Parcel.obtain();
                Parcel obtain2 = Parcel.obtain();
                try {
                    obtain.writeInterfaceToken(Stub.DESCRIPTOR);
                    obtain.writeString(str);
                    obtain.writeString(str2);
                    obtain.writeString(str3);
                    obtain.writeStrongBinder(iHapCallback != null ? iHapCallback.asBinder() : null);
                    this.mRemote.transact(1, obtain, obtain2, 0);
                    obtain2.readException();
                    return obtain2.readInt();
                } finally {
                    obtain2.recycle();
                    obtain.recycle();
                }
            }

            @Override // com.airbiquity.hap.IHandsetApplicationProxy
            public boolean aqSendMsg(int i, int i2, byte[] bArr, String str) {
                Parcel obtain = Parcel.obtain();
                Parcel obtain2 = Parcel.obtain();
                try {
                    obtain.writeInterfaceToken(Stub.DESCRIPTOR);
                    obtain.writeInt(i);
                    obtain.writeInt(i2);
                    obtain.writeByteArray(bArr);
                    obtain.writeString(str);
                    this.mRemote.transact(2, obtain, obtain2, 0);
                    obtain2.readException();
                    return obtain2.readInt() != 0;
                } finally {
                    obtain2.recycle();
                    obtain.recycle();
                }
            }

            @Override // com.airbiquity.hap.IHandsetApplicationProxy
            public int getBrandCode() {
                Parcel obtain = Parcel.obtain();
                Parcel obtain2 = Parcel.obtain();
                try {
                    obtain.writeInterfaceToken(Stub.DESCRIPTOR);
                    this.mRemote.transact(3, obtain, obtain2, 0);
                    obtain2.readException();
                    return obtain2.readInt();
                } finally {
                    obtain2.recycle();
                    obtain.recycle();
                }
            }

            @Override // com.airbiquity.hap.IHandsetApplicationProxy
            public String getHuType() {
                Parcel obtain = Parcel.obtain();
                Parcel obtain2 = Parcel.obtain();
                try {
                    obtain.writeInterfaceToken(Stub.DESCRIPTOR);
                    this.mRemote.transact(4, obtain, obtain2, 0);
                    obtain2.readException();
                    return obtain2.readString();
                } finally {
                    obtain2.recycle();
                    obtain.recycle();
                }
            }
        }
    }
}
