package com.example.calculator

import android.Manifest
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsetsController
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.calculator.data.model.HistoryEntry
import com.example.calculator.data.model.ThemeConfig
import com.example.calculator.databinding.ActivityMainBinding
import com.example.calculator.platform.ShakeDetector
import com.example.calculator.security.AppLockManager
import com.example.calculator.security.BiometricHelper
import com.example.calculator.ui.CalculatorViewModel
import com.example.calculator.ui.DialogUtils
import com.example.calculator.ui.HistoryAdapter
import com.google.android.material.navigation.NavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel by viewModels<CalculatorViewModel>()
    private lateinit var appLockManager: AppLockManager
    private lateinit var biometricHelper: BiometricHelper
    private lateinit var sensorManager: SensorManager
    private lateinit var shakeDetector: ShakeDetector
    private lateinit var drawerToggle: ActionBarDrawerToggle
    private val historyAdapter = HistoryAdapter { entry -> onHistorySelected(entry) }

    private val requestNotifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        appLockManager = AppLockManager(this)
        biometricHelper = BiometricHelper(this)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        shakeDetector = ShakeDetector {
            viewModel.clear()
            DialogUtils.showMessage(this, "Cleared", "Calculator was cleared by shake gesture.")
        }

        setupDrawer()
        setupButtons()
        setupPanels()
        setupObservers()
        setupMenu()
        requestNotificationPermissionIfNeeded()
        viewModel.connectCloud()
        viewModel.loadWeather(binding.weatherCityInput.text?.toString().orEmpty())
        ensurePinFlow()
    }

    override fun onResume() {
        super.onResume()
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.also {
            sensorManager.registerListener(shakeDetector, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(shakeDetector)
    }

    private fun setupDrawer() {
        drawerToggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.toolbar,
            R.string.drawer_open,
            R.string.drawer_close
        )
        binding.drawerLayout.addDrawerListener(drawerToggle)
        drawerToggle.syncState()
        binding.navigationView.setNavigationItemSelectedListener(onDrawerItemSelected())
    }

    private fun onDrawerItemSelected() = NavigationView.OnNavigationItemSelectedListener { item ->
        when (item.itemId) {
            R.id.nav_hide -> showPanel(Panel.NONE)
            R.id.nav_history -> showPanel(Panel.HISTORY)
            R.id.nav_theme -> showPanel(Panel.THEME)
            R.id.nav_weather -> showPanel(Panel.WEATHER)
            R.id.nav_security -> showPanel(Panel.SECURITY)
            else -> return@OnNavigationItemSelectedListener false
        }
        item.isChecked = true
        binding.drawerLayout.closeDrawer(Gravity.START)
        true
    }

    private fun setupButtons() {
        val appendButtons = mapOf(
            binding.button0 to "0", binding.button1 to "1", binding.button2 to "2", binding.button3 to "3",
            binding.button4 to "4", binding.button5 to "5", binding.button6 to "6", binding.button7 to "7",
            binding.button8 to "8", binding.button9 to "9", binding.buttonDot to ".",
            binding.buttonPlus to "+", binding.buttonMinus to "−", binding.buttonMultiply to "×",
            binding.buttonDivide to "÷", binding.buttonPower to "^", binding.buttonOpen to "(", binding.buttonClose to ")"
        )
        appendButtons.forEach { (button, value) -> button.setOnClickListener { viewModel.append(value) } }
        binding.buttonClear.setOnClickListener { viewModel.clear() }
        binding.buttonBackspace.setOnClickListener { viewModel.backspace() }
        binding.buttonEquals.setOnClickListener { viewModel.evaluate() }

        binding.themeBlueButton.setOnClickListener { viewModel.setThemeColor(Color.parseColor("#2563EB")) }
        binding.themeGreenButton.setOnClickListener { viewModel.setThemeColor(Color.parseColor("#10B981")) }
        binding.themePurpleButton.setOnClickListener { viewModel.setThemeColor(Color.parseColor("#7C3AED")) }
        binding.themeSunsetButton.setOnClickListener { viewModel.setThemeColor(Color.parseColor("#EA580C")) }

        binding.loadWeatherButton.setOnClickListener {
            viewModel.loadWeather(binding.weatherCityInput.text?.toString().orEmpty())
        }
        binding.clearHistoryButton.setOnClickListener { viewModel.clearHistory() }
        binding.changePinButton.setOnClickListener { createOrChangePin() }
        binding.resetPinButton.setOnClickListener { resetPinWithBiometric() }
        binding.lockNowButton.setOnClickListener {
            viewModel.markUnlocked(false)
            promptUnlock(force = true)
        }
    }

    private fun setupPanels() {
        binding.historyRecycler.layoutManager = LinearLayoutManager(this)
        binding.historyRecycler.adapter = historyAdapter
        binding.orientationHintText.text = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            getString(R.string.orientation_landscape_hint)
        } else {
            getString(R.string.orientation_portrait_hint)
        }
        binding.biometricStatusValue.text = if (biometricHelper.canAuthenticate()) {
            "Fingerprint / face / device credential can be used."
        } else {
            "Biometric authentication is not available on this device."
        }
        binding.pinStatusValue.text = if (appLockManager.hasPin()) getString(R.string.pin_status_enabled) else "PIN not created yet"
        showPanel(Panel.NONE)
    }

    private fun setupObservers() {
        viewModel.expression.observe(this) { binding.expressionText.text = it.ifBlank { "0" } }
        viewModel.result.observe(this) { binding.resultText.text = it }
        viewModel.history.observe(this) {
            historyAdapter.submitList(it)
            binding.historyEmptyText.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
            binding.historyCountValue.text = it.size.toString()
        }
        viewModel.lastError.observe(this) {
            binding.errorText.visibility = if (it.isNullOrBlank()) View.GONE else View.VISIBLE
            binding.errorText.text = it.orEmpty()
        }
        viewModel.isUnlocked.observe(this) { unlocked ->
            binding.lockStateValue.text = if (unlocked) getString(R.string.lock_state_unlocked) else getString(R.string.lock_state_locked)
            binding.lockOverlay.visibility = if (appLockManager.hasPin() && !unlocked) View.VISIBLE else View.GONE
        }
        viewModel.themeConfig.observe(this) { applyTheme(it) }
        viewModel.weatherStatus.observe(this) { binding.weatherStatusText.text = it }
        viewModel.weatherInfo.observe(this) {
            binding.weatherCityValue.text = it.city
            binding.weatherTemperatureValue.text = it.temperatureText
            binding.weatherWindValue.text = it.windText
            binding.weatherConditionValue.text = it.conditionText
            binding.weatherUpdatedValue.text = it.updatedText
        }
    }

    private fun setupMenu() {
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_lock -> {
                    viewModel.markUnlocked(false)
                    promptUnlock(force = true)
                    true
                }
                else -> false
            }
        }
    }

    private fun showPanel(panel: Panel) {
        val isCalculator = panel == Panel.NONE
        binding.syncInfoText.visibility = if (isCalculator) View.VISIBLE else View.GONE
        binding.displayCard.visibility = if (isCalculator) View.VISIBLE else View.GONE
        binding.keypadContainer.visibility = if (isCalculator) View.VISIBLE else View.GONE
        binding.sectionCard.visibility = if (isCalculator) View.GONE else View.VISIBLE
        binding.emptyPanelText.visibility = View.GONE
        binding.historyPanel.visibility = if (panel == Panel.HISTORY) View.VISIBLE else View.GONE
        binding.themePanel.visibility = if (panel == Panel.THEME) View.VISIBLE else View.GONE
        binding.weatherPanel.visibility = if (panel == Panel.WEATHER) View.VISIBLE else View.GONE
        binding.securityPanel.visibility = if (panel == Panel.SECURITY) View.VISIBLE else View.GONE
    }

    private fun onHistorySelected(entry: HistoryEntry) {
        viewModel.copyHistoryEntryToExpression(entry)
        showPanel(Panel.HISTORY)
    }

    private fun applyTheme(config: ThemeConfig) {
        val primaryColor = config.primaryColor
        val backgroundColor = ColorUtils.blendARGB(primaryColor, Color.parseColor("#020617"), 0.92f)
        val panelColor = ColorUtils.blendARGB(primaryColor, Color.parseColor("#111827"), 0.82f)
        val cardColor = ColorUtils.blendARGB(primaryColor, Color.parseColor("#020617"), 0.88f)
        val numberColor = ColorUtils.blendARGB(primaryColor, Color.parseColor("#1E293B"), 0.75f)
        val actionColor = ColorUtils.blendARGB(primaryColor, Color.parseColor("#334155"), 0.55f)

        window.statusBarColor = primaryColor
        window.navigationBarColor = backgroundColor
        window.decorView.setBackgroundColor(backgroundColor)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS)
        }

        binding.rootLayout.setBackgroundColor(backgroundColor)
        binding.sectionCard.setCardBackgroundColor(panelColor)
        binding.displayCard.setCardBackgroundColor(cardColor)
        binding.toolbar.setBackgroundColor(ColorUtils.blendARGB(primaryColor, Color.BLACK, 0.35f))
        binding.navigationView.setBackgroundColor(panelColor)
        binding.lockOverlay.setBackgroundColor(ColorUtils.setAlphaComponent(Color.BLACK, 168))

        val numberButtons = listOf(
            binding.button0, binding.button1, binding.button2, binding.button3, binding.button4,
            binding.button5, binding.button6, binding.button7, binding.button8, binding.button9,
            binding.buttonDot
        )
        val actionButtons = listOf(
            binding.buttonClear, binding.buttonBackspace, binding.buttonOpen, binding.buttonClose,
            binding.buttonPlus, binding.buttonMinus, binding.buttonMultiply, binding.buttonDivide,
            binding.buttonPower, binding.clearHistoryButton, binding.changePinButton,
            binding.resetPinButton, binding.lockNowButton, binding.loadWeatherButton
        )
        numberButtons.forEach { it.backgroundTintList = ColorStateList.valueOf(numberColor) }
        actionButtons.forEach { it.backgroundTintList = ColorStateList.valueOf(actionColor) }
        binding.buttonEquals.backgroundTintList = ColorStateList.valueOf(primaryColor)

        listOf(binding.themeBlueButton, binding.themeGreenButton, binding.themePurpleButton, binding.themeSunsetButton).forEach {
            it.strokeColor = ColorStateList.valueOf(primaryColor)
            it.setTextColor(Color.WHITE)
        }
    }

    private fun ensurePinFlow() {
        if (!appLockManager.hasPin()) {
            viewModel.markUnlocked(true)
            createOrChangePin(isFirstTime = true)
            return
        }
        if (viewModel.isUnlocked.value != true) {
            promptUnlock(force = true)
        }
    }

    private fun createOrChangePin(isFirstTime: Boolean = false) {
        DialogUtils.showTextInput(
            this,
            if (isFirstTime) getString(R.string.pin_title_create) else getString(R.string.pin_title_change),
            if (isFirstTime) getString(R.string.pin_message_create) else getString(R.string.pin_message_change),
            onConfirm = { pin ->
                if (pin.length !in 4..8 || !pin.all { it.isDigit() }) {
                    DialogUtils.showMessage(this, getString(R.string.invalid_pin_title), getString(R.string.invalid_pin_message))
                    return@showTextInput
                }
                appLockManager.savePin(pin)
                viewModel.markUnlocked(true)
                binding.pinStatusValue.text = getString(R.string.pin_status_enabled)
                DialogUtils.showMessage(this, getString(R.string.saved_title), getString(R.string.saved_pin_message))
            }
        )
    }

    private fun promptUnlock(force: Boolean) {
        DialogUtils.showTextInput(
            this,
            getString(R.string.pin_title_unlock),
            getString(R.string.pin_message_unlock),
            onConfirm = { pin ->
                if (appLockManager.validatePin(pin)) {
                    viewModel.markUnlocked(true)
                } else {
                    DialogUtils.showMessage(this, getString(R.string.wrong_pin_title), getString(R.string.wrong_pin_message))
                    if (force) promptUnlock(force = true)
                }
            },
            neutralText = if (biometricHelper.canAuthenticate()) getString(R.string.biometric_button) else null,
            onNeutral = {
                biometricHelper.authenticate(
                    onSuccess = { viewModel.markUnlocked(true) },
                    onError = {
                        DialogUtils.showMessage(this, getString(R.string.biometric_error_title), it)
                        if (force) promptUnlock(force = true)
                    }
                )
            }
        )
    }

    private fun resetPinWithBiometric() {
        if (!biometricHelper.canAuthenticate()) {
            DialogUtils.showMessage(this, getString(R.string.unavailable_title), getString(R.string.unavailable_biometric))
            return
        }
        biometricHelper.authenticate(
            onSuccess = {
                appLockManager.clearPin()
                viewModel.markUnlocked(true)
                createOrChangePin(isFirstTime = true)
            },
            onError = { DialogUtils.showMessage(this, getString(R.string.biometric_error_title), it) }
        )
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    enum class Panel { NONE, HISTORY, THEME, WEATHER, SECURITY }
}
