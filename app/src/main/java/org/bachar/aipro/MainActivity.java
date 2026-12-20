
package org.bachar.aipro;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.Button;
import android.widget.ScrollView;
import android.net.Uri;
import android.content.ClipData;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    private EditText input;
    private TextView response;
    private TextView photoStatus;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private static final int PHOTO_REQUEST = 100;
    private static final int VOICE_REQUEST = 200;
    private static final int AUDIO_PERMISSION = 300;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(Locale.FRANCE);
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA
                        && result != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });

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

        Button photos = new Button(this);
        photos.setText("CHOISIR PLUSIEURS PHOTOS");
        layout.addView(photos);

        photoStatus = new TextView(this);
        photoStatus.setText("Aucune photo sélectionnée");
        photoStatus.setTextColor(Color.WHITE);
        layout.addView(photoStatus);

        photos.setOnClickListener(v -> choisirPhotos());

        Button voice = new Button(this);
        voice.setText("PARLER AVEC BACHAR AI");
        layout.addView(voice);

        voice.setOnClickListener(v -> parler());

        input = new EditText(this);
        input.setHint("Écris ton message...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.LTGRAY);
        layout.addView(input);

        Button send = new Button(this);
        send.setText("ENVOYER");
        layout.addView(send);

        response = new TextView(this);
        response.setText("Bienvenue dans BACHAR AI PRO !");
        response.setTextColor(Color.WHITE);
        response.setTextSize(18);
        layout.addView(response);

        send.setOnClickListener(v -> {
            String message = input.getText().toString().trim();

            if (message.isEmpty()) {
                input.setError("Écris ou dicte un message");
            } else {
                String answer = "Message reçu : " + message
                    + "\nLe moteur Qwen sera connecté prochainement.";
                response.setText(answer);
                parlerTexte(answer);
            }
        });

        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        setContentView(scroll);
    }

    private void choisirPhotos() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PHOTO_REQUEST);
    }

    private void parler() {
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.RECORD_AUDIO},
                AUDIO_PERMISSION
            );
            return;
        }

        ouvrirReconnaissanceVocale();
    }

    private void ouvrirReconnaissanceVocale() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR");
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Parle maintenant");

        try {
            startActivityForResult(intent, VOICE_REQUEST);
        } catch (Exception e) {
            response.setText("Reconnaissance vocale indisponible.");
        }
    }

    private void parlerTexte(String texte) {
        if (ttsReady) {
            tts.speak(texte, TextToSpeech.QUEUE_FLUSH, null, "bachar_reply");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                   Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == PHOTO_REQUEST) {
            int count = 0;

            if (data.getClipData() != null) {
                ClipData clips = data.getClipData();
                count = clips.getItemCount();
            } else if (data.getData() != null) {
                count = 1;
            }

            photoStatus.setText(count + " photo(s) sélectionnée(s).");
            response.setText(
                "Photos sélectionnées. Le moteur de vision sera connecté prochainement."
            );
        }

        if (requestCode == VOICE_REQUEST) {
            ArrayList<String> results =
                data.getStringArrayListExtra(
                    RecognizerIntent.EXTRA_RESULTS
                );

            if (results != null && !results.isEmpty()) {
                input.setText(results.get(0));
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        );

        if (requestCode == AUDIO_PERMISSION &&
            grantResults.length > 0 &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            ouvrirReconnaissanceVocale();
        } else if (requestCode == AUDIO_PERMISSION) {
            response.setText("Autorisation du microphone refusée.");
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}

