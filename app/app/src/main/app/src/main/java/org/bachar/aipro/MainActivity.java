package org.bachar.aipro;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Button;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 40, 24, 24);
        layout.setBackgroundColor(Color.rgb(15, 20, 35));

        TextView title = new TextView(this);
        title.setText("BACHAR AI PRO");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);

        TextView status = new TextView(this);
        status.setText("Assistant IA hors ligne - Initialisation");
        status.setTextColor(Color.GREEN);
        status.setTextSize(16);

        EditText input = new EditText(this);
        input.setHint("Écris ton message...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);

        Button send = new Button(this);
        send.setText("ENVOYER");

        TextView response = new TextView(this);
        response.setText("Bienvenue dans BACHAR AI PRO !");
        response.setTextColor(Color.WHITE);
        response.setTextSize(18);

        layout.addView(title);
        layout.addView(status);
        layout.addView(input);
        layout.addView(send);
        layout.addView(response);

        setContentView(layout);

        send.setOnClickListener(v -> {
            response.setText("Le moteur Qwen sera connecté à cette interface.");
        });
    }
}
