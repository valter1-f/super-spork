package com.valter.meuapp;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout tela = new LinearLayout(this);
        tela.setOrientation(LinearLayout.VERTICAL);
        tela.setBackgroundColor(Color.BLACK);
        tela.setPadding(32, 32, 32, 32);
        tela.setFitsSystemWindows(true);

        TextView texto = new TextView(this);
        texto.setText("O meu primeiro app");
        texto.setTextColor(Color.WHITE);
        texto.setTextSize(22);
        tela.addView(texto);

        Button saudar = new Button(this);
        saudar.setText("Saudar");
        saudar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(MainActivity.this, Saudacao.texto(), Toast.LENGTH_SHORT).show();
            }
        });
        tela.addView(saudar);

        Button fechar = new Button(this);
        fechar.setText("Fechar");
        fechar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        tela.addView(fechar);

        setContentView(tela);
    }
}
