package com.classicfoo.compass;

import android.app.Activity;
import android.os.Bundle;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.content.Context;
import android.view.Surface;
import android.view.View;
import android.view.WindowManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

public final class MainActivity extends Activity implements SensorEventListener {
    private SensorManager manager;
    private Sensor rotation, accelerometer, magnetometer;
    private final float[] gravity = new float[3], magnetic = new float[3];
    private final float[] matrix = new float[9], adjusted = new float[9], angles = new float[3];
    private boolean haveGravity, haveMagnetic, usingRotation, available, gotHeading;
    private int accuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM;
    private double heading;
    private boolean tilted;
    private CompassView compass;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        manager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        rotation = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        compass = new CompassView(this);
        compass.setOnApplyWindowInsetsListener((v, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 35) {
                android.graphics.Insets safe = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            }
            return insets;
        });
        setContentView(compass);
    }

    @Override protected void onResume() {
        super.onResume();
        gotHeading = false;
        haveGravity = false;
        haveMagnetic = false;
        accuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM;
        // Rotation-vector azimuth is magnetic north; never use GAME_ROTATION_VECTOR.
        usingRotation = magnetometer != null && rotation != null &&
                manager.registerListener(this, rotation, SensorManager.SENSOR_DELAY_UI);
        if (!usingRotation && magnetometer != null && accelerometer != null) {
            boolean acc = manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
            boolean mag = manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
            available = acc && mag;
        } else {
            available = usingRotation;
            if (usingRotation) manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
        }
        compass.invalidate();
    }

    @Override protected void onPause() {
        manager.unregisterListener(this);
        super.onPause();
    }

    @Override public void onAccuracyChanged(Sensor sensor, int value) {
        if (sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            accuracy = value;
            compass.invalidate();
        }
    }

    @Override public void onSensorChanged(SensorEvent e) {
        if (!available) return;
        int type = e.sensor.getType();
        if (type == Sensor.TYPE_MAGNETIC_FIELD) {
            accuracy = e.accuracy;
            if (usingRotation) { compass.invalidate(); return; }
            System.arraycopy(e.values, 0, magnetic, 0, 3);
            haveMagnetic = true;
        } else if (type == Sensor.TYPE_ACCELEROMETER && !usingRotation) {
            if (!haveGravity) System.arraycopy(e.values, 0, gravity, 0, 3);
            else for (int i = 0; i < 3; i++) gravity[i] = gravity[i] * 0.8f + e.values[i] * 0.2f;
            haveGravity = true;
        }
        if (usingRotation) {
            if (type != Sensor.TYPE_ROTATION_VECTOR) return;
            SensorManager.getRotationMatrixFromVector(matrix, e.values);
        } else {
            if (!haveGravity || !haveMagnetic || !SensorManager.getRotationMatrix(matrix, null, gravity, magnetic)) return;
        }
        int axisX = SensorManager.AXIS_X, axisY = SensorManager.AXIS_Y;
        switch (getWindowManager().getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90: axisX = SensorManager.AXIS_Y; axisY = SensorManager.AXIS_MINUS_X; break;
            case Surface.ROTATION_180: axisX = SensorManager.AXIS_MINUS_X; axisY = SensorManager.AXIS_MINUS_Y; break;
            case Surface.ROTATION_270: axisX = SensorManager.AXIS_MINUS_Y; axisY = SensorManager.AXIS_X; break;
        }
        if (!SensorManager.remapCoordinateSystem(matrix, axisX, axisY, adjusted)) return;
        SensorManager.getOrientation(adjusted, angles);
        double next = Heading.normalize(Math.toDegrees(angles[0]));
        if (!Double.isFinite(next)) return;
        // A nearly vertical phone has an unstable top-edge azimuth.
        tilted = Math.abs(angles[1]) > Math.toRadians(65);
        heading = gotHeading ? Heading.smooth(heading, next, 0.25) : next;
        gotHeading = true;
        compass.invalidate();
    }

    private final class CompassView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int ink = Color.rgb(18,18,18), muted = Color.rgb(105,105,105);
        private final Typeface sans = Typeface.create("sans-serif", Typeface.NORMAL);
        private final Typeface bold = Typeface.create("sans-serif-medium", Typeface.NORMAL);

        CompassView(Context context) {
            super(context);
            setBackgroundColor(Color.rgb(250,250,248));
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }

        private void text(Canvas c, String s, float x, float y, float size, int color, Typeface font) {
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(font);
            paint.setTextSize(size);
            paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(s, x, y - (paint.ascent() + paint.descent()) / 2, paint);
        }
        private void line(Canvas c, float x, float y, float a, float b, int color, float width) {
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(x,y,a,b,paint);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth() - getPaddingLeft() - getPaddingRight();
            float h = getHeight() - getPaddingTop() - getPaddingBottom();
            if (w <= 0 || h <= 0) return;
            c.save();
            c.translate(getPaddingLeft(), getPaddingTop());
            // A single scalable layout fits compact phones and tablets.
            float scale = Math.min(w/360f,h/590f);
            c.translate(w/2f,h/2f);
            c.scale(scale,scale);
            text(c,"COMPASS",0,-260,14,muted,bold);
            text(c,gotHeading ? Heading.rounded(heading)+"°" : "—",0,-172,77,ink,sans);
            text(c,gotHeading ? Heading.direction(heading) : "—",0,-108,24,ink,bold);
            float cy = 75, radius = 143;
            double currentHeading = gotHeading ? heading : 0;
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Color.rgb(213,213,210));
            paint.setStrokeWidth(1);
            c.drawCircle(0,cy,radius,paint);
            for (int d=0; d<360; d+=5) {
                double a = Math.toRadians(d-currentHeading-90);
                float len = d%30==0 ? 13 : d%10==0 ? 8 : 4;
                float x1=(float)Math.cos(a)*(radius-3), y1=(float)Math.sin(a)*(radius-3)+cy;
                float x2=(float)Math.cos(a)*(radius-3-len), y2=(float)Math.sin(a)*(radius-3-len)+cy;
                line(c,x1,y1,x2,y2,d%30==0?ink:muted,d%30==0?1.5f:0.85f);
                if (d%90==0) {
                    String label = new String[]{"N","E","S","W"}[d/90];
                    text(c,label,(float)Math.cos(a)*104,cy+(float)Math.sin(a)*104,22,d==0?ink:muted,bold);
                } else if (d%45==0) {
                    text(c,Heading.direction(d),(float)Math.cos(a)*105,cy+(float)Math.sin(a)*105,12,muted,sans);
                }
            }
            // North needle turns under a fixed top index. No fake heading when unavailable.
            if (gotHeading) {
                c.save(); c.translate(0,cy); c.rotate((float)-currentHeading);
                Path north = new Path(); north.moveTo(0,-78); north.lineTo(9,0); north.lineTo(-9,0); north.close();
                paint.setStyle(Paint.Style.FILL); paint.setColor(Color.rgb(198, 40, 40)); c.drawPath(north,paint);
                Path south = new Path(); south.moveTo(0,78); south.lineTo(9,0); south.lineTo(-9,0); south.close();
                paint.setColor(Color.rgb(194,194,191)); c.drawPath(south,paint);
                c.restore();
                paint.setColor(ink); c.drawCircle(0,cy,4,paint);
            }
            Path index = new Path(); index.moveTo(0,cy-radius+4); index.lineTo(-7,cy-radius-10); index.lineTo(7,cy-radius-10); index.close();
            paint.setStyle(Paint.Style.FILL); paint.setColor(ink); c.drawPath(index,paint);
            String status = !available ? "Compass sensor unavailable" :
                !gotHeading ? "Finding heading…" :
                accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW ? "Move your phone in a figure 8" :
                tilted ? "Hold your phone flat" : "Magnetic north";
            text(c,status,0,261,14,muted,sans);
            // Avoid screen reader announcement spam: expose updated content without live region.
            String readable = gotHeading ? Heading.rounded(heading)+" degrees "+Heading.direction(heading)+". "+status : status;
            if (!readable.contentEquals(getContentDescription() == null ? "" : getContentDescription())) setContentDescription(readable);
            c.restore();
        }
    }
}
