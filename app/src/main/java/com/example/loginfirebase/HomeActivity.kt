package com.example.loginfirebase

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class HomeActivity : AppCompatActivity() {

    private lateinit var mAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mAuth = FirebaseAuth.getInstance()

        validarSesion()
    }

    private fun validarSesion() {

        val user = mAuth.currentUser

        if (user == null) {
            cerrarSesion()
            return
        }

        if (!SessionManager.isTwoFactorVerified(user.uid)) {
            cerrarSesion()
            return
        }

        user.getIdToken(true)
            .addOnSuccessListener { resultado ->

                val firebaseClaims =
                    resultado.claims["firebase"] as? Map<*, *>

                val segundoFactor =
                    firebaseClaims?.get("sign_in_second_factor")

                if (segundoFactor == "totp") {

                    setContentView(R.layout.activity_home)

                } else {

                    Toast.makeText(
                        this,
                        "Debes completar la autenticación de dos factores",
                        Toast.LENGTH_LONG
                    ).show()

                    cerrarSesion()
                }
            }
            .addOnFailureListener {

                Toast.makeText(
                    this,
                    "No se pudo validar la sesión",
                    Toast.LENGTH_LONG
                ).show()

                cerrarSesion()
            }
    }

    private fun cerrarSesion() {

        SessionManager.clearSession()
        mAuth.signOut()

        val intent = Intent(this, MainActivity::class.java)

        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}