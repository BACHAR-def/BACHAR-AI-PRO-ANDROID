package org.bachar.aipro;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(24, 24, 24, 24);
        layout.setBackgroundColor(Color.rgb(15, 20, 35));

        TextView title = new TextView(this);
        title.setText("BACHAR AI PRO");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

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
                Toast.makeText(this, "Écris un message", Toast.LENGTH_SHORT).show();
            } else {
                response.setText("Message reçu : " + message
                    + "\nLe moteur IA Qwen sera connecté prochainement.");
            }
        });

        setContentView(layout);
    }
}
