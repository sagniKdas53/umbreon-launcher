package com.aol.mobile.sdk.renderer;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.WindowManager;

/* loaded from: classes.dex */
public final class m {
    private final a a;
    private final SensorManager b;
    private final WindowManager c;
    private final Sensor d;
    private final SensorEventListener e = new SensorEventListener() { // from class: com.aol.mobile.sdk.renderer.m.1
        private final float[] b = new float[9];
        private final float[] c = new float[3];
        private float[] d;

        private boolean a(float[] fArr, float[] fArr2) {
            return Math.abs(fArr[0] - fArr2[0]) > 1.0E-11f || Math.abs(fArr[1] - fArr2[1]) > 1.0E-11f || Math.abs(fArr[2] - fArr2[2]) > 1.0E-11f;
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent sensorEvent) {
            if (sensorEvent.accuracy != 0 && sensorEvent.sensor.getType() == 11) {
                float[] fArr = new float[9];
                SensorManager.getRotationMatrixFromVector(fArr, sensorEvent.values);
                switch (m.this.c.getDefaultDisplay().getRotation()) {
                    case 1:
                        SensorManager.remapCoordinateSystem(fArr, 1, 130, this.b);
                        break;
                    case 2:
                        SensorManager.remapCoordinateSystem(fArr, 130, 1, this.b);
                        break;
                    case 3:
                        SensorManager.remapCoordinateSystem(fArr, 1, 2, this.b);
                        break;
                    default:
                        SensorManager.remapCoordinateSystem(fArr, 2, 1, this.b);
                        break;
                }
                SensorManager.getOrientation(this.b, this.c);
                float[] fArr2 = this.d;
                if (fArr2 == null || !a(fArr2, this.c)) {
                    this.d = new float[3];
                } else {
                    a aVar = m.this.a;
                    float[] fArr3 = this.c;
                    aVar.a(fArr3[0], fArr3[1], fArr3[2]);
                }
                float[] fArr4 = this.c;
                float[] fArr5 = this.d;
                System.arraycopy(fArr4, 0, fArr5, 0, fArr5.length);
            }
        }
    };

    public interface a {
        void a(float f, float f2, float f3);
    }

    public m(Context context, a aVar) {
        this.a = aVar;
        this.b = (SensorManager) context.getSystemService("sensor");
        this.c = (WindowManager) context.getSystemService("window");
        this.d = this.b.getDefaultSensor(11);
        Sensor sensor = this.d;
        if (sensor != null) {
            this.b.registerListener(this.e, sensor, 0);
        }
    }

    public void a() {
        if (this.d != null) {
            this.b.unregisterListener(this.e);
        }
    }
}
