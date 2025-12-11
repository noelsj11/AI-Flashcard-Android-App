package com.example.aiflashcard;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import okhttp3.*;

public class HomeActivity extends AppCompatActivity {

    Button btnPickImage, btnRunOcr, btnGenerate, btnLogout;
    ImageView imgPreview;
    EditText etExtracted;
    RecyclerView rvCards;

    FirebaseAuth auth;
    GoogleSignInClient mGoogleSignInClient;

    Uri imageUri;
    private List<Flashcard> currentFlashcards = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);

        // Firebase & Google
        auth = FirebaseAuth.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        // Views
        btnPickImage = findViewById(R.id.btnPickImage);
        btnRunOcr = findViewById(R.id.btnRunOcr);
        btnGenerate = findViewById(R.id.btnGenerate);
        btnLogout = findViewById(R.id.btnLogout);
        imgPreview = findViewById(R.id.imgPreview);
        etExtracted = findViewById(R.id.etExtracted);
        rvCards = findViewById(R.id.rvCards);

        rvCards.setLayoutManager(new LinearLayoutManager(this));

        // Logout
        btnLogout.setOnClickListener(v -> {
            mGoogleSignInClient.revokeAccess().addOnCompleteListener(task -> {
                auth.signOut();
                Toast.makeText(HomeActivity.this, "Logged out!", Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(HomeActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            });
        });

        // Pick image
        btnPickImage.setOnClickListener(v -> pickImage.launch("image/*"));

        // Run OCR
        btnRunOcr.setOnClickListener(v -> {
            if (imageUri == null)
                Toast.makeText(this, "Select an image first!", Toast.LENGTH_SHORT).show();
            else
                runOcrOnImage();
        });

        // AI Flashcards
        btnGenerate.setOnClickListener(v -> generateFlashcards());
    }

    /* PICK IMAGE */
    ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imageUri = uri;
                    imgPreview.setImageURI(uri);
                }
            });

    /* OCR */
    private void runOcrOnImage() {
        try {
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);

            InputImage image = InputImage.fromBitmap(bitmap, 0);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

            recognizer.process(image)
                    .addOnSuccessListener(result -> etExtracted.setText(result.getText()))
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "OCR failed!", Toast.LENGTH_SHORT).show());

        } catch (Exception e) {
            Toast.makeText(this, "Image error!", Toast.LENGTH_SHORT).show();
        }
    }

    /* AI Flashcards */
    private void generateFlashcards() {
        if (etExtracted.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Run OCR first!", Toast.LENGTH_SHORT).show();
            return;
        }

        OkHttpClient client = new OkHttpClient();
        MediaType JSON = MediaType.parse("application/json; charset=utf-8");

        JSONObject json = new JSONObject();
        try {
            json.put("text", etExtracted.getText().toString());
        } catch (Exception ignored) {}

        RequestBody body = RequestBody.create(json.toString(), JSON);

        Request request = new Request.Builder()
                .url("https://generateflashcards-ymo6swmuqq-uc.a.run.app")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(HomeActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String jsonResponse = response.body().string();

                runOnUiThread(() -> {
                    try {
                        JSONObject o = new JSONObject(jsonResponse);
                        String raw = o.getString("flashcards")
                                .replace("json", "")
                                .replace("```", "").trim();

                        JSONArray arr = new JSONArray(raw);

                        List<Flashcard> cards = new ArrayList<>();
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject c = arr.getJSONObject(i);
                            cards.add(new Flashcard(c.getString("question"), c.getString("answer")));
                        }

                        rvCards.setAdapter(new FlashcardAdapter(cards));

                    } catch (Exception ex) {
                        Toast.makeText(HomeActivity.this, "Parsing error!", Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }
}