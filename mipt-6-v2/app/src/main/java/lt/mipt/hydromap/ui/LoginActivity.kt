package lt.mipt.hydromap.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import lt.mipt.hydromap.R
import lt.mipt.hydromap.data.AuthProvider
import lt.mipt.hydromap.databinding.ActivityLoginBinding

/** Prisijungimas / registracija (perjungiklis) ir slaptažodžio atkūrimas per Firebase. */
class LoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityLoginBinding
    private var auth: FirebaseAuth? = null
    private val registerMode get() = b.modeToggle.checkedButtonId == R.id.modeRegister

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        applySystemBarInsets(b.root)

        auth = AuthProvider.authOrNull(this)
        if (auth == null) {
            showError(getString(R.string.firebase_missing))
            b.btnSubmit.isEnabled = false
            b.btnForgot.isEnabled = false
            return
        }
        if (auth?.currentUser != null) { openMap(); return }

        b.modeToggle.addOnButtonCheckedListener { _, _, _ -> updateMode() }
        updateMode()
        b.btnSubmit.setOnClickListener { submit() }
        b.btnForgot.setOnClickListener { resetPassword() }
    }

    private fun updateMode() {
        b.btnSubmit.setText(if (registerMode) R.string.register else R.string.login)
        b.layoutPassword2.visibility = if (registerMode) View.VISIBLE else View.GONE
        b.btnForgot.visibility = if (registerMode) View.GONE else View.VISIBLE
    }

    private fun email() = b.inputEmail.text?.toString()?.trim().orEmpty()

    private fun submit() {
        val a = auth ?: return
        val email = email()
        val pass = b.inputPassword.text?.toString().orEmpty()
        val pass2 = b.inputPassword2.text?.toString().orEmpty()

        b.layoutEmail.error = if (Patterns.EMAIL_ADDRESS.matcher(email).matches()) null else getString(R.string.err_email)
        b.layoutPassword.error = if (pass.length >= 6) null else getString(R.string.err_password)
        b.layoutPassword2.error = if (!registerMode || pass == pass2) null else getString(R.string.err_password_match)
        if (b.layoutEmail.error != null || b.layoutPassword.error != null || b.layoutPassword2.error != null) return

        setBusy(true)
        lifecycleScope.launch {
            try {
                if (registerMode) a.createUserWithEmailAndPassword(email, pass).await()
                else a.signInWithEmailAndPassword(email, pass).await()
                openMap()
            } catch (e: Exception) {
                showError(e.localizedMessage ?: getString(R.string.err_auth))
                setBusy(false)
            }
        }
    }

    private fun resetPassword() {
        val a = auth ?: return
        val email = email()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.layoutEmail.error = getString(R.string.err_email); return
        }
        b.layoutEmail.error = null
        lifecycleScope.launch {
            try {
                a.sendPasswordResetEmail(email).await()
                Snackbar.make(b.root, getString(R.string.reset_sent, email), Snackbar.LENGTH_LONG).show()
            } catch (e: Exception) {
                showError(e.localizedMessage ?: getString(R.string.err_auth))
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        b.progress.visibility = if (busy) View.VISIBLE else View.INVISIBLE
        b.btnSubmit.isEnabled = !busy
        if (busy) b.textError.visibility = View.GONE
    }

    private fun showError(msg: String) {
        b.textError.text = msg
        b.textError.visibility = View.VISIBLE
    }

    private fun openMap() {
        startActivity(Intent(this, MapActivity::class.java))
        finish()
    }
}
