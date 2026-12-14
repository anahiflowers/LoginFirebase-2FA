
package com.example.loginfirebase

import android.app.ProgressDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    private lateinit var txtName: EditText
    private lateinit var txtLastName: EditText
    private lateinit var txtEmail: EditText
    private lateinit var txtPassword: EditText
    private lateinit var txtConfirmPassword: EditText

    private lateinit var tvLength: TextView
    private lateinit var tvUppercase: TextView
    private lateinit var tvLowercase: TextView
    private lateinit var tvNumber: TextView
    private lateinit var tvSpecial: TextView
    private lateinit var tvPasswordMatch: TextView

    private lateinit var progressBar: ProgressDialog
    private lateinit var databaseReference: DatabaseReference
    private lateinit var database: FirebaseDatabase
    private lateinit var auth: FirebaseAuth

    private val specialCharacters =
        "^$*.[]{}()?\"!@#%&/\\,><':;|_~`=+-"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        initialise()
    }

    private fun initialise() {

        txtName = findViewById(R.id.txtName)
        txtLastName = findViewById(R.id.txtLastName)
        txtEmail = findViewById(R.id.txtEmail)
        txtPassword = findViewById(R.id.txtPassword)
        txtConfirmPassword = findViewById(R.id.txtConfirmPassword)

        tvLength = findViewById(R.id.tvLength)
        tvUppercase = findViewById(R.id.tvUppercase)
        tvLowercase = findViewById(R.id.tvLowercase)
        tvNumber = findViewById(R.id.tvNumber)
        tvSpecial = findViewById(R.id.tvSpecial)
        tvPasswordMatch = findViewById(R.id.tvPasswordMatch)

        progressBar = ProgressDialog(this)

        database = FirebaseDatabase.getInstance(
            "https://loginfirebase-9fb2c-default-rtdb.firebaseio.com"
        )

        auth = FirebaseAuth.getInstance()
        databaseReference = database.reference.child("Users")

        txtPassword.doAfterTextChanged {
            actualizarRequisitos()
            comprobarCoincidencia()
        }

        txtConfirmPassword.doAfterTextChanged {
            comprobarCoincidencia()
        }

        actualizarRequisitos()
    }

    private fun actualizarRequisitos() {

        val password = txtPassword.text.toString()

        actualizarIndicador(
            tvLength,
            password.length >= 8,
            "Mínimo 8 caracteres"
        )

        actualizarIndicador(
            tvUppercase,
            password.any { it in 'A'..'Z' },
            "Una letra mayúscula"
        )

        actualizarIndicador(
            tvLowercase,
            password.any { it in 'a'..'z' },
            "Una letra minúscula"
        )

        actualizarIndicador(
            tvNumber,
            password.any { it in '0'..'9' },
            "Un número"
        )

        actualizarIndicador(
            tvSpecial,
            password.any { it in specialCharacters },
            "Un carácter especial"
        )
    }

    private fun actualizarIndicador(
        indicador: TextView,
        cumple: Boolean,
        mensaje: String
    ) {

        if (cumple) {
            indicador.text = "✓ $mensaje"
            indicador.setTextColor(Color.parseColor("#2E7D32"))
        } else {
            indicador.text = "○ $mensaje"
            indicador.setTextColor(Color.GRAY)
        }
    }

    private fun comprobarCoincidencia() {

        val password = txtPassword.text.toString()
        val confirmPassword = txtConfirmPassword.text.toString()

        if (confirmPassword.isEmpty()) {
            tvPasswordMatch.visibility = View.GONE
            return
        }

        tvPasswordMatch.visibility = View.VISIBLE

        if (password == confirmPassword) {

            tvPasswordMatch.text = "✓ Las contraseñas coinciden"
            tvPasswordMatch.setTextColor(Color.parseColor("#2E7D32"))

        } else {

            tvPasswordMatch.text = "✗ Las contraseñas no coinciden"
            tvPasswordMatch.setTextColor(Color.parseColor("#D32F2F"))
        }
    }

    private fun passwordSegura(password: String): Boolean {

        return password.length >= 8 &&
                password.any { it in 'A'..'Z' } &&
                password.any { it in 'a'..'z' } &&
                password.any { it in '0'..'9' } &&
                password.any { it in specialCharacters }
    }

    private fun createNewAccount() {

        val firstName = txtName.text.toString().trim()
        val lastName = txtLastName.text.toString().trim()
        val email = txtEmail.text.toString().trim()
        val password = txtPassword.text.toString()
        val confirmPassword = txtConfirmPassword.text.toString()

        if (firstName.isEmpty() ||
            lastName.isEmpty() ||
            email.isEmpty() ||
            password.isEmpty() ||
            confirmPassword.isEmpty()
        ) {

            Toast.makeText(
                this,
                "Completa todos los campos",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        if (!passwordSegura(password)) {

            txtPassword.error = "La contraseña no cumple los requisitos"
            txtPassword.requestFocus()
            return
        }

        if (password != confirmPassword) {

            txtConfirmPassword.error = "Las contraseñas no coinciden"
            txtConfirmPassword.requestFocus()
            return
        }

        progressBar.setMessage("Registrando usuario...")
        progressBar.show()

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {

                    val user = auth.currentUser

                    if (user == null) {
                        regresarLogin()
                        return@addOnCompleteListener
                    }

                    val datosUsuario = mapOf(
                        "firstName" to firstName,
                        "lastName" to lastName
                    )

                    databaseReference.child(user.uid)
                        .setValue(datosUsuario)
                        .addOnSuccessListener {

                            verifyEmail(user)

                        }
                        .addOnFailureListener {

                            Toast.makeText(
                                this,
                                "Cuenta creada, pero no se pudo guardar el perfil",
                                Toast.LENGTH_LONG
                            ).show()

                            verifyEmail(user)
                        }

                } else {

                    progressBar.dismiss()

                    Toast.makeText(
                        this,
                        "Error al registrar el usuario",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    fun register(view: View) {
        createNewAccount()
    }

    private fun regresarLogin() {

        progressBar.dismiss()

        SessionManager.clearSession()
        auth.signOut()

        val intent = Intent(this, MainActivity::class.java)

        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    private fun verifyEmail(user: FirebaseUser) {

        user.sendEmailVerification()
            .addOnCompleteListener(this) { task ->

                progressBar.dismiss()

                if (task.isSuccessful) {

                    AlertDialog.Builder(this)
                        .setTitle("¡Cuenta creada correctamente!")
                        .setMessage(
                            "Hemos enviado un enlace de verificación " +
                                    "a tu correo electrónico.\n\n" +
                                    "Verifica tu correo antes de iniciar sesión. " +
                                    "Recuerda revisar también la carpeta de spam."
                        )
                        .setCancelable(false)
                        .setPositiveButton("Aceptar") { _, _ ->
                            regresarLogin()
                        }
                        .show()

                } else {

                    AlertDialog.Builder(this)
                        .setTitle("Cuenta creada")
                        .setMessage(
                            "Tu cuenta se creó correctamente, pero no " +
                                    "se pudo enviar el correo de verificación."
                        )
                        .setCancelable(false)
                        .setPositiveButton("Aceptar") { _, _ ->
                            regresarLogin()
                        }
                        .show()
                }
            }
    }
}