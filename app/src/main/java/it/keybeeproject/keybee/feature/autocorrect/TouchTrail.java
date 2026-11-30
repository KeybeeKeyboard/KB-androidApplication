package it.keybeeproject.keybee.feature.autocorrect;

import java.util.Arrays;

public final class TouchTrail {

    private static final int INITIAL_CAPACITY = 32;

    private float[] touchX = new float[INITIAL_CAPACITY];
    private float[] touchY = new float[INITIAL_CAPACITY];
    private int size;

    public void record(int position, float x, float y) {
        if (position < 0) {
            return;
        }
        ensureCapacity(position + 1);
        if (position > size) {
            Arrays.fill(touchX, size, position, Float.NaN);
            Arrays.fill(touchY, size, position, Float.NaN);
        }
        touchX[position] = x;
        touchY[position] = y;
        size = position + 1;
    }

    public float[][] getTouches(String typedWord) {
        if (typedWord.length() > size) {
            return null;
        }
        int tapCount = WordForm.countTaps(typedWord);
        float[][] touches = new float[2][tapCount];
        int tap = 0;
        for (int i = 0; i < typedWord.length(); i++) {
            if (typedWord.charAt(i) == WordForm.APOSTROPHE) {
                continue;
            }
            if (Float.isNaN(touchX[i])) {
                return null;
            }
            touches[0][tap] = touchX[i];
            touches[1][tap] = touchY[i];
            tap++;
        }
        return touches;
    }

    private void ensureCapacity(int capacity) {
        if (capacity <= touchX.length) {
            return;
        }
        int newCapacity = Math.max(capacity, touchX.length * 2);
        touchX = Arrays.copyOf(touchX, newCapacity);
        touchY = Arrays.copyOf(touchY, newCapacity);
    }
}
