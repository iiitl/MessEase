package com.theayushyadav11.MessEase.ui.more

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.theayushyadav11.MessEase.MainActivity
import com.theayushyadav11.MessEase.R
import com.theayushyadav11.MessEase.databinding.ActivityUpdateBinding
import com.theayushyadav11.MessEase.ui.splash.fragments.LoginAndSignUpActivity
import com.theayushyadav11.MessEase.utils.Constants.Companion.firestoreReference
import com.theayushyadav11.MessEase.utils.Mess

class UpdateActivity : AppCompatActivity() {
    private lateinit var binding: ActivityUpdateBinding
    private lateinit var mess: Mess
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mess = Mess(this)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnUpdate.setOnClickListener {
            // Versions before 1.4.10 open `url` from Update/update, which stays on the GitHub APK:
            // only that APK can update installs signed with the old key. This version is signed
            // with the key Play uses, so it updates from the Play Store, or from `storeUrl` if set.
            firestoreReference.collection("Update").document("update").get()
                .addOnCompleteListener { task ->
                    val storeUrl = if (task.isSuccessful) task.result?.getString(STORE_URL) else null
                    val target = storeUrl?.takeIf { it.isNotBlank() } ?: PLAY_STORE_URL
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                    } catch (e: ActivityNotFoundException) {
                        mess.toast("No app can open $target")
                    }
                }
        }

        binding.btnSkip.setOnClickListener {
            mess.getUpdates { version, _ -> mess.putSkippedVersion(version) }
            val next = if (mess.isLoggedIn()) MainActivity::class.java
            else LoginAndSignUpActivity::class.java
            startActivity(Intent(this, next))
            finish()
        }
    }

    private companion object {
        const val STORE_URL = "storeUrl"
        const val PLAY_STORE_URL =
            "https://play.google.com/store/apps/details?id=com.theayushyadav11.MessEase"
    }
}