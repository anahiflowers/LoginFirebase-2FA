package com.example.loginfirebase

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import kotlin.properties.Delegates
import com.google.firebase.auth.FirebaseAuthMultiFactorException
import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.FirebaseTooManyRequestsException

class MainActivity : AppCompatActivity() {
    private val TAG = "LoginActivity"
    private var email by Delegates.notNull<String>()
    private var password by Delegates.notNull<String>()
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var mProgressBar: ProgressDialog

    private lateinit var mAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        initialise()
    }

    private fun initialise() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        mProgressBar = ProgressDialog(this)
        mAuth = FirebaseAuth.getInstance()
    }

    private fun loginUser() {

        email = etEmail.text.toString().trim()
        password = etPassword.text.toString()

        if (!TextUtils.isEmpty(email) && !TextUtils.isEmpty(password)) {

            SessionManager.clearSession()

            mProgressBar.setMessage("Iniciando sesión...")
            mProgressBar.show()

            Log.d(TAG, "Enviando solicitud a Firebase")

            mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->

                    Log.d(TAG, "Firebase completó la solicitud")

                    mProgressBar.dismiss()

                    if (task.isSuccessful) {

                        Log.d(TAG, "Autenticación inicial exitosa")

                        goTwoFactor()

                    } else {

                        val exception = task.exception

                        Log.e(
                            TAG,
                            "Tipo de excepción: ${exception?.javaClass?.simpleName}"
                        )

                        if (exception is FirebaseAuthException) {
                            Log.e(TAG, "Código de error: ${exception.errorCode}")
                        }

                        if (exception is FirebaseAuthMultiFactorException) {

                            Log.d(TAG, "Firebase solicita segundo factor")

                            SessionManager.mfaResolver = exception.resolver

                            Log.d(TAG, "Abriendo TwoFactorActivity")

                            goTwoFactor()

                        } else if (exception is FirebaseTooManyRequestsException) {

                            Toast.makeText(
                                this,
                                "Demasiados intentos de inicio de sesión. Inténtalo más tarde.",
                                Toast.LENGTH_LONG
                            ).show()

                        } else if (exception is FirebaseNetworkException) {

                            Toast.makeText(
                                this,
                                "Error de conexión con Firebase",
                                Toast.LENGTH_LONG
                            ).show()

                        } else {

                            Toast.makeText(
                                this,
                                "No se pudo iniciar sesión",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

        } else {

            Toast.makeText(
                this,
                "Completa todos los campos",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun goTwoFactor() {
        val intent = Intent(this, TwoFactorActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    fun login(view: View) {
        loginUser()
    }

    fun forgotPassword(view: View) {
        startActivity(Intent(this, ForgotPasswordActivity::class.java))
    }

    fun register(view: View) {
        startActivity(Intent(this, RegisterActivity::class.java))
    }
}