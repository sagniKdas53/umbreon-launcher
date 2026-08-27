package org.schema;

import android.text.TextUtils;
import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

/* loaded from: classes2.dex */
public class Id implements Serializable {

    @SerializedName("@id")
    private String id;

    protected boolean canEqual(Object obj) {
        return obj instanceof Id;
    }

    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof Id)) {
            return false;
        }
        Id id = (Id) obj;
        if (!id.canEqual(this)) {
            return false;
        }
        String id2 = getId();
        String id3 = id.getId();
        return id2 != null ? id2.equals(id3) : id3 == null;
    }

    public int hashCode() {
        String id = getId();
        return 59 + (id == null ? 43 : id.hashCode());
    }

    public String toString() {
        return "Id(id=" + getId() + ")";
    }

    public String getId() {
        if (TextUtils.isEmpty(this.id)) {
            return null;
        }
        return this.id;
    }
}
