package com.example.myapplication

import android.content.Intent
import android.content.res.Configuration
import android.media.Image
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContentProviderCompat.requireContext
import androidx.core.view.GravityCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.myapplication.databinding.ActivityMainBinding
import com.example.myapplication.ui.database.AppDatabase
import com.example.myapplication.ui.database.UserDao
import com.example.myapplication.ui.database.UserRepository
import com.google.android.material.navigation.NavigationView
import com.squareup.picasso.Picasso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private lateinit var userRepository: UserRepository
    private lateinit var avatarImg: ImageView
    var isUserLoggedIn: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inicjalizacja bazy danych i repozytorium użytkownika
        userRepository = UserRepository(AppDatabase.getInstance(applicationContext).userDao())

        setSupportActionBar(binding.appBarMain.toolbar)

        val drawerLayout = binding.drawerLayout
        val navView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)

        val headerLayout = navView.getHeaderView(0).findViewById<LinearLayout>(R.id.headerLayout)
        updateHeaderBackground(headerLayout)

        val defaultBundle = Bundle().apply {
            putBoolean("bookAll", false)
        }

        // Konfiguracja AppBar z NavController       //nie ma settingsow
        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.nav_home, R.id.nav_flights, R.id.nav_hotels,
                R.id.nav_cars, R.id.nav_maps, R.id.nav_login, R.id.nav_logout, R.id.nav_history
            ), drawerLayout
        )

        navController.setGraph(R.navigation.mobile_navigation, defaultBundle)

        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)

        // Dodaj listener do przycisku "Logout"
        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_logout -> {
                    handleLogout()
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                else -> {
                    navController.navigate(menuItem.itemId)
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
            }
        }

        avatarImg = binding.navView.getHeaderView(0).findViewById(R.id.avatarImageView)

        avatarImg.setOnClickListener {
            if(isUserLoggedIn) {
                showChangeAvatarDialog()
            } else {
                Toast.makeText(this, "You must be logged in to change your avatar", Toast.LENGTH_SHORT).show()
            }
        }

        userRepository = UserRepository(AppDatabase.getInstance(applicationContext).userDao())

        checkUserLoginStatus()
    }

    private fun updateMenuItemsVisibility() {
        val menu = binding.navView.menu
        val loginItem = menu.findItem(R.id.nav_login)
        val logoutItem = menu.findItem(R.id.nav_logout)
        val historyItem = menu.findItem(R.id.nav_history)

        if (isUserLoggedIn) {
            loginItem.isVisible = false
            logoutItem.isVisible = true
            historyItem.isVisible = true
        } else {
            loginItem.isVisible = true
            logoutItem.isVisible = false
            historyItem.isVisible = false
        }
    }

    private fun checkUserLoginStatus() {
        // Sprawdź, czy użytkownik jest zalogowany
        isUserLoggedIn = false
        updateMenuItemsVisibility()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu; this adds items to the action bar if it is present.
//        menuInflater.inflate(R.menu.activity_main_drawer, menu)
        return false
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }

    // Metoda, która zwraca instancję userDao z AppDatabase
    private fun getUserDao(): UserDao {
        // Pobierz instancję AppDatabase
        val appDatabase = AppDatabase.getInstance(applicationContext)

        // Zwróć instancję userDao
        return appDatabase.userDao()
    }

    private fun checkIfLogged() {
        val email = binding.navView.getHeaderView(0).findViewById<TextView>(R.id.subtitleTextView)

        if (email.toString() != "android.studio@android.com") {
            // Jeśli użytkownik jest zalogowany, ustaw domyślne wartości
            val headerView = binding.navView.getHeaderView(0)
            val navHeaderTitle = headerView.findViewById<TextView>(R.id.titleTextView)
            val navHeaderSubtitle = headerView.findViewById<TextView>(R.id.subtitleTextView)
            val avatarImageView = headerView.findViewById<ImageView>(R.id.avatarImageView)

            // Ustaw domyślne wartości dla tytułu i podtytułu
            navHeaderTitle.text = "Android Studio"
            navHeaderSubtitle.text = "android.studio@android.com"

            // Ustaw domyślny obrazek dla avataru
            avatarImageView.setImageResource(R.mipmap.ic_launcher_round)

            Toast.makeText(this, "Logout successful", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showChangeAvatarDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Change Avatar")
        builder.setMessage("Enter the URL of your new avatar:")

        val input = EditText(this)
        builder.setView(input)

        builder.setPositiveButton("OK") { _, _ ->
            val newAvatarUrl = input.text.toString()
            // Zaktualizuj bazę danych z nowym URL-em avatara
            lifecycleScope.launch(Dispatchers.IO) {
                val userDao = getUserDao()

                val email = findViewById<TextView>(R.id.subtitleTextView)?.text.toString()
                val user = userDao.getUserByEmail(email)
                Log.d("AvatarUpdate", "Email: $email")
                Log.d("AvatarUpdate", "User updated with new avatar URL: $newAvatarUrl")
                Log.d("AvatarUpdate", "User from database: $user")

                if (user != null && isValidUrl(newAvatarUrl)) {
                    if(newAvatarUrl.isEmpty()){
                        user.avatarUrl = "null"
                    } else {
                        user.avatarUrl = newAvatarUrl
                    }
                    userDao.updateUser(user)
                    Log.d("AvatarUpdate", "User updated: $user")

                    // Załaduj nowy obraz do avatarImageView
                    runOnUiThread {
                        if(newAvatarUrl.isNotEmpty()) {
                            Picasso.get().load(newAvatarUrl).into(avatarImg)
                        } else {
                            avatarImg.setImageResource(R.mipmap.ic_launcher_round)
                        }
                    }
                } else {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Wrong URL! Must start with http or https", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }
            }
        }

        builder.setNegativeButton("Cancel") { dialog, _ ->
            dialog.cancel()
        }

        builder.show()
    }

    // Funkcja sprawdzająca, czy podany URL jest poprawny
    private fun isValidUrl(url: String?): Boolean {
        return url.isNullOrBlank() || url.startsWith("http") || url.startsWith("https")
    }

    private fun handleLogout() {
        // Tutaj umieść kod do obsługi wylogowywania użytkownika
        isUserLoggedIn = false
        checkIfLogged()
        updateMenuItemsVisibility()

        findNavController(R.id.nav_host_fragment_content_main).navigate(R.id.nav_home)
    }

    fun setUserLoggedInStatus(isLoggedIn: Boolean) {
        isUserLoggedIn = isLoggedIn
        updateMenuItemsVisibility()
    }

    private fun isDarkMode(): Boolean {
        val currentNightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return currentNightMode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun updateHeaderBackground(headerLayout: LinearLayout) {
        if (isDarkMode()) {
            headerLayout.setBackgroundResource(R.drawable.gradient_dark)
        } else {
            headerLayout.setBackgroundResource(R.drawable.gradient_light)
        }
    }
}