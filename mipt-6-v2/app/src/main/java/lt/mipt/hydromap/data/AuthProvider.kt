package lt.mipt.hydromap.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

object AuthProvider {
    fun authOrNull(context: Context): FirebaseAuth? {
        val app = FirebaseApp.getApps(context).firstOrNull()
            ?: FirebaseApp.initializeApp(context)
            ?: return null
        return FirebaseAuth.getInstance(app)
    }
}
