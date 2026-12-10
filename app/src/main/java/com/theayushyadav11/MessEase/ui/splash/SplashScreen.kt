package com.theayushyadav11.MessEase.ui.splash

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.theayushyadav11.MessEase.MainActivity
import com.theayushyadav11.MessEase.R
import com.theayushyadav11.MessEase.ui.more.ErrorActivity
import com.theayushyadav11.MessEase.ui.more.UpdateActivity
import com.theayushyadav11.MessEase.ui.splash.fragments.LoginAndSignUpActivity
import com.theayushyadav11.MessEase.utils.Constants.Companion.MAIN_MENU
import com.theayushyadav11.MessEase.utils.Constants.Companion.MENU
import com.theayushyadav11.MessEase.utils.Constants.Companion.fireBase
import com.theayushyadav11.MessEase.utils.Constants.Companion.firestoreReference
import com.theayushyadav11.MessEase.utils.Constants.Companion.isVersionGreater
import com.theayushyadav11.MessEase.utils.MenuSync
import com.theayushyadav11.MessEase.utils.Mess
import com.theayushyadav11.MessEase.utils.PlayUpdates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SplashScreen : AppCompatActivity() {

    private lateinit var mess: Mess
    private val appUpdateManager by lazy { AppUpdateManagerFactory.create(this) }
    private var playUpdateShown = false

    // Play's full-screen update for a required release (see PlayUpdates).
    private val playUpdateLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            playUpdateShown = false
            if (result.resultCode == RESULT_CANCELED) {
                // The user backed out of a required update: don't open the app without it.
                finishAffinity()
            } else {
                // Installed (Play restarts the app), or Play couldn't update: don't lock people out.
                continueLaunch()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        initialise()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_splash_screen)


        val imageView = findViewById<ImageView>(R.id.imageViewLogo)
        val fadeAnimation = AnimationUtils.loadAnimation(this, R.anim.fade_out)
        imageView.startAnimation(fadeAnimation)
        if (savedInstanceState?.getBoolean(PLAY_UPDATE_SHOWN) == true) {
            // Recreated while Play's update screen was open: its result decides what comes next.
            playUpdateShown = true
            return
        }
        lifecycleScope.launch {
            checkIfPresent {
                if (it)
                    runScripts()
            }
            val playUpdate = async { PlayUpdates.requiredUpdate(appUpdateManager) }
            delay(1500)
            val required = playUpdate.await()
            if (required == null || !startPlayUpdate(required)) continueLaunch()
        }

    }

    private fun continueLaunch() {
        if (isFirstTime()) {
            getUpdate {
                setMainMenu {
                    navigate()
                }
            }

        } else getUpdate {navigate()}
    }

    private fun startPlayUpdate(info: AppUpdateInfo): Boolean {
        playUpdateShown = try {
            appUpdateManager.startUpdateFlowForResult(
                info, playUpdateLauncher, AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
            )
        } catch (e: Exception) {
            false
        }
        return playUpdateShown
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(PLAY_UPDATE_SHOWN, playUpdateShown)
    }



    fun initialise() {
        mess = Mess(this)
        mess.setTheme()
    }

    private fun getUpdate(onResult: () -> Unit) {
        // Read it once. A listener would run onResult again in every open app whenever the
        // document changes, and send people to another screen in the middle of using the app.
        firestoreReference.collection("Update").document("update").get()
            .addOnCompleteListener { task ->
                // If it can't be read (offline with nothing cached), keep the values saved last time.
                if (task.isSuccessful) {
                    val update = task.result
                    // Only `version` is needed; `url` is read by versions before 1.4.10.
                    mess.setUpdate(update?.getString("version") ?: "", update?.getString("url") ?: "")
                }
                onResult()
            }

    }

    private fun navigate() {
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName?:""
        mess.getUpdates { version, _ ->
            mess.log(version)
            mess.log(versionName)
            if (version == "") {

                startActivity(Intent(this, ErrorActivity::class.java))
                finish()
            } else if (isVersionGreater(version, versionName) &&
                isVersionGreater(version, mess.getSkippedVersion())
            ) {
                mess.log(version)
                mess.log(versionName)
                startActivity(Intent(this, UpdateActivity::class.java))
                finish()

            } else if (mess.isLoggedIn()) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                startActivity(Intent(this, LoginAndSignUpActivity::class.java))
                finish()
            }


        }

    }

    private fun isFirstTime(): Boolean {
        if (mess.get("firstTime") == "") {
            mess.save("firstTime", "false")
            return true
        } else return false

    }

    private fun setMainMenu(onResult: () -> Unit) {
        lifecycleScope.launch {
            // First launch only. Home keeps listening for the menu, so don't hold the splash long.
            withContext(Dispatchers.IO) {
                MenuSync.refreshIfStale(this@SplashScreen, timeoutMs = 3_000L)
            }
            onResult()
        }
    }

    fun runScripts() {
        fireBase.runScripts(mess.getUser())
    }

    fun checkIfPresent(isPresent: (Boolean) -> Unit) {
        firestoreReference.collection(MAIN_MENU).document(MENU)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists())
                    isPresent(false)
                else isPresent(true)
            }
            .addOnFailureListener {
                isPresent(false)
            }
    }

    private companion object {
        const val PLAY_UPDATE_SHOWN = "playUpdateShown"
    }
}
