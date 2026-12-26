package com.example.sudokucozucu;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 200, 48, 48);
        TextView t = new TextView(this);
        t.setText("1) Aşağıdan Sudoku Çözücü erişilebilirlik hizmetini aç.\n"
            + "2) Oyunu aç, AYAR'a bas: sırayla tahtanın sol üst köşesi, sağ alt köşesi, "
            + "alttaki 1 tuşu ve 9 tuşu.\n3) ÇÖZ'e bas. Durdurmak için tekrar bas.");
        t.setTextSize(18);
        Button btn = new Button(this);
        btn.setText("Erişilebilirlik ayarlarını aç");
        btn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        l.addView(t);
        l.addView(btn);
        setContentView(l);
    }
}
