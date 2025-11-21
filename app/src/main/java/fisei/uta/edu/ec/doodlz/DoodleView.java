package fisei.uta.edu.ec.doodlz;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.provider.MediaStore;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

import androidx.print.PrintHelper;

import java.util.HashMap;
import java.util.Map;

public class DoodleView extends View {

    private static final float TOUCH_TOLERANCE = 10f;

    private Bitmap bitmap;
    private Canvas bitmapCanvas;
    private final Paint paintScreen;
    private final Paint paintLine;

    private final Map<Integer, Path> pathMap = new HashMap<>();
    private final Map<Integer, Point> previousPointMap = new HashMap<>();

    public DoodleView(Context context, AttributeSet attrs) {
        super(context, attrs);

        paintScreen = new Paint();

        paintLine = new Paint();
        paintLine.setAntiAlias(true);
        paintLine.setColor(Color.BLACK);
        paintLine.setStyle(Paint.Style.STROKE);
        paintLine.setStrokeWidth(5);
        paintLine.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        bitmap = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
        bitmapCanvas = new Canvas(bitmap);
        bitmap.eraseColor(Color.WHITE);
    }

    public void clear() {
        pathMap.clear();
        previousPointMap.clear();
        if (bitmap != null) {
            bitmap.eraseColor(Color.WHITE);
        }
        invalidate();
    }

    public void setDrawingColor(int color) {
        paintLine.setColor(color);
    }

    public int getDrawingColor() {
        return paintLine.getColor();
    }

    public void setLineWidth(int width) {
        paintLine.setStrokeWidth(width);
    }

    public int getLineWidth() {
        return (int) paintLine.getStrokeWidth();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (bitmap != null) {
            canvas.drawBitmap(bitmap, 0, 0, paintScreen);
        }

        for (Integer key : pathMap.keySet()) {
            Path path = pathMap.get(key);
            if (path != null) {
                canvas.drawPath(path, paintLine);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int actionIndex = event.getActionIndex();

        if (action == MotionEvent.ACTION_DOWN ||
                action == MotionEvent.ACTION_POINTER_DOWN) {
            touchStarted(event.getX(actionIndex), event.getY(actionIndex),
                    event.getPointerId(actionIndex));
        } else if (action == MotionEvent.ACTION_UP ||
                action == MotionEvent.ACTION_POINTER_UP) {
            touchEnded(event.getPointerId(actionIndex));
        } else {
            touchMoved(event);
        }

        invalidate();
        return true;
    }

    private void touchStarted(float x, float y, int lineId) {
        Path path;
        Point point;

        if (pathMap.containsKey(lineId)) {
            path = pathMap.get(lineId);
            if (path != null) {
                path.reset();
            } else {
                path = new Path();
                pathMap.put(lineId, path);
            }
            point = previousPointMap.get(lineId);
            if (point == null) {
                point = new Point();
                previousPointMap.put(lineId, point);
            }
        } else {
            path = new Path();
            pathMap.put(lineId, path);
            point = new Point();
            previousPointMap.put(lineId, point);
        }

        path.moveTo(x, y);
        point.x = (int) x;
        point.y = (int) y;
    }

    private void touchMoved(MotionEvent event) {
        for (int i = 0; i < event.getPointerCount(); i++) {
            int pointerId = event.getPointerId(i);
            int pointerIndex = event.findPointerIndex(pointerId);

            if (!pathMap.containsKey(pointerId)) {
                continue;
            }

            float newX = event.getX(pointerIndex);
            float newY = event.getY(pointerIndex);

            Path path = pathMap.get(pointerId);
            Point point = previousPointMap.get(pointerId);
            if (path == null || point == null) {
                continue;
            }

            float deltaX = Math.abs(newX - point.x);
            float deltaY = Math.abs(newY - point.y);

            if (deltaX >= TOUCH_TOLERANCE || deltaY >= TOUCH_TOLERANCE) {
                path.quadTo(point.x, point.y, (newX + point.x) / 2f,
                        (newY + point.y) / 2f);
                point.x = (int) newX;
                point.y = (int) newY;
            }
        }
    }

    private void touchEnded(int lineId) {
        Path path = pathMap.get(lineId);
        if (path != null && bitmapCanvas != null) {
            bitmapCanvas.drawPath(path, paintLine);
            path.reset();
        }
    }

    public void saveImage() {
        if (bitmap == null) return;

        String name = "Doodlz" + System.currentTimeMillis() + ".jpg";

        String location = MediaStore.Images.Media.insertImage(
                getContext().getContentResolver(),
                bitmap,
                name,
                "Doodlz Drawing");

        Context context = getContext();
        if (context == null) return;

        if (location != null) {
            Toast message = Toast.makeText(context,
                    R.string.message_saved,
                    Toast.LENGTH_SHORT);
            message.setGravity(Gravity.CENTER,
                    message.getXOffset() / 2,
                    message.getYOffset() / 2);
            message.show();
        } else {
            Toast message = Toast.makeText(context,
                    R.string.message_error_saving,
                    Toast.LENGTH_SHORT);
            message.setGravity(Gravity.CENTER,
                    message.getXOffset() / 2,
                    message.getYOffset() / 2);
            message.show();
        }
    }

    public void printImage() {
        if (bitmap == null) return;

        Context context = getContext();
        if (context == null) return;

        if (PrintHelper.systemSupportsPrint()) {
            PrintHelper printHelper = new PrintHelper(context);
            printHelper.setScaleMode(PrintHelper.SCALE_MODE_FIT);
            printHelper.printBitmap("Doodlz Image", bitmap);
        } else {
            Toast message = Toast.makeText(context,
                    R.string.message_error_printing,
                    Toast.LENGTH_SHORT);
            message.setGravity(Gravity.CENTER,
                    message.getXOffset() / 2,
                    message.getYOffset() / 2);
            message.show();
        }
    }
}
