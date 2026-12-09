package com.theayushyadav11.MessEase

import android.Manifest
import android.app.AlarmManager
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.material.navigation.NavigationView
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.theayushyadav11.MessEase.Models.User
import com.theayushyadav11.MessEase.RoomDatabase.MenuDataBase.MenuDatabase
import com.theayushyadav11.MessEase.databinding.ActivityMainBinding
import com.theayushyadav11.MessEase.notifications.AlarmReceiver
import com.theayushyadav11.MessEase.ui.MessCommittee.activities.MessCommitteeMain
import com.theayushyadav11.MessEase.ui.more.payment.PaymentActivity
import com.theayushyadav11.MessEase.ui.more.ReviewActivity
import com.theayushyadav11.MessEase.ui.more.SettingsActivity
import com.theayushyadav11.MessEase.ui.splash.fragments.LoginAndSignUpActivity
import com.theayushyadav11.MessEase.utils.Constants.Companion.COORDINATOR
import com.theayushyadav11.MessEase.utils.Constants.Companion.DEVELOPER
import com.theayushyadav11.MessEase.utils.Constants.Companion.MENU_ALERTS_CHANNEL_DESCRIPTION
import com.theayushyadav11.MessEase.utils.Constants.Companion.MENU_ALERTS_CHANNEL_NAME
import com.theayushyadav11.MessEase.utils.Constants.Companion.TAG
import com.theayushyadav11.MessEase.utils.Constants.Companion.TOKEN
import com.theayushyadav11.MessEase.utils.Constants.Companion.USERS
import com.theayushyadav11.MessEase.utils.Constants.Companion.auth
import com.theayushyadav11.MessEase.utils.Constants.Companion.fireBase
import com.theayushyadav11.MessEase.utils.Constants.Companion.firestoreReference
import com.theayushyadav11.MessEase.utils.MenuPdf
import com.theayushyadav11.MessEase.utils.Mess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Calendar

class MainActivity : AppCompatActivity() {
    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private lateinit var mess: Mess
    private lateinit var alarmManager: AlarmManager
    private lateinit var analytics: FirebaseAnalytics

    private val onDownloadComplete: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            Toast.makeText(context, getString(R.string.download_completed), Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val REQUEST_CODE_POST_NOTIFICATIONS = 1
        private const val REQUEST_CODE_SCHEDULE_EXACT_ALARM = 2
        private const val NOTIFICATION_CHANNEL_ID = "DailyNotification"

        fun cancelAllAlarms(context: Context,index:Int) {
            try {
                val alarmManager = context.getSystemService(ALARM_SERVICE) as AlarmManager
                val intent = Intent(context, AlarmReceiver::class.java)

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    index,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )

                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent)
                    pendingIntent.cancel()
                    Log.d(TAG, "All alarms cancelled")
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        initialise()
        setUpNav()
        setUpHeader()
        createNotificationChannel()
        askForNotificationPermission()
        fireBase.getToken()
        setAlarm()
        listeners()
    }


    private fun listeners() {
//        darkModeSwitch.setOnCheckedChangeListener{
//           _, isChecked->
//            toggleTheme()
//        }

    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun initialise() {
        mess = Mess(this)
        mess.setIsLoggedIn(true)
        analytics = FirebaseAnalytics.getInstance(this)
        alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager

        registerReceiver(
            onDownloadComplete,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            RECEIVER_NOT_EXPORTED
        )
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_payment -> {
                startActivity(Intent(this, PaymentActivity::class.java))
                true
            }
            R.id.write_review -> {
                startActivity(Intent(this, ReviewActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }


    private fun setDrawerClickListener(
        navView: NavigationView,
        drawerLayout: DrawerLayout,
        navController: NavController
    ) {
        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_logout -> {
                    handleLogout()
                    true
                }
                R.id.nav_messCommitteeActivity -> {
                    handleMessCommitteeNavigation()
                    true
                }
                R.id.nav_download -> {
                    downloadMenu()
                    true
                }
                R.id.nav_darkmode -> {
                    mess.changeTheme()
                    return@setNavigationItemSelectedListener true
                }

                else -> {
                    navController.navigate(menuItem.itemId)
                    drawerLayout.closeDrawers()
                    true
                }
            }
        }
    }

    private fun handleLogout() {
        try {
            val userId = auth.currentUser?.uid
            if (!userId.isNullOrEmpty()) {
                firestoreReference.collection(USERS)
                    .document(userId)
                    .update(TOKEN, "")
                    .addOnFailureListener { e ->
                        mess.log("Failed to update token: ${e.message}")
                    }
            }

            signOut()
            mess.setIsLoggedIn(false)
            mess.setUser(User())

            val intent = Intent(this@MainActivity, LoginAndSignUpActivity::class.java)
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            mess.log("Logout error: ${e.message}")
            Toast.makeText(this, "Error during logout", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleMessCommitteeNavigation() {
        val user = mess.getUser()
        if (user.member && auth.currentUser != null) {
            val intent = Intent(this, MessCommitteeMain::class.java)
            startActivity(intent)
        } else {
            if (!isFinishing && !isDestroyed) {
                mess.showAlertDialog(
                    getString(R.string.alert),
                    getString(R.string.not_mess_member),
                    getString(R.string.ok),
                    ""
                ) {}
            }
        }
    }

    /**
     * Builds the PDF of the menu saved on the phone, which Home keeps in step with the published
     * one, and saves it to Downloads. Menus are no longer kept as PDFs in Firebase Storage.
     */
    private fun downloadMenu() {
        lifecycleScope.launch {
            val menu = withContext(Dispatchers.IO) {
                try {
                    MenuDatabase.getDatabase(this@MainActivity).menuDao().getMenu()
                        .takeIf { it.menu.isNotEmpty() }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null // No menu saved yet.
                }
            }
            if (menu == null) {
                mess.toast("The menu hasn't loaded yet. Try again in a moment.")
                return@launch
            }
            val uri = try {
                val pdf = MenuPdf.render(this@MainActivity, menu)
                withContext(Dispatchers.IO) {
                    savePdfToDownloads(pdf, getString(R.string.title_mess_menu))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mess.log("Could not save the menu PDF: ${e.message}")
                null
            }
            if (uri == null) {
                mess.toast("Could not save the menu")
                return@launch
            }
            mess.toast("Menu saved to Downloads")
            val view = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            try {
                startActivity(view)
            } catch (e: ActivityNotFoundException) {
                // No PDF viewer; the file is still in Downloads.
            }
        }
    }

    /** Writes [pdf] to Downloads as [name] and returns a uri a PDF viewer can open. */
    private fun savePdfToDownloads(pdf: ByteArray, name: String): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Downloads refused the file")
            contentResolver.openOutputStream(uri)?.use { it.write(pdf) }
                ?: throw IOException("Could not write $uri")
            return uri
        }
        // Android 9 and older: the app's own Downloads folder needs no storage permission.
        val file = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), name)
        file.writeBytes(pdf)
        return FileProvider.getUriForFile(this, "$packageName.provider", file)
    }

    private fun setUpNav() {
        setSupportActionBar(binding.appBarMain.toolbar)
        val drawerLayout: DrawerLayout = binding.drawerLayout
        val navView: NavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)

        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.nav_home, R.id.nav_messCommitteeActivity, R.id.nav_admin, R.id.nav_slideshow
            ), drawerLayout
        )

        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)
        setDrawerClickListener(navView, drawerLayout, navController)
        val menu: Menu = navView.menu
        val admin = menu.findItem(R.id.nav_admin)
        val user = mess.getUser()
        admin.isVisible = (user.designation == COORDINATOR || user.designation == DEVELOPER)

    }

    private fun setUpHeader() {
        if (isFinishing || isDestroyed) return

        try {
            val headerView: View = binding.navView.getHeaderView(0)
            val layout: LinearLayout = headerView.findViewById(R.id.navMain)
            val user = mess.getUser()

            mess.loadCircularImage(user.photoUrl, layout.findViewById(R.id.propic))
            layout.findViewById<TextView>(R.id.mname).text = user.name
            layout.findViewById<TextView>(R.id.email).text = user.email
        } catch (e: Exception) {
            mess.log("Error setting up header: ${e.message}")
        }
    }

    private fun signOut() {
        try {
            val mAuth = FirebaseAuth.getInstance()
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build()
            val mGoogleSignInClient = GoogleSignIn.getClient(this, gso)

            mAuth.signOut()
            mGoogleSignInClient.signOut().addOnCompleteListener(this) {
                Toast.makeText(this, getString(R.string.logged_out_successfully), Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            mess.log("Sign out error: ${e.message}")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                MENU_ALERTS_CHANNEL_NAME,
                importance
            ).apply {
                description = MENU_ALERTS_CHANNEL_DESCRIPTION
            }

            val notificationManager: NotificationManager =
                getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshAlarms()
    }

    override fun onRestart() {
        super.onRestart()
        refreshAlarms()
    }

    private fun refreshAlarms() {
        try {
            setAlarm()
        } catch (e: Exception) {
            mess.log("Error refreshing alarms: ${e.message}")
        }
    }

    private fun setAlarm() {
        try {
            val intent = Intent(this@MainActivity, AlarmReceiver::class.java)

            val times = listOf(
                mess.get(getString(R.string.bt),getString(R.string.b_time)),
                mess.get(getString(R.string.lt),getString(R.string.l_time)),
                mess.get(getString(R.string.st),getString(R.string.s_time)),
                mess.get(getString(R.string.dt),getString(R.string.d_time))
            )

            mess.log(String.format(
                getString(R.string.setting_alarms_log), times[0], times[1], times[2], times[3]))

            val enabledStates = listOf(
                mess.isMealEnabled("bt_enabled"),
                mess.isMealEnabled("lt_enabled"),
                mess.isMealEnabled("st_enabled"),
                mess.isMealEnabled("dt_enabled")
            )

            for (i in times.indices) {
                cancelAllAlarms(this, i)
            }


            for (i in times.indices) {
                if (enabledStates[i]) {
                    scheduleAlarm(i, times[i], intent)
                }
            }
        } catch (e: Exception) {
            mess.log("Error setting alarms: ${e.message}")
        }
    }

    private fun scheduleAlarm(index: Int, timeString: String, intent: Intent) {
        try {
            val calendar = Calendar.getInstance()
            val timeParts = timeString.split(":")

            if (timeParts.size < 2) {
                mess.log("Invalid time format: $timeString")
                return
            }

            val hour = timeParts[0].toIntOrNull() ?: return
            val minute = timeParts[1].toIntOrNull() ?: return

            calendar.set(Calendar.HOUR_OF_DAY, hour)
            calendar.set(Calendar.MINUTE, minute)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)

            if (calendar.timeInMillis < System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_MONTH, 1)
            }

            val uniqueIntent = Intent(intent).apply {
                putExtra("type", index)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                this@MainActivity,
                index,
                uniqueIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        AlarmManager.INTERVAL_DAY,
                        pendingIntent
                    )
                    mess.log("Set exact repeating alarm for ${timeString}")
                } else {
                    alarmManager.setInexactRepeating(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        AlarmManager.INTERVAL_DAY,
                        pendingIntent
                    )
                    mess.log("Set inexact repeating alarm for ${timeString}")
                }
            } else {
                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
                mess.log("Set repeating alarm for ${timeString}")
            }
        } catch (e: Exception) {
            mess.log("Error scheduling alarm for $timeString: ${e.message}")
        }
    }

    private fun askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    REQUEST_CODE_POST_NOTIFICATIONS
                )
            } else {
                askForExactAlarmPermission()
            }
        } else {
            askForExactAlarmPermission()
        }
    }

    private fun askForExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                try {
                    val intent = Intent().apply {
                        action = Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                        data = Uri.parse("package:$packageName")
                    }
                    startActivityForResult(intent, REQUEST_CODE_SCHEDULE_EXACT_ALARM)
                } catch (e: Exception) {
                    mess.log("Error requesting exact alarm permission: ${e.message}")
                    setAlarm()
                }
            } else {
                setAlarm()
            }
        } else {
            setAlarm()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_CODE_POST_NOTIFICATIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    askForExactAlarmPermission()
                } else {
                    askForExactAlarmPermission()
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_SCHEDULE_EXACT_ALARM) {
            if (alarmManager.canScheduleExactAlarms()) {
                setAlarm()
            } else {
                setAlarm()
            }
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(onDownloadComplete)
        } catch (e: Exception) {
        }
        super.onDestroy()
    }

}