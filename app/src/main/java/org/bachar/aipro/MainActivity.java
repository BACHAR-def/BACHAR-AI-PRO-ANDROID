
package org.bachar.aipro;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    static {
        System.loadLibrary("bachar_engine");
    }

    private native boolean loadModel(String path);
    private native String generate(String prompt);
    private native void unloadModel();

    private boolean modelLoaded = false;
    private boolean loadingModel = false;


    private static final int PICK_MODEL = 100;
    private static final int PICK_PHOTOS = 101;
    private static final int VOICE_INPUT = 102;

    private TextView output;
    private TextView modelStatus;
    private EditText messageInput;
    private TextToSpeech tts;

    private File modelFile;
    private boolean modelImported = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        modelFile = new File(getFilesDir(),
                "qwen2.5-1.5b-instruct-q4_k_m.gguf");

        modelImported = modelFile.exists()
                && modelFile.length() > 1000000000L;

        createInterface();
        if (modelImported) {
            loadModelInBackground();
        }

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.FRANCE);
            }
        });
    }

    private void createInterface() {
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setPadding(24, 24, 24, 24);

        main.setBackgroundColor(0xFF101827);

        TextView title = new TextView(this);
        title.setText("BACHAR AI PRO");
        title.setTextSize(27);
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(0, 10, 0, 20);
        main.addView(title);

        modelStatus = new TextView(this);
        modelStatus.setTextColor(0xFF80E0A0);
        modelStatus.setTextSize(15);
        main.addView(modelStatus);
        updateModelStatus();

        Button importButton = new Button(this);
        importButton.setText("IMPORTER LE MODÈLE QWEN");
        main.addView(importButton);

        importButton.setOnClickListener(v -> importModel());

        Button photoButton = new Button(this);
        photoButton.setText("CHOISIR DES PHOTOS");
        main.addView(photoButton);

        photoButton.setOnClickListener(v -> choosePhotos());

        messageInput = new EditText(this);
        messageInput.setHint("Écris ton message ici...");
        messageInput.setTextColor(0xFFFFFFFF);
        messageInput.setHintTextColor(0xFFBBBBBB);
        main.addView(messageInput);

        Button sendButton = new Button(this);
        sendButton.setText("ENVOYER");
        main.addView(sendButton);

        sendButton.setOnClickListener(v -> sendMessage());

        Button voiceButton = new Button(this);
        voiceButton.setText("PARLER");
        main.addView(voiceButton);

        voiceButton.setOnClickListener(v -> startVoice());

        Button speakButton = new Button(this);
        speakButton.setText("LIRE LA RÉPONSE");
        main.addView(speakButton);

        speakButton.setOnClickListener(v -> {
            if (tts != null) {
                tts.speak(
                    output.getText().toString(),
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "bachar_response"
                );
            }
        });

        TextView conversationTitle = new TextView(this);
        conversationTitle.setText("CONVERSATION");
        conversationTitle.setTextColor(0xFFFFFFFF);
        conversationTitle.setTextSize(19);
        conversationTitle.setPadding(0, 20, 0, 10);
        main.addView(conversationTitle);

        output = new TextView(this);
        output.setTextColor(0xFFFFFFFF);
        output.setTextSize(16);
        output.setText("Bienvenue dans BACHAR AI PRO !");
        output.setPadding(10, 10, 10, 10);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(output);

        main.addView(scroll,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0, 1
                ));

        setContentView(main);
    }

    private void updateModelStatus() {
        if (modelStatus == null) return;

        if (modelImported) {
            modelStatus.setText("Modèle Qwen importé sur le téléphone.");
        } else {
            modelStatus.setText("Modèle Qwen non importé.");
        }
    }

    private void importModel() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_MODEL);
    }

    private void choosePhotos() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, PICK_PHOTOS);
    }

    private void startVoice() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR");
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);

        try {
            startActivityForResult(intent, VOICE_INPUT);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Reconnaissance vocale indisponible.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void loadModelInBackground() {
        if (!modelImported || loadingModel || modelLoaded) return;

        loadingModel = true;

        new Thread(() -> {
            boolean success = false;
            try {
                success = loadModel(modelFile.getAbsolutePath());
            } catch (Exception e) {
                android.util.Log.e("BACHAR_AI", "Erreur chargement modèle", e);
            }

            final boolean result = success;
            runOnUiThread(() -> {
                loadingModel = false;
                modelLoaded = result;
                Toast.makeText(this,
                    result ? "Moteur IA prêt !" : "Échec du chargement du modèle.",
                    Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private void sendMessage() {
        String message = messageInput.getText().toString().trim();

        if (message.isEmpty()) {
            Toast.makeText(this, "Écris d'abord un message.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!modelImported) {
            output.setText("Importe d'abord ton modèle Qwen.");
            return;
        }

        if (loadingModel) {
            output.setText("Le moteur IA est en cours de chargement. Patiente un instant.");
            return;
        }

        if (!modelLoaded) {
            output.setText("Le moteur IA n'est pas prêt. Réimporte le modèle ou redémarre l'application.");
            return;
        }

        messageInput.setText("");
        output.setText("Vous : " + message + "\n\nBACHAR AI PRO : Réflexion...");

        new Thread(() -> {
            String answer;
            try {
                answer = generate(message);
                if (answer == null || answer.trim().isEmpty()) {
                    answer = "Je n'ai pas pu produire de réponse.";
                }
            } catch (Exception e) {
                android.util.Log.e("BACHAR_AI", "Erreur génération", e);
                answer = "Une erreur est survenue pendant la génération.";
            }

            final String finalAnswer = answer;
            runOnUiThread(() ->
                output.setText("Vous : " + message + "\n\nBACHAR AI PRO : " + finalAnswer)
            );
        }).start();
    }

    private void copyModel(Uri uri) {
        new Thread(() -> {
            File tempFile = new File(getFilesDir(), "qwen-model.tmp");

            try (
                InputStream input = getContentResolver().openInputStream(uri);
                FileOutputStream outputStream =
                        new FileOutputStream(tempFile)
            ) {
                if (input == null) {
                    throw new Exception("Impossible de lire le fichier.");
                }

                byte[] buffer = new byte[65536];
                int count;

                while ((count = input.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, count);
                }

                outputStream.flush();

                if (tempFile.length() < 1000000000L) {
                    throw new Exception("Le fichier semble incomplet.");
                }

                if (modelFile.exists()) {
                    modelFile.delete();
                }

                if (!tempFile.renameTo(modelFile)) {
                    throw new Exception("Impossible d'enregistrer le modèle.");
                }

                runOnUiThread(() -> {
                    modelImported = true;
                    updateModelStatus();
                    loadModelInBackground();
                    Toast.makeText(this,
                            "Modèle Qwen importé !",
                            Toast.LENGTH_LONG).show();
                });

            } catch (Exception e) {
                tempFile.delete();

                runOnUiThread(() ->
                    Toast.makeText(this,
                            "Erreur : " + e.getMessage(),
                            Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }

    @Override
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == PICK_MODEL) {
            copyModel(data.getData());
        }

        if (requestCode == PICK_PHOTOS) {
            int count = 0;

            if (data.getClipData() != null) {
                count = data.getClipData().getItemCount();
            } else if (data.getData() != null) {
                count = 1;
            }

            output.setText(count +
                    " photo(s) sélectionnée(s).\n" +
                    "L'analyse des images nécessite un moteur vision.");
        }

        if (requestCode == VOICE_INPUT) {
            ArrayList<String> results =
                    data.getStringArrayListExtra(
                            RecognizerIntent.EXTRA_RESULTS);

            if (results != null && !results.isEmpty()) {
                messageInput.setText(results.get(0));
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (modelLoaded) {
            unloadModel();
            modelLoaded = false;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
