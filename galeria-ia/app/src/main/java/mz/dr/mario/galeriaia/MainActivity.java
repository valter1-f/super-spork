package mz.dr.mario.galeriaia;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Native Android work-in-progress scaffold. Not a parity-complete port. */
public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(8, 11, 18);
    private static final int FG = Color.rgb(245, 247, 250);
    private static final int MUTED = Color.rgb(184, 195, 212);
    private LinearLayout content;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        showGallery();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView label(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(dp(8), dp(8), dp(8), dp(8));
        return view;
    }

    private void showGallery() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(12), dp(16), dp(16));
        page.setBackgroundColor(BG);
        page.addView(label("Galeria com IA", 24, FG));
        page.addView(label("Dr. Mário · Waresta, Nampula", 14, MUTED));
        LinearLayout navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER);
        addNavigation(navigation, "Galeria", this::showGallery);
        addNavigation(navigation, "Assistente", () -> showNotice("Chat de IA — implementação em curso."));
        addNavigation(navigation, "Histórico", () -> showNotice("Histórico — implementação em curso."));
        addNavigation(navigation, "Definições", () -> showNotice("Definições — implementação em curso."));
        page.addView(navigation);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(18), dp(8), dp(16));
        content.addView(label("Aplicação nativa Android em desenvolvimento", 20, FG));
        content.addView(label("Este projeto ainda não implementa a paridade de funcionalidades da aplicação de referência. Não é uma versão pronta para uso.", 16, MUTED));
        Button choose = new Button(this);
        choose.setText("Escolher imagem (em desenvolvimento)");
        choose.setAllCaps(false);
        choose.setMinHeight(dp(52));
        choose.setOnClickListener(v -> showNotice("A seleção e análise de imagens ainda não foram integradas nesta versão."));
        content.addView(choose);
        scroll.addView(content);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
    }

    private void addNavigation(LinearLayout parent, String title, Runnable action) {
        Button button = new Button(this);
        button.setText(title);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setContentDescription(title);
        button.setOnClickListener(v -> action.run());
        parent.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void showNotice(String message) {
        new android.app.AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
