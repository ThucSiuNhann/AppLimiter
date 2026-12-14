package com.example.applimiter

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var store: Store
    private lateinit var appAdapter: AppAdapter
    private lateinit var status: TextView
    private lateinit var btnAccessibility: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        store = Store(this)
        status = findViewById(R.id.status)
        btnAccessibility = findViewById(R.id.btnAccessibility)

        btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        appAdapter = AppAdapter(store) { app -> showLimitDialog(app) }
        findViewById<RecyclerView>(R.id.list).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = appAdapter
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }

        loadApps()
    }

    override fun onResume() {
        super.onResume()
        val enabled = isServiceEnabled()
        status.text = if (enabled) {
            "Trạng thái: ĐANG CHẠY"
        } else {
            "Trạng thái: CHƯA BẬT. Bấm nút bên dưới, chọn App Limiter rồi bật."
        }
        btnAccessibility.visibility = if (enabled) View.GONE else View.VISIBLE
        appAdapter.notifyDataSetChanged() // cập nhật số phút đã dùng
    }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':')
            .mapNotNull { ComponentName.unflattenFromString(it) }
            .any { it.packageName == packageName && it.className == LimiterService::class.java.name }
    }

    private fun loadApps() {
        Thread {
            val pm = packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

            // Không cho chọn app màn hình chính, nếu không sẽ bị đá về chính nó mãi.
            val homePackages = pm.queryIntentActivities(homeIntent, 0)
                .map { it.activityInfo.packageName }
                .toSet()

            val limits = store.getLimits()
            val apps = pm.queryIntentActivities(launcherIntent, 0)
                .map { it.activityInfo.packageName to it }
                .filter { (pkg, _) -> pkg != packageName && pkg !in homePackages }
                .distinctBy { it.first }
                .map { (pkg, info) -> AppInfo(pkg, info.loadLabel(pm).toString(), info.loadIcon(pm)) }
                .sortedWith(
                    compareByDescending<AppInfo> { limits.containsKey(it.pkg) }
                        .thenBy { it.label.lowercase() }
                )

            runOnUiThread { appAdapter.submit(apps) }
        }.start()
    }

    private fun showLimitDialog(app: AppInfo) {
        val current = store.getLimit(app.pkg)

        // Đã hết giờ hôm nay thì không cho đổi hoặc gỡ giới hạn (chống "lách luật").
        if (current != null && store.usedMs(app.pkg) >= current * 60_000L) {
            Toast.makeText(
                this,
                "${app.label} đã hết giờ hôm nay. Ngày mai mới đổi được giới hạn.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "Số phút mỗi ngày"
            current?.let { setText(it.toString()) }
        }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val container = FrameLayout(this).apply {
            setPadding(pad, 0, pad, 0)
            addView(input)
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(app.label)
            .setMessage("Giới hạn mỗi ngày (phút)")
            .setView(container)
            .setPositiveButton("Lưu") { _, _ ->
                val minutes = input.text.toString().toIntOrNull()
                if (minutes == null || minutes < 1) {
                    Toast.makeText(this, "Nhập số phút từ 1 trở lên", Toast.LENGTH_SHORT).show()
                } else {
                    store.setLimit(app.pkg, minutes)
                    appAdapter.notifyDataSetChanged()
                }
            }
            .setNegativeButton("Hủy", null)

        if (current != null) {
            builder.setNeutralButton("Xóa giới hạn") { _, _ ->
                store.setLimit(app.pkg, null)
                appAdapter.notifyDataSetChanged()
            }
        }
        builder.show()
    }
}
