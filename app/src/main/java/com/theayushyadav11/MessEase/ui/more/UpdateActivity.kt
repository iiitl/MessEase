package com.theayushyadav11.MessEase.ui.more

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
import com.theayushyadav11.MessEase.utils.Constants.Companion.fireBase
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
            // The url in Firestore's Update/update decides where the update comes from: an APK
            // on GitHub or the Play Store. Play can only update installs signed with its key.
            fireBase.getUpdates { _, url ->
                val target = url.ifBlank { PLAY_STORE_URL }
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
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
        const val PLAY_STORE_URL =
            "https://play.google.com/store/apps/details?id=com.theayushyadav11.MessEase"
    }
}