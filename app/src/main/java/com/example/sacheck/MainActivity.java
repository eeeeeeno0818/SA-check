package com.example.sacheck;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.PathShape;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.telephony.*;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.time.LocalDate;

public class MainActivity extends Activity {
    static final String PERM = "android.permission.READ_PHONE_STATE";
    static final String[] NAMES = {"SA", "NSA 추정", "LTE"};
    static final int[] COLORS = {0xFF0B9A7F, 0xFF7B73E8, 0xFFF0A83C};
    static final int BG = 0xFFF2F6F7, INK = 0xFF10232B, GRAY = 0xFF5B6B72, MINT = 0xFF72F2CB;

    final Handler handler = new Handler(Looper.getMainLooper());
    static final int TEAL = 0xFF087A66;
    final TextView[] times = new TextView[3], percents = new TextView[3];
    TextView live, wifiLabel, ratioView, totalView;
    StackBar bar;
    TextView codeView;
    int netType;
    TextView sim, big, desc, duration, info;
    HeroBackground radar;
    TelephonyManager tm;
    Watcher watcher;
    int subId, override, state;
    long since, last;

    class Watcher extends TelephonyCallback implements TelephonyCallback.DisplayInfoListener {
        public void onDisplayInfoChanged(TelephonyDisplayInfo d) {
            override = d.getOverrideNetworkType();
        }
    }

    final Runnable loop = new Runnable() {
        public void run() { tick(); handler.postDelayed(this, 1000); }
    };

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setNavigationBarColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(20));
        LinearLayout head = row(root);
        Path signal = new Path();
        signal.addCircle(5, 12, 1, Path.Direction.CW);
        signal.addArc(-1, 6, 11, 18, -50, 100);
        signal.addArc(-5, 2, 15, 22, -50, 100);
        TextView title = bold(text(head, "SA 체크", 26, INK));
        title.setCompoundDrawables(icon(signal, TEAL, 30), null, null, null);
        title.setCompoundDrawablePadding(dp(6));
        grow(title);
        live = bold(text(head, "● 대기 중", 13, GRAY));

        LinearLayout hero = card(root, 0, 0);
        radar = new HeroBackground(getResources().getDisplayMetrics().density);
        hero.setBackground(radar);
        hero.setPadding(dp(22), dp(18), dp(22), dp(20));
        sim = text(hero, "", 18, 0xFFC5D5DA);
        sim.setPadding(0, 0, 0, 0);
        big = text(hero, "—", 64, MINT);
        big.setTypeface(Typeface.DEFAULT_BOLD);
        big.setIncludeFontPadding(false);
        big.setPadding(0, dp(10), 0, dp(2));
        desc = text(hero, "전화 권한을 허용하면 확인할 수 있어요", 20, 0xFFFFFFFF);
        desc.setTypeface(Typeface.DEFAULT_BOLD);
        desc.setPadding(0, 0, 0, 0);
        duration = text(hero, "현재 상태  —", 16, 0xFFC5D5DA);
        duration.setPadding(0, dp(18), 0, 0);
        Path clock = new Path();
        clock.addCircle(12, 12, 10, Path.Direction.CW);
        clock.moveTo(12, 6.5f);
        clock.lineTo(12, 12);
        clock.lineTo(16, 14.5f);
        duration.setCompoundDrawables(icon(clock, 0xFFC5D5DA, 18), null, null, null);
        duration.setCompoundDrawablePadding(dp(10));

        LinearLayout button = row(root);
        button.setGravity(Gravity.CENTER);
        button.setMinimumHeight(dp(62));
        ((LinearLayout.LayoutParams) button.getLayoutParams()).topMargin = dp(12);
        GradientDrawable white = new GradientDrawable();
        white.setColor(0xFFFFFFFF);
        white.setCornerRadius(dp(24));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22087A66), white, null));
        Path sliders = new Path();
        sliders.moveTo(3, 7); sliders.lineTo(11, 7);
        sliders.addCircle(14, 7, 3, Path.Direction.CW);
        sliders.moveTo(17, 7); sliders.lineTo(21, 7);
        sliders.moveTo(3, 17); sliders.lineTo(7, 17);
        sliders.addCircle(10, 17, 3, Path.Direction.CW);
        sliders.moveTo(13, 17); sliders.lineTo(21, 17);
        TextView label = bold(text(button, "데이터 설정", 17, TEAL));
        label.setCompoundDrawables(icon(sliders, TEAL, 22), null, null, null);
        label.setCompoundDrawablePadding(dp(10));
        button.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)); }
        });

        LinearLayout conn = card(root, -1, -1);
        LinearLayout connHead = row(conn);
        grow(bold(text(connHead, "연결 정보", 18, INK)));
        wifiLabel = bold(text(connHead, "", 14, TEAL));
        info = text(conn, "권한을 허용하면 연결 정보를 보여드려요.", 15, GRAY);
        LinearLayout chip = row(conn);
        ((LinearLayout.LayoutParams) chip.getLayoutParams()).topMargin = dp(8);
        chip.setPadding(dp(14), dp(8), dp(14), dp(8));
        chip.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22087A66), round(BG, 16), null));
        codeView = bold(text(chip, "망 — · 표시 —", 14, INK));
        grow(codeView);
        bold(text(chip, "ⓘ", 13, TEAL));
        chip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showCodes(); }
        });

        LinearLayout today = card(root, -1, -1);
        bold(text(today, "오늘의 연결", 18, INK));
        LinearLayout summary = row(today);
        text(summary, "SA 비율  ", 15, GRAY);
        ratioView = bold(text(summary, "0%", 36, TEAL));
        grow(ratioView);
        totalView = text(summary, "0초", 14, GRAY);
        bar = new StackBar(this);
        LinearLayout.LayoutParams barSize = new LinearLayout.LayoutParams(-1, dp(14));
        barSize.setMargins(0, dp(6), 0, dp(10));
        today.addView(bar, barSize);
        for (int i = 0; i < 3; i++) {
            LinearLayout line = row(today);
            text(line, "●  ", 13, COLORS[i]);
            grow(text(line, NAMES[i], 16, INK));
            times[i] = text(line, "0초", 15, GRAY);
            percents[i] = bold(text(line, "0%", 15, INK));
            percents[i].setGravity(Gravity.END);
            percents[i].setMinWidth(dp(76));
        }
        text(today, "앱을 켜 둔 동안의 SA·NSA·LTE만 집계해요.", 12, GRAY);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.addView(root);
        setContentView(scroll);
        if (!granted()) requestPermissions(new String[]{PERM}, 1);
    }

    boolean granted() { return checkSelfPermission(PERM) == 0; }

    protected void onResume() {
        super.onResume();
        state = -1;
        last = 0;
        if (granted()) handler.post(loop);
    }

    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(loop);
        disconnect();
    }

    void disconnect() {
        if (watcher != null) tm.unregisterTelephonyCallback(watcher);
        watcher = null;
        override = 0;
    }

    void tick() {
        int id = SubscriptionManager.getDefaultDataSubscriptionId();
        if (watcher == null || id != subId) {
            disconnect();
            subId = id;
            tm = getSystemService(TelephonyManager.class).createForSubscriptionId(id);
            watcher = new Watcher();
            tm.registerTelephonyCallback(getMainExecutor(), watcher);
        }
        // NR = SA, LTE + 5G 표시(override) = NSA
        int type = tm.getDataNetworkType();
        netType = type;
        int s = is3G(type) ? 3 : 4;
        if (type == TelephonyManager.NETWORK_TYPE_NR) s = 0;
        else if (type == TelephonyManager.NETWORK_TYPE_LTE)
            s = override >= TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA ? 1 : 2;

        long now = SystemClock.elapsedRealtime();
        String day = LocalDate.now().toString();
        SharedPreferences p = getPreferences(MODE_PRIVATE);
        if (last > 0 && state >= 0 && state < 3)
            p.edit().putLong(day + state, p.getLong(day + state, 0) + now - last).apply();
        if (s != state) { state = s; since = now; }
        last = now;

        SubscriptionInfo si = getSystemService(SubscriptionManager.class).getActiveSubscriptionInfo(id);
        sim.setText(si == null ? "데이터 SIM 없음" : "SIM " + (si.getSimSlotIndex() + 1) + " · " + si.getCarrierName());
        big.setText(new String[]{"SA", "NSA", "LTE", "3G", "—"}[s]);
        int accent = s == 0 ? MINT : s < 3 ? COLORS[s] : s == 3 ? 0xFF5CC8FF : 0xFFAFC2C7;
        big.setTextColor(accent);
        radar.setAccent(accent);
        desc.setText(new String[]{"5G 단독 모드", "LTE 기반 5G (추정)", "LTE 연결", "3G 연결", "LTE·5G 연결 없음"}[s]);
        duration.setText("현재 상태  " + time(now - since));

        ConnectivityManager cm = getSystemService(ConnectivityManager.class);
        NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
        boolean wifi = c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        wifiLabel.setText(wifi ? "Wi-Fi 사용 중" : "Wi-Fi 미사용");
        info.setText(s == 4 ? "지금은 LTE·5G 데이터 망이 확인되지 않아요."
                : "안드로이드가 데이터 망을 " + new String[]{"5G NR", "LTE", "LTE", "3G"}[s] + "로 보고했어요."
                + (s == 1 ? " 5G 표시도 함께 감지됐어요." : s == 3 ? " 통계에는 넣지 않아요." : ""));
        codeView.setText("망 " + type + " · 표시 " + override);
        live.setText("● 실시간 감지 중");
        live.setTextColor(TEAL);

        long[] v = new long[3];
        long sum = 0;
        for (int i = 0; i < 3; i++) sum += v[i] = p.getLong(day + i, 0);
        for (int i = 0; i < 3; i++) {
            times[i].setText(time(v[i]));
            percents[i].setText(percent(v[i], sum));
        }
        ratioView.setText(percent(v[0], sum));
        totalView.setText(time(sum));
        bar.set(v);
    }

    ShapeDrawable icon(Path path, int color, int size) {
        ShapeDrawable d = new ShapeDrawable(new PathShape(path, 24, 24));
        Paint paint = d.getPaint();
        paint.setAntiAlias(true);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(2);
        paint.setColor(color);
        d.setBounds(0, 0, dp(size), dp(size));
        return d;
    }

    LinearLayout row(LinearLayout parent) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(r, new LinearLayout.LayoutParams(-1, -2));
        return r;
    }

    static TextView bold(TextView t) { t.setTypeface(Typeface.DEFAULT_BOLD); return t; }

    static void grow(TextView t) { t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1)); }

    static String percent(long v, long sum) { return sum == 0 ? "0%" : v * 1000 / sum / 10.0 + "%"; }

    static class StackBar extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        long[] values = new long[3];
        StackBar(Context context) { super(context); }
        void set(long[] v) { values = v; invalidate(); }
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), x = 0;
            Path clip = new Path();
            clip.addRoundRect(0, 0, w, h, h / 2, h / 2, Path.Direction.CW);
            c.clipPath(clip);
            c.drawColor(0xFFE6EDEF);
            long sum = values[0] + values[1] + values[2];
            for (int i = 0; i < 3 && sum > 0; i++) {
                float width = w * values[i] / sum;
                paint.setColor(COLORS[i]);
                c.drawRect(x, 0, x + width, h, paint);
                x += width;
            }
        }
    }

    static boolean is3G(int t) {
        switch (t) {
            case 3: case 5: case 6: case 8: case 9: case 10: case 12: case 14: case 15: case 17: return true;
            default: return false;
        }
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    void showCodes() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(18), dp(22), dp(12));
        box.setBackground(round(0xFFFFFFFF, 24));
        bold(text(box, "보고 번호 안내", 20, INK));
        text(box, "지금 값은 초록색 굵은 글씨예요.", 13, GRAY);

        bold(text(box, "망 번호 · 데이터 망 종류", 15, INK));
        String[] nets = {"20 : 5G NR (SA)", "13 : LTE", "3, 8, 9, 10, 15 : 3G (WCDMA·HSPA)",
                "5, 6, 12, 14 : 3G (CDMA 계열)", "17 : 3G (TD-SCDMA)", "1, 2, 4, 7, 11, 16 : 2G",
                "18 : Wi-Fi 통화망 (IWLAN)", "0 : 알 수 없음"};
        int[][] codes = {{20}, {13}, {3, 8, 9, 10, 15}, {5, 6, 12, 14}, {17}, {1, 2, 4, 7, 11, 16}, {18}, {0}};
        for (int i = 0; i < nets.length; i++) {
            boolean on = false;
            for (int code : codes[i]) on |= code == netType;
            line(box, nets[i], on);
        }

        bold(text(box, "표시 번호 · 상태바용 추가 표시", 15, INK));
        String[] marks = {"0 : 추가 표시 없음", "1 : LTE CA (주파수 묶음)", "2 : LTE Advanced Pro",
                "3 : 5G NSA (LTE 기반 5G)", "4 : 5G NSA 초고주파 (구버전용)", "5 : 5G 고급 (5G+)"};
        for (int i = 0; i < marks.length; i++) line(box, marks[i], i == override);

        TextView close = bold(text(box, "닫기", 16, TEAL));
        close.setGravity(Gravity.CENTER);
        close.setPadding(0, dp(14), 0, dp(10));
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dialog.dismiss(); }
        });

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        dialog.setContentView(scroll);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        dialog.show();
        dialog.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.9), -2);
    }

    void line(LinearLayout box, String value, boolean on) {
        TextView t = text(box, value, 14, on ? TEAL : GRAY);
        if (on) bold(t);
    }

    static String time(long ms) {
        long s = ms / 1000;
        if (s >= 3600) return s / 3600 + "시간 " + s / 60 % 60 + "분";
        return s >= 60 ? s / 60 + "분 " + s % 60 + "초" : s + "초";
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    TextView text(LinearLayout parent, String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(0, dp(4), 0, dp(4));
        parent.addView(t);
        return t;
    }

    LinearLayout card(LinearLayout parent, int from, int to) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(18), dp(22), dp(18));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        g.setCornerRadius(dp(24));
        box.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(12), 0, 0);
        parent.addView(box, lp);
        return box;
    }
}
