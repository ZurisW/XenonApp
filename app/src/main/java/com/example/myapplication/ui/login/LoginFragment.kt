package com.example.myapplication.ui.login

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.Navigation
import androidx.navigation.findNavController
import androidx.navigation.fragment.findNavController
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.databinding.ActivityMainBinding
import com.example.myapplication.databinding.FragmentLoginBinding
import com.example.myapplication.ui.database.AppDatabase
import com.example.myapplication.ui.database.User
import com.example.myapplication.ui.database.UserRepository
import com.google.android.material.navigation.NavigationView
import com.squareup.picasso.Picasso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom

class LoginFragment : Fragment() {

    private lateinit var buttonToggleView: Button
    private lateinit var buttonLogin: Button
    private lateinit var buttonRegister: Button
    private lateinit var userRepository: UserRepository

    private lateinit var binding: FragmentLoginBinding

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentLoginBinding.inflate(inflater, container, false)
        val view = binding.root

        userRepository = UserRepository(AppDatabase.getInstance(requireContext()).userDao())

        buttonToggleView = view.findViewById(R.id.buttonToggleView)
        buttonLogin = view.findViewById(R.id.buttonLogin)
        buttonRegister = view.findViewById(R.id.buttonRegister)

        buttonToggleView.setOnClickListener {
            toggleViews()
        }
        buttonLogin.setOnClickListener {
            handleLogin()
        }
        buttonRegister.setOnClickListener {
            lifecycleScope.launch(Dispatchers.Main) {
                handleRegister()
            }
        }

        Log.e("bookAll?","${arguments?.getBoolean("bookAll", false) ?: false}")

        showAllUsersInLogs()

        return view
    }

    private fun toggleViews() {
        Log.d("ToggleViews", "ToggleViews called")
        val loginLayout = view?.findViewById<LinearLayout>(R.id.loginLayout)
        val registerLayout = view?.findViewById<LinearLayout>(R.id.registerLayout)
        if (loginLayout?.visibility == View.VISIBLE) {
            Log.d("ToggleViews", "Switching to Register")
            loginLayout.visibility = View.GONE
            registerLayout?.visibility = View.VISIBLE
            buttonToggleView.text = "Switch to login instead"
        } else {
            Log.d("ToggleViews", "Switching to Login")
            registerLayout?.visibility = View.GONE
            loginLayout?.visibility = View.VISIBLE
            buttonToggleView.text = "Switch to register instead"
        }
    }

    private fun handleLogin() {
        // Odczytaj dane z interfejsu użytkownika
        val email = view?.findViewById<EditText>(R.id.editTextEmailLogin)?.text.toString()
        val password = view?.findViewById<EditText>(R.id.editTextPasswordLogin)?.text.toString()

        // Pobierz użytkownika z bazy danych
        lifecycleScope.launch(Dispatchers.Main) {
            val user = userRepository.getUserByEmail(email)

            // Sprawdź, czy użytkownik istnieje i hasło jest poprawne
            if (user != null && isPasswordValid(password, user.password, user.salt)) {
                // Udane logowanie
                Toast.makeText(requireContext(), "Login successful", Toast.LENGTH_SHORT).show()

                // Aktualizuj nagłówek NavigationView z danymi użytkownika
                updateNavigationViewHeader(user)

                val mainActivity = activity as MainActivity
                mainActivity.setUserLoggedInStatus(true)

                val navController = findNavController()
                navController.popBackStack()
            } else {
                // Błąd logowania
                Toast.makeText(requireContext(), "Invalid credentials", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateNavigationViewHeader(user: User) {
        // Aktualizuj nagłówek NavigationView z danymi użytkownika
        val navView = (activity as MainActivity).findViewById<NavigationView>(R.id.nav_view)
        val headerView = navView.getHeaderView(0)
        val avatarImageView = headerView.findViewById<ImageView>(R.id.avatarImageView)
        val navHeaderTitle = headerView.findViewById<TextView>(R.id.titleTextView)
        val navHeaderSubtitle = headerView.findViewById<TextView>(R.id.subtitleTextView)

        // Tutaj możesz umieścić dane użytkownika po zalogowaniu
        val username = user.username
        val email = user.email
        val avatarUrl = user.avatarUrl

        navHeaderTitle.text = username
        navHeaderSubtitle.text = email

        // Jeśli avatarUrl nie jest null, użyj go do ustawienia obrazu
        if (!avatarUrl.isNullOrEmpty()) {
            Picasso.get().load(user.avatarUrl).into(avatarImageView)
        } else {
            avatarImageView.setImageResource(R.mipmap.ic_launcher_round)
        }
    }

    private suspend fun handleRegister() {
        // Odczytaj dane z interfejsu użytkownika
        val usernameEditText = view?.findViewById<EditText>(R.id.editTextUsernameRegister)
        val emailEditText = view?.findViewById<EditText>(R.id.editTextEmailRegister)
        val passwordEditText = view?.findViewById<EditText>(R.id.editTextPasswordRegister)
        val passwordCheckEditText = view?.findViewById<EditText>(R.id.editTextPasswordRegisterConfirm)

        val username = usernameEditText?.text.toString()
        val email = emailEditText?.text.toString()
        val password = passwordEditText?.text.toString()
        val checkPassword = passwordCheckEditText?.text.toString()

        if (password == checkPassword){
            if (checkData(username, email, password)) {
                lifecycleScope.launch(Dispatchers.Main) {
                    val salt = generateSalt()
                    val hashedPassword = hashPassword(password, salt)

                    userRepository.registerUser(username, hashedPassword, email, salt)

                    Toast.makeText(requireContext(), "Registration successful", Toast.LENGTH_SHORT).show()

                    val user = userRepository.getUserByEmail(email)
                    Log.e("RegUser:", "$user")
                    if (user != null) {
                        updateNavigationViewHeader(user)
                    }

                    val mainActivity = activity as MainActivity
                    mainActivity.setUserLoggedInStatus(true)

                    val navController = findNavController()
                    navController.popBackStack()
                }
            }
        } else {
            Toast.makeText(requireContext(), "Password and password confirmation is not the same!", Toast.LENGTH_SHORT).show()
        }
    }

    private suspend fun checkData(username: String?, email: String?, password: String?): Boolean {
        // Sprawdź, czy pola nie są puste
        if (username.isNullOrBlank() || email.isNullOrBlank() || password.isNullOrBlank()) {
            Toast.makeText(requireContext(), "All fields must be filled", Toast.LENGTH_SHORT).show()
            return false
        }

        if(!isUsernameValid(username)){
            Toast.makeText(requireContext(), "Username has invalid signs.", Toast.LENGTH_SHORT).show()
            return false
        }

        if (username.length > 12) {
            Toast.makeText(requireContext(), "Username must not exceed 12 characters", Toast.LENGTH_SHORT).show()
            return false
        }

        // Sprawdź, czy adres email ma poprawny format
        if (!isValidEmail(email)) {
            Toast.makeText(requireContext(), "Invalid email address", Toast.LENGTH_SHORT).show()
            return false
        }

        val existingUserEmail = userRepository.getUserByEmail(email)?.email.toString()
        val existingUserUsername = userRepository.getUserByEmail(email)?.username.toString()
//        Log.e("user", "username: $existingUserUsername, email: $existingUserEmail")
        if (existingUserEmail == email || existingUserUsername == username) {
            Toast.makeText(requireContext(), "Email or username already exists. Please use a different one", Toast.LENGTH_SHORT).show()
            return false
        }

        // Sprawdź, czy hasło jest wystarczająco długie (możesz dostosować minimalną długość)
        val minPasswordLength = 6
        if (password.length < minPasswordLength) {
            Toast.makeText(requireContext(), "Password must be at least $minPasswordLength characters long", Toast.LENGTH_SHORT).show()
            return false
        }

        // Jeśli wszystkie warunki są spełnione, zwróć true
        return true
    }

    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun isUsernameValid(username: String?): Boolean {
        return !username.isNullOrBlank() && username.matches(Regex("[a-zA-Z0-9_]+"))
    }

    private fun showAllUsersInLogs() {
        lifecycleScope.launch(Dispatchers.Main) {
            val allUsers = userRepository.getAllUsers()
            Log.d("AllUsers", "All Users:")
            allUsers.forEach {
                Log.d("User", "ID: ${it.id}, Username: ${it.username}, Password: ${it.password}, Email: ${it.email}, Avatar: ${it.avatarUrl}, Salt: ${it.salt}")
            }
        }
    }

    private fun generateSalt(): String {
        val secureRandom = SecureRandom()
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        return salt.toString()
    }

    private fun hashPassword(password: String, salt: String): String {
        val passwordWithSalt = "$password$salt"
        val digest = MessageDigest.getInstance("SHA-256")
        val hashedBytes = digest.digest(passwordWithSalt.toByteArray())
        return hashedBytes.fold("") { str, it -> str + "%02x".format(it) }
    }

    private fun isPasswordValid(enteredPassword: String, hashedPassword: String, salt: String): Boolean {
        // Porównaj hasło wprowadzone przez użytkownika z hasłem w bazie danych
        val enteredPasswordHash = hashPassword(enteredPassword, salt)
        return enteredPasswordHash == hashedPassword
    }
}