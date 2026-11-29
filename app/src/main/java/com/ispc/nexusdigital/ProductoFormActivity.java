
package com.ispc.nexusdigital;

import android.os.Bundle;
import android.view.View;
import android.net.Uri;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.bumptech.glide.Glide;
import com.ispc.nexusdigital.api.ApiClient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.MultipartBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProductoFormActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCTO = "producto";

    private EditText etNombre, etDescripcion, etPrecio, etStock;
    private Button btnGuardar, btnSeleccionarImagen;
    private ProgressBar progressBar;
    private TextView tvTitulo, tvError;
    private Producto productoEditar;

    private ImageView ivImagenProducto;
    private Uri imagenSeleccionada;

    private ActivityResultLauncher<String> selectorImagen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_producto_form);

        ivImagenProducto = findViewById(R.id.ivImagenProducto);
        btnSeleccionarImagen = findViewById(R.id.btnSeleccionarImagen);

        selectorImagen = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        imagenSeleccionada = uri;
                        ivImagenProducto.setImageURI(uri);
                    }
                }
        );

        btnSeleccionarImagen.setOnClickListener(v ->
                selectorImagen.launch("image/*")
        );

        tvTitulo = findViewById(R.id.tvTituloForm);
        etNombre = findViewById(R.id.etNombre);
        etDescripcion = findViewById(R.id.etDescripcion);
        etPrecio = findViewById(R.id.etPrecio);
        etStock = findViewById(R.id.etStock);
        tvError = findViewById(R.id.tvErrorForm);
        btnGuardar = findViewById(R.id.btnGuardar);
        progressBar = findViewById(R.id.progressBarForm);

        productoEditar = (Producto) getIntent().getSerializableExtra(EXTRA_PRODUCTO);

        if (productoEditar != null) {
            tvTitulo.setText("Editar producto");
            etNombre.setText(productoEditar.getNombre());
            etDescripcion.setText(productoEditar.getDescripcion());
            etPrecio.setText(String.valueOf(productoEditar.getPrecio()));
            etStock.setText(String.valueOf(productoEditar.getStock()));

            if (productoEditar.getImagen() != null
                    && !productoEditar.getImagen().isEmpty()) {
                Glide.with(this)
                        .load(productoEditar.getImagen())
                        .placeholder(R.drawable.ic_product_placeholder)
                        .error(R.drawable.ic_product_placeholder)
                        .centerCrop()
                        .into(ivImagenProducto);
            }
        }

        btnGuardar.setOnClickListener(v -> guardar());
    }

    private void guardar() {
        String nombre = etNombre.getText().toString().trim();
        String descripcion = etDescripcion.getText().toString().trim();
        String precioTxt = etPrecio.getText().toString().trim();
        String stockTxt = etStock.getText().toString().trim();

        tvError.setVisibility(View.GONE);

        if (nombre.isEmpty() || precioTxt.isEmpty()) {
            mostrarError("Completá el nombre y el precio");
            return;
        }

        double precio;
        try {
            precio = Double.parseDouble(precioTxt);
        } catch (NumberFormatException e) {
            mostrarError("El precio no es válido");
            return;
        }

        if (precio <= 0) {
            mostrarError("El precio debe ser mayor a 0");
            return;
        }

        int stock = 0;
        if (!stockTxt.isEmpty()) {
            try {
                stock = Integer.parseInt(stockTxt);
            } catch (NumberFormatException e) {
                mostrarError("El stock no es válido");
                return;
            }
        }

        try {
            RequestBody nombreBody = crearTexto(nombre);
            RequestBody descripcionBody = crearTexto(descripcion);
            RequestBody precioBody = crearTexto(String.valueOf(precio));
            RequestBody stockBody = crearTexto(String.valueOf(stock));

            MultipartBody.Part imagenPart = null;

            if (imagenSeleccionada != null) {
                imagenPart = crearParteImagen(imagenSeleccionada);
            }

            setLoading(true);

            Call<Producto> call = (productoEditar == null)
                    ? ApiClient.getApiService().crearProducto(
                    nombreBody,
                    descripcionBody,
                    precioBody,
                    stockBody,
                    imagenPart
            )
                    : ApiClient.getApiService().actualizarProducto(
                    productoEditar.getIdProducto(),
                    nombreBody,
                    descripcionBody,
                    precioBody,
                    stockBody,
                    imagenPart
            );

            call.enqueue(new Callback<Producto>() {
                @Override
                public void onResponse(Call<Producto> call, Response<Producto> response) {
                    setLoading(false);

                    if (response.isSuccessful()) {
                        Toast.makeText(
                                ProductoFormActivity.this,
                                productoEditar == null
                                        ? "Producto creado"
                                        : "Producto actualizado",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {
                        mostrarError(mensajeDeError(response.code()));
                    }
                }

                @Override
                public void onFailure(Call<Producto> call, Throwable t) {
                    setLoading(false);
                    mostrarError("Error de conexión: " + t.getMessage());
                }
            });

        } catch (IOException e) {
            mostrarError("No se pudo leer la imagen seleccionada.");
        }
    }

    private RequestBody crearTexto(String valor) {
        return RequestBody.create(
                MediaType.parse("text/plain"),
                valor
        );
    }

    private MultipartBody.Part crearParteImagen(Uri uri) throws IOException {

        String tipo = getContentResolver().getType(uri);

        if (tipo == null) {
            tipo = "image/jpeg";
        }

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        try (InputStream input = getContentResolver().openInputStream(uri)) {

            if (input == null) {
                throw new IOException("No se pudo abrir la imagen");
            }

            byte[] datos = new byte[8192];
            int cantidad;

            while ((cantidad = input.read(datos)) != -1) {
                buffer.write(datos, 0, cantidad);
            }
        }

        RequestBody imagenBody = RequestBody.create(
                MediaType.parse(tipo),
                buffer.toByteArray()
        );

        return MultipartBody.Part.createFormData(
                "imagen",
                "producto.jpg",
                imagenBody
        );
    }

    private String mensajeDeError(int codigo) {
        switch (codigo) {
            case 401:
                return "Tu sesión no es válida o venció. Iniciá sesión de nuevo.";
            case 403:
                return "Solo los vendedores pueden publicar o editar productos.";
            case 400:
                return "Revisá los datos ingresados.";
            default:
                return "No se pudo guardar. Código: " + codigo;
        }
    }

    private void setLoading(boolean cargando) {
        progressBar.setVisibility(cargando ? View.VISIBLE : View.GONE);
        btnGuardar.setEnabled(!cargando);
        btnSeleccionarImagen.setEnabled(!cargando);
    }

    private void mostrarError(String mensaje) {
        tvError.setText(mensaje);
        tvError.setVisibility(View.VISIBLE);
    }
}