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
        t.setText("1) Sudoku Çözücü erişilebilirlik hizmetini aç.\n2) Oyunda bulmaca ekrandayken ÇÖZ'e bas.");
        t.setTextSize(18);
        Button btn = new Button(this);
        btn.setText("Erişilebilirlik ayarlarını aç");
        btn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        l.addView(t);
        l.addView(btn);
        setContentView(l);
    }
}
