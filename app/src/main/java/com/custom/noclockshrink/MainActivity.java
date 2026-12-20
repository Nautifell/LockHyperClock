package com.custom.noclockshrink;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private TextView warningTitle;
    private TextView warningBody;
    private LinearLayout warningCard;
    private boolean isDark;

    @SuppressLint("WorldReadableFiles")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            prefs = getSharedPreferences("settings", Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            prefs = getSharedPreferences("settings", Context.MODE_PRIVATE);
        }

        isDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;

        int bgColor = isDark ? Color.parseColor("#000000") : Color.parseColor("#F7F7F9");
        int cardColor = isDark ? Color.parseColor("#1C1C1E") : Color.parseColor("#FFFFFF");
        int textPrimary = isDark ? Color.parseColor("#F5F5F7") : Color.parseColor("#111111");
        int textSecondary = isDark ? Color.parseColor("#8E8E93") : Color.parseColor("#6E6E73");
        int accentBlue = Color.parseColor("#0D84FF");

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(bgColor);
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleColParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        titleCol.setPadding(0, 0, dp(12), 0);

        TextView header = new TextView(this);
        header.setText("LockHyperClock");
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        header.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        header.setTextColor(textPrimary);
        titleCol.addView(header);

        TextView subHeader = new TextView(this);
        subHeader.setText("HyperOS 3 • LSPosed Module");
        subHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        subHeader.setTextColor(accentBlue);
        subHeader.setPadding(0, dp(4), 0, 0);
        titleCol.addView(subHeader);

        TextView restartBtn = new TextView(this);
        restartBtn.setText("↻ SystemUI");
        restartBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        restartBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        restartBtn.setTextColor(accentBlue);
        restartBtn.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(cardColor);
        btnBg.setCornerRadius(dp(16));
        restartBtn.setBackground(btnBg);
        restartBtn.setOnClickListener(v -> confirmRestartSystemUI());

        topRow.addView(titleCol, titleColParams);
        topRow.addView(restartBtn);
        topRow.setPadding(0, 0, 0, dp(20));
        root.addView(topRow);

        FrameLayout catCard = new FrameLayout(this);
        int borderPx = dp(2);
        catCard.setPadding(borderPx, borderPx, borderPx, borderPx);
        GradientDrawable catBg = new GradientDrawable();
        catBg.setColor(cardColor);
        catBg.setCornerRadius(dp(24));
        catCard.setBackground(catBg);
        catCard.setClipToOutline(true);
        LinearLayout.LayoutParams catCardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(184));
        catCardParams.bottomMargin = dp(14);
        catCard.setLayoutParams(catCardParams);

        ImageView catView = new ImageView(this);
        int resId = getResources().getIdentifier("cat_banner", "drawable", getPackageName());
        if (resId != 0) {
            catView.setImageResource(resId);
        }
        catView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable innerMask = new GradientDrawable();
        innerMask.setCornerRadius(dp(22));
        catView.setBackground(innerMask);
        catView.setClipToOutline(true);
        catCard.addView(catView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(catCard);

        LinearLayout switchCard = createCard(cardColor, 22);
        switchCard.setOrientation(LinearLayout.HORIZONTAL);
        switchCard.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout switchTexts = new LinearLayout(this);
        switchTexts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        switchTexts.setPadding(0, 0, dp(12), 0);

        TextView switchTitle = new TextView(this);
        switchTitle.setText("Запретить уменьшение часов");
        switchTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        switchTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        switchTitle.setTextColor(textPrimary);

        TextView switchDesc = new TextView(this);
        switchDesc.setText("Сохраняет крупный размер часов на экране блокировки и Fullscreen AOD при уведомлениях");
        switchDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        switchDesc.setTextColor(textSecondary);
        switchDesc.setPadding(0, dp(4), 0, 0);

        switchTexts.addView(switchTitle);
        switchTexts.addView(switchDesc);

        Switch toggle = new Switch(this);
        toggle.setChecked(prefs.getBoolean("prevent_clock_shrink", true));
        toggle.setOnCheckedChangeListener((btn, isChecked) -> {
            prefs.edit().putBoolean("prevent_clock_shrink", isChecked).apply();
        });

        switchCard.addView(switchTexts, textParams);
        switchCard.addView(toggle);
        switchCard.setOnClickListener(v -> toggle.toggle());
        root.addView(switchCard);
        warningCard = createCard(cardColor, 22);
        warningTitle = new TextView(this);
        warningTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        warningTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));

        warningBody = new TextView(this);
        warningBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        warningBody.setTextColor(textSecondary);
        warningBody.setPadding(0, dp(6), 0, 0);

        warningCard.addView(warningTitle);
        warningCard.addView(warningBody);
        root.addView(warningCard);

        LinearLayout creditsCard = createCard(cardColor, 22);
        TextView creditsTitle = new TextView(this);
        creditsTitle.setText("Credits");
        creditsTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        creditsTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        creditsTitle.setTextColor(textPrimary);

        TextView creditsBody = new TextView(this);
        creditsBody.setText("nautifell • gemini • github");
        creditsBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        creditsBody.setTextColor(accentBlue);
        creditsBody.setPadding(0, dp(4), 0, 0);

        creditsCard.addView(creditsTitle);
        creditsCard.addView(creditsBody);
        root.addView(creditsCard);

        scrollView.addView(root);
        setContentView(scrollView);

        setupSystemBars(bgColor);
    }

    private void confirmRestartSystemUI() {
        new AlertDialog.Builder(this)
                .setTitle("Перезапуск SystemUI")
                .setMessage("Перезагрузить системный интерфейс для применения изменений? Экран моргнёт на пару секунд.")
                .setPositiveButton("Перезапустить", (dialog, which) -> restartSystemUI())
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void restartSystemUI() {
        new Thread(() -> {
            try {
                Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "killall com.android.systemui || pkill -f com.android.systemui"});
                int exitCode = p.waitFor();
                if (exitCode != 0) {
                    runOnUiThread(() -> Toast.makeText(this, "Не удалось получить Root-права для рестарта SystemUI", Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Root не найден — перезапустите SystemUI через LSPosed", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void setupSystemBars(int bgColor) {
        Window window = getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(bgColor);
        window.setNavigationBarColor(bgColor);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(isDark ? 0 : mask, mask);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateHyperLightStatus();
    }

    private void updateHyperLightStatus() {
        boolean installed = isPackageInstalled("com.kiminonawa.HyperLight");
        if (installed) {
            int bg = isDark ? Color.parseColor("#13263A") : Color.parseColor("#EBF5FF");
            setCardBg(warningCard, bg, 22);
            warningTitle.setTextColor(Color.parseColor("#0D84FF"));
            warningTitle.setText("✓ HyperLight обнаружен");
            warningBody.setText("Не забудьте включить Stacked Notifications в настройках HyperLight и настроить опускание стека вниз, чтобы карточки не перекрывали часы.");
        } else {
            int bg = isDark ? Color.parseColor("#332211") : Color.parseColor("#FFF4E5");
            setCardBg(warningCard, bg, 22);
            warningTitle.setTextColor(Color.parseColor("#FF9500"));
            warningTitle.setText("⚠ HyperLight не установлен");
            warningBody.setText("Без модуля HyperLight и включённых Stacked Notifications со смещением вниз карточки уведомлений будут накладываться прямо поверх больших часов.");
        }
    }

    private boolean isPackageInstalled(String pkg) {
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private LinearLayout createCard(int color, int radiusDp) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(18), dp(18), dp(18));
        setCardBg(layout, color, radiusDp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        layout.setLayoutParams(lp);
        return layout;
    }

    private void setCardBg(View view, int color, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(dp(radiusDp));
        view.setBackground(gd);
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }
}
