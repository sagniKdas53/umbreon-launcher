package com.google.android.gms.internal.measurement;

/* loaded from: classes.dex */
final class zzxx {
    static String zzd(zzud zzudVar) {
        zzxy zzxyVar = new zzxy(zzudVar);
        StringBuilder sb = new StringBuilder(zzxyVar.size());
        for (int i = 0; i < zzxyVar.size(); i++) {
            byte zzal = zzxyVar.zzal(i);
            if (zzal == 34) {
                sb.append("\\\"");
            } else if (zzal == 39) {
                sb.append("\\'");
            } else if (zzal != 92) {
                switch (zzal) {
                    case 7:
                        sb.append("\\a");
                        break;
                    case 8:
                        sb.append("\\b");
                        break;
                    case 9:
                        sb.append("\\t");
                        break;
                    case 10:
                        sb.append("\\n");
                        break;
                    case 11:
                        sb.append("\\v");
                        break;
                    case 12:
                        sb.append("\\f");
                        break;
                    case 13:
                        sb.append("\\r");
                        break;
                    default:
                        if (zzal < 32 || zzal > 126) {
                            sb.append('\\');
                            sb.append((char) (((zzal >>> 6) & 3) + 48));
                            sb.append((char) (((zzal >>> 3) & 7) + 48));
                            sb.append((char) ((zzal & 7) + 48));
                            break;
                        } else {
                            sb.append((char) zzal);
                            break;
                        }
                }
            } else {
                sb.append("\\\\");
            }
        }
        return sb.toString();
    }
}
