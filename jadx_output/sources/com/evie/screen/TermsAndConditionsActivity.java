package com.evie.screen;

import android.os.AsyncTask;
import android.os.Bundle;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import butterknife.BindView;
import butterknife.ButterKnife;
import com.evie.jigsaw.components.content.DialogComponent;
import dagger.android.AndroidInjection;
import is.shortcut.R;
import java.io.IOException;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/* loaded from: classes.dex */
public class TermsAndConditionsActivity extends AppCompatActivity {
    OkHttpClient mClient;

    @BindView
    FrameLayout mDialogLayout;

    @BindView
    ProgressBar mProgress;

    @BindView
    TextView mTextView;

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        AndroidInjection.inject(this);
        super.onCreate(bundle);
        setContentView(R.layout.terms_and_conditions);
        ButterKnife.bind(this);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        setTitle(R.string.terms_and_conditions_title);
        loadText();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadText() {
        this.mTextView.setVisibility(8);
        this.mDialogLayout.removeAllViews();
        this.mDialogLayout.setVisibility(8);
        this.mProgress.setVisibility(0);
        new AsyncTask<Void, Void, String>() { // from class: com.evie.screen.TermsAndConditionsActivity.1
            /* JADX INFO: Access modifiers changed from: protected */
            @Override // android.os.AsyncTask
            public String doInBackground(Void... voidArr) {
                try {
                    Response execute = TermsAndConditionsActivity.this.mClient.newCall(new Request.Builder().url("http://www.evie.com/appflash/tc.html").build()).execute();
                    if (!execute.isSuccessful()) {
                        return null;
                    }
                    String string = execute.body().string();
                    execute.close();
                    return string;
                } catch (IOException unused) {
                    return null;
                }
            }

            /* JADX INFO: Access modifiers changed from: protected */
            @Override // android.os.AsyncTask
            public void onPostExecute(String str) {
                if (str == null) {
                    TermsAndConditionsActivity.this.showErrorDialog();
                    return;
                }
                TermsAndConditionsActivity.this.mTextView.setVisibility(0);
                TermsAndConditionsActivity.this.mTextView.setText(Html.fromHtml(str));
                TermsAndConditionsActivity.this.mTextView.setMovementMethod(LinkMovementMethod.getInstance());
                TermsAndConditionsActivity.this.mDialogLayout.removeAllViews();
                TermsAndConditionsActivity.this.mDialogLayout.setVisibility(8);
                TermsAndConditionsActivity.this.mProgress.setVisibility(8);
            }
        }.execute(new Void[0]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showErrorDialog() {
        this.mTextView.setVisibility(8);
        this.mDialogLayout.removeAllViews();
        this.mDialogLayout.setVisibility(0);
        this.mProgress.setVisibility(8);
        new DialogComponent().setImage(R.drawable.app_flash_icon).setTextResource(R.string.confab_generic_error_text).setSubtextResource(R.string.confab_generic_error_subtext).setPositiveButtonTextResource(R.string.confab_generic_error_button).setPositiveButtonListener(new View.OnClickListener() { // from class: com.evie.screen.-$$Lambda$TermsAndConditionsActivity$NEkRMXVeP96YP3wrDoh2hLwW9BA
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TermsAndConditionsActivity.this.loadText();
            }
        }).inflate(this, this.mDialogLayout);
    }

    @Override // android.app.Activity
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if (menuItem.getItemId() == 16908332) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(menuItem);
    }
}
