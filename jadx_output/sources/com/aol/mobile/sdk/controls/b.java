package com.aol.mobile.sdk.controls;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;
import com.aol.mobile.sdk.controls.ContentControls;
import com.aol.mobile.sdk.controls.utils.ViewUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

/* loaded from: classes.dex */
public class b extends BaseAdapter {
    private final List<a> a = new ArrayList();

    public static class a {
        public final EnumC0001a a;
        public final int b;
        int c;
        int d;
        Drawable e;
        String f;
        boolean g;

        /* renamed from: com.aol.mobile.sdk.controls.b$a$a, reason: collision with other inner class name */
        public enum EnumC0001a {
            AUDIO,
            CC,
            TITLE,
            CLOSE
        }

        a(int i, ContentControls.ViewModel.TrackOptionVM trackOptionVM, Drawable drawable, EnumC0001a enumC0001a, int i2) {
            this.c = i;
            this.d = trackOptionVM.isSelected ? 0 : 4;
            this.e = drawable;
            this.f = trackOptionVM.title;
            this.a = enumC0001a;
            this.b = i2;
        }

        a(int i, String str) {
            this.c = i;
            this.d = 8;
            this.f = str;
            this.a = EnumC0001a.TITLE;
            this.b = -1;
        }

        a(int i, String str, Drawable drawable) {
            this.c = i;
            this.d = 0;
            this.f = str;
            this.e = drawable;
            this.g = true;
            this.a = EnumC0001a.CLOSE;
            this.b = -1;
        }
    }

    /* renamed from: com.aol.mobile.sdk.controls.b$b, reason: collision with other inner class name */
    static class C0002b {
        final TextView a;
        final ImageView b;
        final View c;

        private C0002b(TextView textView, ImageView imageView, View view) {
            this.a = textView;
            this.b = imageView;
            this.c = view;
        }
    }

    public void a(int i) {
        a aVar = this.a.get(i);
        if (aVar.a == a.EnumC0001a.CC || aVar.a == a.EnumC0001a.AUDIO) {
            Iterator<a> it = this.a.iterator();
            while (it.hasNext()) {
                a next = it.next();
                if (next.a == aVar.a) {
                    next.d = next == aVar ? 0 : 4;
                }
            }
        }
        notifyDataSetInvalidated();
    }

    public void a(Context context, LinkedList<ContentControls.ViewModel.TrackOptionVM> linkedList, LinkedList<ContentControls.ViewModel.TrackOptionVM> linkedList2) {
        Resources resources = context.getResources();
        int color = resources.getColor(R.color.tracks_header_color);
        int color2 = resources.getColor(R.color.track_title_color);
        Drawable drawable = resources.getDrawable(R.drawable.ic_track_selected);
        Drawable drawable2 = resources.getDrawable(R.drawable.ic_tracks_close);
        this.a.clear();
        if (!linkedList.isEmpty()) {
            this.a.add(new a(color, resources.getString(R.string.audio_tracks_title)));
            Iterator<ContentControls.ViewModel.TrackOptionVM> it = linkedList.iterator();
            while (it.hasNext()) {
                ContentControls.ViewModel.TrackOptionVM next = it.next();
                this.a.add(new a(color2, next, drawable, a.EnumC0001a.AUDIO, linkedList.indexOf(next)));
            }
        }
        if (!linkedList2.isEmpty()) {
            this.a.add(new a(color, resources.getString(R.string.text_tracks_title)));
            Iterator<ContentControls.ViewModel.TrackOptionVM> it2 = linkedList2.iterator();
            while (it2.hasNext()) {
                ContentControls.ViewModel.TrackOptionVM next2 = it2.next();
                this.a.add(new a(color2, next2, drawable, a.EnumC0001a.CC, linkedList2.indexOf(next2)));
            }
        }
        this.a.add(new a(color2, resources.getString(R.string.track_close_title), drawable2));
        notifyDataSetInvalidated();
    }

    @Override // android.widget.BaseAdapter, android.widget.ListAdapter
    public boolean areAllItemsEnabled() {
        return false;
    }

    @Override // android.widget.Adapter
    /* renamed from: b, reason: merged with bridge method [inline-methods] */
    public a getItem(int i) {
        return this.a.get(i);
    }

    @Override // android.widget.Adapter
    public int getCount() {
        return this.a.size();
    }

    @Override // android.widget.Adapter
    public long getItemId(int i) {
        return i;
    }

    @Override // android.widget.Adapter
    public View getView(int i, View view, ViewGroup viewGroup) {
        if (view == null) {
            view = View.inflate(viewGroup.getContext(), R.layout.track_item_view, null);
            view.setTag(new C0002b((TextView) ViewUtils.findView(view, R.id.track_title), (ImageView) ViewUtils.findView(view, R.id.track_check_image), ViewUtils.findView(view, R.id.track_divider)));
        }
        C0002b c0002b = (C0002b) view.getTag();
        a item = getItem(i);
        c0002b.b.setVisibility(item.d);
        c0002b.b.setImageDrawable(item.e);
        c0002b.a.setText(item.f);
        c0002b.a.setTextColor(item.c);
        c0002b.c.setVisibility(item.g ? 0 : 8);
        return view;
    }

    @Override // android.widget.BaseAdapter, android.widget.ListAdapter
    public boolean isEnabled(int i) {
        return getItem(i).d != 8;
    }
}
