package com.example.loginfirebase

import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.Build
import android.os.PersistableBundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.TotpMultiFactorGenerator
import com.google.firebase.auth.TotpSecret

class TwoFactorActivity : AppCompatActivity() {

    private lateinit var mAuth: FirebaseAuth
    private lateinit var etCodigo: EditText
    private lateinit var btnVerificar: Button
    private lateinit var btnReenviar: Button
    private lateinit var btnCancelar: Button
    private lateinit var btnCopiarClave: Button
    private lateinit var tvTiempo: TextView

    private var totpSecret: TotpSecret? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_two_factor)

        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        mAuth = FirebaseAuth.getInstance()

        etCodigo = findViewById(R.id.etCodigo)
        btnVerificar = findViewById(R.id.btnVerificar)
        btnReenviar = findViewById(R.id.btnReenviar)
        btnCancelar = findViewById(R.id.btnCancelar)
        tvTiempo = findViewById(R.id.tvTiempo)
        btnCopiarClave = findViewById(R.id.btnCopiarClave)
        btnCopiarClave.visibility = View.GONE

        btnVerificar.setOnClickListener {
            verificarCodigo()
        }

        btnCancelar.setOnClickListener {
            cancelarSesion()
        }

        btnReenviar.setOnClickListener {
            generarSecreto()
        }

        btnCopiarClave.setOnClickListener {
            copiarClave()
        }

        if (SessionManager.mfaResolver != null) {
            configurarVerificacion()
        } else if (mAuth.currentUser != null) {
            configurarVinculacion()
        } else {
            cancelarSesion()
        }
    }

    private fun configurarVerificacion() {

        tvTiempo.text =
            "Ingresa el código de Google Authenticator"

        btnReenviar.visibility = View.GONE
        btnVerificar.isEnabled = true
    }

    private fun configurarVinculacion() {

        btnVerificar.isEnabled = false
        btnReenviar.isEnabled = false

        val usuario = mAuth.currentUser ?: return

        usuario.reload()
            .addOnSuccessListener {

                if (!usuario.isEmailVerified) {

                    tvTiempo.text =
                        "Primero verifica tu correo electrónico"

                    btnReenviar.visibility = View.GONE

                    Toast.makeText(
                        this,
                        "Verifica tu correo y vuelve a iniciar sesión",
                        Toast.LENGTH_LONG
                    ).show()

                } else {

                    tvTiempo.text =
                        "Vincula tu cuenta con Google Authenticator"

                    btnReenviar.text = "Generar clave TOTP"
                    btnReenviar.isEnabled = true
                }
            }
            .addOnFailureListener {
                mostrarError("No se pudo comprobar el correo")
            }
    }

    private fun generarSecreto() {

        val usuario = mAuth.currentUser ?: return

        btnReenviar.isEnabled = false
        btnVerificar.isEnabled = false

        tvTiempo.text = "Generando clave TOTP..."

        usuario.multiFactor.session
            .addOnSuccessListener { session ->

                TotpMultiFactorGenerator.generateSecret(session)
                    .addOnSuccessListener { secret ->

                        totpSecret = secret

                        tvTiempo.text =
                            "Agrega esta clave en Google Authenticator:\n\n" +
                                    secret.sharedSecretKey +
                                    "\n\nDespués ingresa el código de 6 dígitos."

                        btnVerificar.isEnabled = true
                        btnReenviar.visibility = View.GONE
                        btnCopiarClave.visibility = View.VISIBLE
                    }
                    .addOnFailureListener { error ->

                        btnReenviar.isEnabled = true
                        mostrarError(
                            error.message ?: "Error al generar la clave"
                        )
                    }
            }
            .addOnFailureListener { error ->

                btnReenviar.isEnabled = true
                mostrarError(
                    error.message ?: "Error al obtener la sesión"
                )
            }
    }

    private fun verificarCodigo() {

        val codigo = etCodigo.text.toString().trim()

        if (!codigo.matches(Regex("[0-9]{6}"))) {

            etCodigo.error = "Ingresa un código de 6 dígitos"
            return
        }

        val resolver = SessionManager.mfaResolver

        if (resolver != null) {
            verificarInicioSesion(codigo)
        } else {
            completarVinculacion(codigo)
        }
    }

    private fun completarVinculacion(codigo: String) {

        val secret = totpSecret ?: return
        val usuario = mAuth.currentUser ?: return

        btnVerificar.isEnabled = false
        btnCancelar.isEnabled = false

        val assertion =
            TotpMultiFactorGenerator.getAssertionForEnrollment(
                secret,
                codigo
            )

        usuario.multiFactor.enroll(
            assertion,
            "Google Authenticator"
        )
            .addOnSuccessListener {

                totpSecret = null
                tvTiempo.text = "Validando sesión..."
                btnCopiarClave.visibility = View.GONE
                etCodigo.text.clear()

                usuario.getIdToken(true)
                    .addOnSuccessListener { resultado ->

                        val firebaseClaims =
                            resultado.claims["firebase"] as? Map<*, *>

                        val segundoFactor =
                            firebaseClaims?.get("sign_in_second_factor")

                        if (segundoFactor == "totp") {

                            SessionManager.markTwoFactorVerified(usuario.uid)

                            Toast.makeText(
                                this,
                                "Vinculación exitosa",
                                Toast.LENGTH_SHORT
                            ).show()

                            goHome()

                        } else {

                            Toast.makeText(
                                this,
                                "Vinculación exitosa. Firebase requiere un nuevo inicio de sesión.",
                                Toast.LENGTH_LONG
                            ).show()

                            cancelarSesion()
                        }
                    }
                    .addOnFailureListener {

                        mostrarError("No se pudo validar la sesión")
                        cancelarSesion()
                    }
            }
            .addOnFailureListener { e ->
                btnVerificar.isEnabled = true
                btnCancelar.isEnabled = true

                Toast.makeText(
                    this,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun verificarInicioSesion(codigo: String) {

        val resolver = SessionManager.mfaResolver ?: return

        val factor = resolver.hints.firstOrNull {
            it.factorId == TotpMultiFactorGenerator.FACTOR_ID
        }

        if (factor == null) {
            mostrarError("No se encontró un factor TOTP")
            return
        }

        btnVerificar.isEnabled = false
        btnCancelar.isEnabled = false

        val assertion =
            TotpMultiFactorGenerator.getAssertionForSignIn(
                factor.uid,
                codigo
            )

        resolver.resolveSignIn(assertion)
            .addOnSuccessListener { resultado ->

                val usuario = resultado.user

                if (usuario != null) {

                    SessionManager.markTwoFactorVerified(usuario.uid)

                    Toast.makeText(
                        this,
                        "Verificación exitosa",
                        Toast.LENGTH_SHORT
                    ).show()

                    goHome()

                } else {
                    cancelarSesion()
                }
            }
            .addOnFailureListener {

                btnVerificar.isEnabled = true
                btnCancelar.isEnabled = true

                mostrarError("Código incorrecto o expirado")
            }
    }

    private fun copiarClave() {

        val clave = totpSecret?.sharedSecretKey ?: return

        val clipboard = getSystemService(
            Context.CLIPBOARD_SERVICE
        ) as ClipboardManager

        val clip = ClipData.newPlainText(
            "Clave TOTP",
            clave
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }

        clipboard.setPrimaryClip(clip)

        Toast.makeText(
            this,
            "Clave copiada. Pégala en Google Authenticator",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun mostrarError(mensaje: String) {

        Toast.makeText(
            this,
            mensaje,
            Toast.LENGTH_LONG
        ).show()
    }

    private fun cancelarSesion() {

        totpSecret = null
        btnCopiarClave.visibility = View.GONE
        SessionManager.clearSession()
        mAuth.signOut()

        val intent = Intent(this, MainActivity::class.java)

        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    private fun goHome() {

        val intent = Intent(this, HomeActivity::class.java)

        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}