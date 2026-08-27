package com.evie.common.licenses;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.evie.common.R;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import timber.log.Timber;

/* loaded from: classes.dex */
public class LicenseDialogFragment extends DialogFragment {
    private int licenseRawRes;

    public static LicenseDialogFragment newInstance(int i) {
        LicenseDialogFragment licenseDialogFragment = new LicenseDialogFragment();
        Bundle bundle = new Bundle();
        bundle.putInt("license_raw_resource_extra", i);
        licenseDialogFragment.setArguments(bundle);
        return licenseDialogFragment;
    }

    /* JADX WARN: Not initialized variable reg: 3, insn: 0x00bd: MOVE (r7 I:??[OBJECT, ARRAY]) = (r3 I:??[OBJECT, ARRAY]), block:B:59:0x00bc */
    /* JADX WARN: Unreachable blocks removed: 1, instructions: 1 */
    @Override // android.app.DialogFragment
    public Dialog onCreateDialog(Bundle bundle) {
        InputStream inputStream;
        BufferedReader bufferedReader;
        BufferedReader bufferedReader2;
        String str;
        StringBuilder sb;
        Bundle arguments = getArguments();
        if (arguments != null) {
            this.licenseRawRes = arguments.getInt("license_raw_resource_extra");
        }
        BufferedReader bufferedReader3 = null;
        try {
            try {
                sb = new StringBuilder();
                inputStream = getActivity().getResources().openRawResource(this.licenseRawRes);
            } catch (Throwable th) {
                th = th;
                bufferedReader3 = bufferedReader2;
            }
            try {
                bufferedReader = new BufferedReader(new InputStreamReader(inputStream, "UTF-8"));
                try {
                    for (String readLine = bufferedReader.readLine(); readLine != null; readLine = bufferedReader.readLine()) {
                        sb.append(readLine);
                        sb.append('\n');
                    }
                    str = sb.toString();
                    try {
                        bufferedReader.close();
                    } catch (IOException unused) {
                        Timber.e("Error closing bufferedReader.", new Object[0]);
                    }
                    if (inputStream != null) {
                        try {
                            inputStream.close();
                        } catch (IOException unused2) {
                            Timber.e("Error closing inputStream.", new Object[0]);
                        }
                    }
                } catch (Resources.NotFoundException | IOException unused3) {
                    Timber.e("Error reading from licenses.txt", new Object[0]);
                    if (bufferedReader != null) {
                        try {
                            bufferedReader.close();
                        } catch (IOException unused4) {
                            Timber.e("Error closing bufferedReader.", new Object[0]);
                        }
                    }
                    if (inputStream != null) {
                        try {
                            inputStream.close();
                        } catch (IOException unused5) {
                            Timber.e("Error closing inputStream.", new Object[0]);
                        }
                    }
                    str = null;
                    View inflate = LayoutInflater.from(getActivity()).inflate(R.layout.open_source_licenses, (ViewGroup) null);
                    ((TextView) inflate.findViewById(R.id.text)).setText(str);
                    return new AlertDialog.Builder(getActivity()).setTitle(R.string.dialog_open_source_title).setView(inflate).create();
                }
            } catch (Resources.NotFoundException | IOException unused6) {
                bufferedReader = null;
            } catch (Throwable th2) {
                th = th2;
                if (bufferedReader3 != null) {
                    try {
                        bufferedReader3.close();
                    } catch (IOException unused7) {
                        Timber.e("Error closing bufferedReader.", new Object[0]);
                    }
                }
                if (inputStream != null) {
                    try {
                        inputStream.close();
                        throw th;
                    } catch (IOException unused8) {
                        Timber.e("Error closing inputStream.", new Object[0]);
                        throw th;
                    }
                }
                throw th;
            }
        } catch (Resources.NotFoundException | IOException unused9) {
            inputStream = null;
            bufferedReader = null;
        } catch (Throwable th3) {
            th = th3;
            inputStream = null;
        }
        View inflate2 = LayoutInflater.from(getActivity()).inflate(R.layout.open_source_licenses, (ViewGroup) null);
        ((TextView) inflate2.findViewById(R.id.text)).setText(str);
        return new AlertDialog.Builder(getActivity()).setTitle(R.string.dialog_open_source_title).setView(inflate2).create();
    }
}
