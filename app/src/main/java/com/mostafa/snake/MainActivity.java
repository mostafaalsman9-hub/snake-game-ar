package com.mostafa.snake;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.View;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    final boolean ar = Locale.getDefault().getLanguage().equals("ar");
    static final int COLS = 16, ROWS = 24;
    final Handler h = new Handler();
    final Random rnd = new Random();
    final LinkedList<int[]> snake = new LinkedList<int[]>();
    int dx, dy, nx, ny;
    int fx, fy;
    int score;
    boolean over, started;
    long delay;
    float sx, sy;
    SharedPreferences sp;
    Board board;

    final Runnable step = new Runnable() {
        public void run() {
            if (over || !started) return;
            move();
            board.invalidate();
            if (!over) h.postDelayed(this, delay);
        }
    };

    String t(String en, String a) { return ar ? a : en; }

    class Board extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Board(Context c) { super(c); setBackgroundColor(Color.parseColor("#0B1F0E")); }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float d = getResources().getDisplayMetrics().density;
            if (e.getAction() == MotionEvent.ACTION_DOWN) { sx = e.getX(); sy = e.getY(); return true; }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float ddx = e.getX() - sx, ddy = e.getY() - sy;
                if (over) { reset(); return true; }
                if (Math.max(Math.abs(ddx), Math.abs(ddy)) < 20 * d) { if (!started) begin(); return true; }
                if (Math.abs(ddx) > Math.abs(ddy)) steer(ddx > 0 ? 1 : -1, 0);
                else steer(0, ddy > 0 ? 1 : -1);
                if (!started) begin();
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            int w = getWidth(), hh = getHeight();
            float top = 48 * d;
            float cell = Math.min(w / (float) COLS, (hh - top) / ROWS);
            float ox = (w - cell * COLS) / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF12301A);
            c.drawRect(ox, top, ox + cell * COLS, top + cell * ROWS, p);
            p.setColor(0xFFFF5252);
            c.drawCircle(ox + (fx + 0.5f) * cell, top + (fy + 0.5f) * cell, cell * 0.4f, p);
            boolean first = true;
            for (int[] s : snake) {
                p.setColor(first ? 0xFF9CCC65 : 0xFF43A047);
                c.drawRect(ox + s[0] * cell + 1, top + s[1] * cell + 1, ox + (s[0] + 1) * cell - 1, top + (s[1] + 1) * cell - 1, p);
                first = false;
            }
            p.setColor(Color.WHITE);
            p.setTextSize(18 * d);
            p.setTextAlign(Paint.Align.LEFT);
            c.drawText(t("Score: ", "النتيجة: ") + score + "   " + t("Best: ", "الأفضل: ") + sp.getInt("best", 0), 12 * d, 30 * d, p);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(20 * d);
            if (!started) c.drawText(t("Swipe to start", "اسحب عشان تبدأ"), w / 2f, top + cell * ROWS / 2f, p);
            if (over) {
                c.drawText(t("Game over. Tap to play again.", "خلصت. اضغط تلعب تاني."), w / 2f, top + cell * ROWS / 2f, p);
            }
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setTitle(t("Snake", "لعبة الثعبان"));
        sp = getSharedPreferences("sn", MODE_PRIVATE);
        board = new Board(this);
        setContentView(board);
        reset();
    }

    @Override
    protected void onPause() {
        super.onPause();
        h.removeCallbacks(step);
        if (started && !over) started = false;
    }

    void reset() {
        h.removeCallbacks(step);
        snake.clear();
        snake.add(new int[]{COLS / 2, ROWS / 2});
        snake.add(new int[]{COLS / 2 - 1, ROWS / 2});
        snake.add(new int[]{COLS / 2 - 2, ROWS / 2});
        dx = 1;
        dy = 0;
        nx = 1;
        ny = 0;
        score = 0;
        over = false;
        started = false;
        delay = 220;
        food();
        board.invalidate();
    }

    void begin() {
        started = true;
        h.removeCallbacks(step);
        h.postDelayed(step, delay);
    }

    void steer(int ax, int ay) {
        if (ax == -dx && ay == -dy) return;
        nx = ax;
        ny = ay;
    }

    boolean occupied(int x, int y) {
        for (int[] s : snake) if (s[0] == x && s[1] == y) return true;
        return false;
    }

    void food() {
        do {
            fx = rnd.nextInt(COLS);
            fy = rnd.nextInt(ROWS);
        } while (occupied(fx, fy));
    }

    void move() {
        dx = nx;
        dy = ny;
        int[] head = snake.getFirst();
        int hx = head[0] + dx, hy = head[1] + dy;
        boolean eat = hx == fx && hy == fy;
        if (hx < 0 || hx >= COLS || hy < 0 || hy >= ROWS) { die(); return; }
        int[] tailCell = snake.getLast();
        boolean hitSelf = false;
        for (int[] s : snake) {
            if (s[0] == hx && s[1] == hy) {
                if (!eat && s == tailCell) continue;
                hitSelf = true;
            }
        }
        if (hitSelf) { die(); return; }
        snake.addFirst(new int[]{hx, hy});
        if (eat) {
            score++;
            if (delay > 90) delay -= 6;
            food();
        } else {
            snake.removeLast();
        }
    }

    void die() {
        over = true;
        started = false;
        if (score > sp.getInt("best", 0)) sp.edit().putInt("best", score).apply();
    }
}
