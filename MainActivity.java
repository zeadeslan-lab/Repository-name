package com.sakina.prayertimes;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.net.Uri;
import android.content.SharedPreferences;

import com.batoulapps.adhan.CalculationMethod;
import com.batoulapps.adhan.CalculationParameters;
import com.batoulapps.adhan.Coordinates;
import com.batoulapps.adhan.data.DateComponents;
import com.batoulapps.adhan.Prayer;
import com.batoulapps.adhan.PrayerTimes;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PICK_BACKGROUND = 41;
    private LinearLayout root;
    private TextView nextPrayer;
    private int backgroundIndex = 0;
    private final int[] backgrounds = new int[]{0xFF082D26, 0xFF102C49, 0xFF34251D, 0xFF25233F};
    private Uri customBackground;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences prefs = getSharedPreferences("sakina", MODE_PRIVATE);
        backgroundIndex = prefs.getInt("bg", 0);
        String uri = prefs.getString("custom_bg", null);
        if (uri != null) customBackground = Uri.parse(uri);
        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(24), dp(18), dp(28));
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(backgrounds[Math.floorMod(backgroundIndex, backgrounds.length)]);
        if (customBackground != null) {
            try { root.setBackground(android.graphics.drawable.Drawable.createFromStream(getContentResolver().openInputStream(customBackground), null)); }
            catch (Exception ignored) { }
        }
        scroll.addView(root);
        setContentView(scroll);

        TextView brand = text("☾  سَكِينَة", 34, 0xFFFFD778, true);
        brand.setPadding(0, dp(8), 0, dp(2)); root.addView(brand);
        TextView subtitle = text("مواقيت الصلاة والأذان", 18, Color.WHITE, true); root.addView(subtitle);
        TextView location = text("كوبر – رام الله – فلسطين", 15, 0xFFE8D8A8, false);
        location.setPadding(0, dp(14), 0, dp(4)); root.addView(location);
        String date = new SimpleDateFormat("EEEE، d MMMM yyyy", new Locale("ar" )).format(new Date());
        root.addView(text(date, 14, 0xFFE8D8A8, false));

        LinearLayout nextCard = card();
        nextCard.setPadding(dp(16), dp(18), dp(16), dp(18));
        nextPrayer = text("جاري حساب الصلاة القادمة...", 21, 0xFFFFD778, true);
        nextCard.addView(nextPrayer); root.addView(nextCard, matchWrap());

        addPrayerTimes();

        TextView features = text("الخدمات", 20, 0xFFFFD778, true);
        features.setPadding(0, dp(24), 0, dp(12)); root.addView(features);
        addAction("🧭  اتجاه القبلة", "ميزة اتجاه القبلة ستُفعّل في التحديث التالي.");
        addAction("🔔  تنبيهات الصلاة", "إعداد التنبيهات والأذان قيد الإضافة في النسخة التالية.");
        addBackgroundControls();
        TextView footer = text("نسخة أولية من تطبيق سكينة", 12, 0xFFDDDDDD, false);
        footer.setPadding(0, dp(24), 0, 0); root.addView(footer);
    }

    private void addPrayerTimes() {
        try {
            // Approximate center of Kober, Ramallah. The user can change the location in a later version.
            Coordinates coordinates = new Coordinates(31.96, 35.19);
            Calendar cal = Calendar.getInstance();
            DateComponents date = new DateComponents(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
            CalculationParameters params = CalculationMethod.MUSLIM_WORLD_LEAGUE.getParameters();
            params.madhab = com.batoulapps.adhan.Madhab.SHAFI;
            PrayerTimes times = new PrayerTimes(coordinates, date, params);
            Prayer[] prayers = {Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA};
            String[] names = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
            LinearLayout panel = card(); panel.setPadding(dp(12), dp(14), dp(12), dp(14));
            for (int i = 0; i < prayers.length; i++) {
                Date time = times.timeForPrayer(prayers[i]);
                LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(8), dp(9), dp(8), dp(9));
                TextView name = text(names[i], 17, Color.WHITE, true);
                TextView value = text(new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(time), 17, 0xFFFFD778, true);
                row.addView(name, new LinearLayout.LayoutParams(0, -2, 1)); row.addView(value);
                panel.addView(row);
                if (i < prayers.length - 1) { View line = new View(this); line.setBackgroundColor(0x5577AA88); panel.addView(line, new LinearLayout.LayoutParams(-1, dp(1))); }
            }
            root.addView(panel, matchWrap());
            Prayer upcoming = times.nextPrayer();
            String upcomingName = prayerName(upcoming);
            Date upcomingTime;
            if (upcoming == Prayer.NONE) {
                Calendar tomorrow = Calendar.getInstance(); tomorrow.add(Calendar.DAY_OF_MONTH, 1);
                DateComponents tomorrowDate = new DateComponents(tomorrow.get(Calendar.YEAR), tomorrow.get(Calendar.MONTH) + 1, tomorrow.get(Calendar.DAY_OF_MONTH));
                PrayerTimes tomorrowTimes = new PrayerTimes(coordinates, tomorrowDate, params);
                upcomingName = "الفجر غداً"; upcomingTime = tomorrowTimes.fajr;
            } else { upcomingTime = times.timeForPrayer(upcoming); }
            nextPrayer.setText("الصلاة القادمة: " + upcomingName + "\n" + new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(upcomingTime));
        } catch (Exception e) {
            root.addView(text("تعذر حساب المواقيت. تحقق من إعدادات التاريخ.", 15, Color.WHITE, false));
        }
    }

    private String prayerName(Prayer p) {
        switch (p) { case FAJR: return "الفجر"; case DHUHR: return "الظهر"; case ASR: return "العصر"; case MAGHRIB: return "المغرب"; case ISHA: return "العشاء"; default: return "الفجر"; }
    }

    private void addAction(String label, String message) {
        Button b = button(label); b.setOnClickListener(v -> Toast.makeText(this, message, Toast.LENGTH_LONG).show()); root.addView(b, matchWrap());
    }

    private void addBackgroundControls() {
        TextView heading = text("الخلفيات", 20, 0xFFFFD778, true); heading.setPadding(0, dp(20), 0, dp(8)); root.addView(heading);
        Button cycle = button("تغيير الخلفية");
        cycle.setOnClickListener(v -> {
            backgroundIndex = (backgroundIndex + 1) % backgrounds.length;
            getSharedPreferences("sakina", MODE_PRIVATE).edit().putInt("bg", backgroundIndex).remove("custom_bg").apply();
            customBackground = null; root.setBackgroundColor(backgrounds[backgroundIndex]);
        }); root.addView(cycle, matchWrap());
        Button choose = button("اختيار صورة من الهاتف");
        choose.setOnClickListener(v -> { Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT); intent.setType("image/*"); intent.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(intent, PICK_BACKGROUND); });
        root.addView(choose, matchWrap());
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_BACKGROUND && resultCode == RESULT_OK && data != null && data.getData() != null) {
            customBackground = data.getData();
            try { getContentResolver().takePersistableUriPermission(customBackground, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) { }
            getSharedPreferences("sakina", MODE_PRIVATE).edit().putString("custom_bg", customBackground.toString()).apply();
            try { root.setBackground(android.graphics.drawable.Drawable.createFromStream(getContentResolver().openInputStream(customBackground), null)); }
            catch (Exception e) { Toast.makeText(this, "تعذر فتح الصورة", Toast.LENGTH_SHORT).show(); }
        }
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(); bg.setColor(0xCC064238); bg.setCornerRadius(dp(20)); bg.setStroke(dp(2), 0xFFD9B45B); box.setBackground(bg);
        LinearLayout.LayoutParams lp = matchWrap(); lp.setMargins(0, dp(16), 0, dp(4)); box.setLayoutParams(lp); return box;
    }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setTextColor(0xFFFFE6A3); b.setTextSize(16); b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable(); bg.setColor(0xCC064238); bg.setCornerRadius(dp(16)); bg.setStroke(dp(1), 0xFFD9B45B); b.setBackground(bg); return b;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER); t.setTextDirection(View.TEXT_DIRECTION_RTL);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private LinearLayout.LayoutParams matchWrap() { return new LinearLayout.LayoutParams(-1, -2); }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
}
