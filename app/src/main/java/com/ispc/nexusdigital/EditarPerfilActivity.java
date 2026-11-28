package com.ispc.nexusdigital;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.ispc.nexusdigital.api.ApiClient;
import com.ispc.nexusdigital.api.PerfilRequest;
import com.ispc.nexusdigital.api.SessionManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EditarPerfilActivity extends AppCompatActivity {

    public static final String EXTRA_NOMBRE = "nombre";
    public static final String EXTRA_APELLIDO = "apellido";
    public static final String EXTRA_EMAIL = "email";

    private EditText etNombre, etApellido, etEmail;
    private Button btnGuardar;
    private ProgressBar progressBar;
    private TextView tvError;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar_perfil);

        sessionManager = new SessionManager(this);
        etNombre = findViewById(R.id.etPerfilNombre);
        etApellido = findViewById(R.id.etPerfilApellido);
        etEmail = findViewById(R.id.etPerfilEmail);
        btnGuardar = findViewById(R.id.btnGuardarPerfil);
        progressBar = findViewById(R.id.progressBarPerfil);
        tvError = findViewById(R.id.tvErrorPerfil);

        etNombre.setText(getIntent().getStringExtra(EXTRA_NOMBRE));
        etApellido.setText(getIntent().getStringExtra(EXTRA_APELLIDO));
        etEmail.setText(getIntent().getStringExtra(EXTRA_EMAIL));

        btnGuardar.setOnClickListener(v -> guardar());
    }

    private void guardar() {
        String nombre = etNombre.getText().toString().trim();
        String apellido = etApellido.getText().toString().trim();
        String email = etEmail.getText().toString().trim();

        tvError.setVisibility(View.GONE);

        if (nombre.isEmpty() || apellido.isEmpty() || email.isEmpty()) {
            mostrarError("Completá nombre, apellido y email");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            mostrarError("El email no es válido");
            return;
        }

        setLoading(true);

        ApiClient.getApiService()
                .actualizarPerfil(new PerfilRequest(nombre, apellido, email))
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        setLoading(false);
                        if (response.isSuccessful()) {

                            // Actualizar los datos guardados en el celular
                            sessionManager.guardarDatosUsuario(
                                    nombre,
                                    apellido,
                                    email,
                                    sessionManager.obtenerRol()
                            );

                            Toast.makeText(EditarPerfilActivity.this,
                                    "Perfil actualizado", Toast.LENGTH_SHORT).show();

                            setResult(RESULT_OK);
                            finish();
                        } else {
                            mostrarError(mensajeDeError(response.code()));
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        setLoading(false);
                        mostrarError("Error de conexión: " + t.getMessage());
                    }
                });
    }

    private String mensajeDeError(int codigo) {
        switch (codigo) {
            case 400:
                return "Revisá los datos. Es posible que el email ya esté registrado.";
            case 401:
                return "Tu sesión no es válida o venció. Iniciá sesión de nuevo.";
            default:
                return "No se pudo guardar. Código: " + codigo;
        }
    }

    private void setLoading(boolean cargando) {
        progressBar.setVisibility(cargando ? View.VISIBLE : View.GONE);
        btnGuardar.setEnabled(!cargando);
    }

    private void mostrarError(String mensaje) {
        tvError.setText(mensaje);
        tvError.setVisibility(View.VISIBLE);
    }
}