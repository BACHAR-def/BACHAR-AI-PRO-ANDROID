
package org.bachar.aipro;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.Button;
import android.widget.ScrollView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setGravity(Gravity.CENTER);
            layout.setPadding(24, 40, 24, 24);
            layout.setBackgroundColor(Color.rgb(15, 20, 35));

            TextView title = new TextView(this);
            title.setText("BACHAR AI PRO");
            title.setTextSize(28);
            title.setTextColor(Color.WHITE);
            title.setGravity(Gravity.CENTER);
            layout.addView(title);

            TextView subtitle = new TextView(this);
            subtitle.setText("Votre assistant intelligent");
            subtitle.setTextColor(Color.LTGRAY);
            subtitle.setGravity(Gravity.CENTER);
            layout.addView(subtitle);

            EditText input = new EditText(this);
            input.setHint("Écris ton message...");
            input.setTextColor(Color.WHITE);
            input.setHintTextColor(Color.LTGRAY);
            layout.addView(input);

            Button send = new Button(this);
            send.setText("ENVOYER");
            layout.addView(send);

            TextView response = new TextView(this);
            response.setText("Bienvenue dans BACHAR AI PRO !");
            response.setTextColor(Color.WHITE);
            response.setTextSize(18);
            layout.addView(response);

            send.setOnClickListener(v -> {
                String message = input.getText().toString().trim();

                if (message.isEmpty()) {
                    input.setError("Écris un message");
                } else {
                    response.setText("Message reçu : " + message
                        + "\nLe moteur Qwen sera connecté prochainement.");
                }
            });

            ScrollView scroll = new ScrollView(this);
            scroll.addView(layout);
            setContentView(scroll);

        } catch (Exception e) {
            TextView error = new TextView(this);
            error.setText("Erreur au démarrage : " + e.getMessage());
            setContentView(error);
        }
    }
}

