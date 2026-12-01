package fr.esaip.applimoto;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;

public class Auth extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private GoogleSignInClient googleSignInClient;

    private TextView tvTitle, tvToggleMode;
    private EditText etLogin, etMdp;
    private Button btnValider;

    // false = mode Connexion, true = mode Création de compte
    private boolean isRegisterMode = false;

    // Gère le retour de la fenêtre Google
    private final ActivityResultLauncher<Intent> googleLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    if (account != null && account.getIdToken() != null) {
                        firebaseAuthWithGoogle(account.getIdToken());
                    }
                } catch (ApiException e) {
                    Toast.makeText(this, "Connexion Google annulée ou échouée (code " + e.getStatusCode() + ")", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        setContentView(R.layout.activity_auth);

        mAuth = FirebaseAuth.getInstance();

        // Si l'utilisateur est déjà connecté, on va directement à l'accueil
        if (mAuth.getCurrentUser() != null) {
            goToMain();
            return;
        }

        tvTitle = findViewById(R.id.tv_title);
        tvToggleMode = findViewById(R.id.tv_toggle_mode);
        etLogin = findViewById(R.id.login);
        etMdp = findViewById(R.id.mdp);
        btnValider = findViewById(R.id.btn_valider);

        // Configuration de Google Sign-In avec l'ID généré par google-services.json
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    // Bascule entre "Connexion" et "Créer un compte"
    public void clicToggleMode(View v) {
        isRegisterMode = !isRegisterMode;
        if (isRegisterMode) {
            tvTitle.setText("Créer un compte");
            btnValider.setText("S'inscrire");
            tvToggleMode.setText("Déjà un compte ? Se connecter");
        } else {
            tvTitle.setText("Connexion");
            btnValider.setText("Se connecter");
            tvToggleMode.setText("Pas encore de compte ? Créer un compte");
        }
    }

    // Connexion ou inscription par Email / Mot de passe
    public void clicValidationButton(View v) {
        String email = etLogin.getText().toString().trim();
        String password = etMdp.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Remplis ton email et ton mot de passe", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isRegisterMode) {
            if (password.length() < 6) {
                Toast.makeText(this, "Le mot de passe doit faire au moins 6 caractères", Toast.LENGTH_SHORT).show();
                return;
            }
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(authResult -> {
                        Toast.makeText(this, "Compte créé !", Toast.LENGTH_SHORT).show();
                        goToMain();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Erreur : " + e.getMessage(), Toast.LENGTH_SHORT).show());
        } else {
            mAuth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener(authResult -> goToMain())
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Identifiants incorrects", Toast.LENGTH_SHORT).show());
        }
    }

    // Ouvre la fenêtre de choix du compte Google
    public void clicGoogleLogin(View v) {
        googleSignInClient.signOut().addOnCompleteListener(task -> {
            Intent signInIntent = googleSignInClient.getSignInIntent();
            googleLauncher.launch(signInIntent);
        });
    }

    // Envoie le jeton Google à Firebase pour finaliser la connexion
    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> {
                    Toast.makeText(this, "Connecté avec Google !", Toast.LENGTH_SHORT).show();
                    goToMain();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Échec Firebase : " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    public void clicCloseButton(View v) {
        finish();
    }
}