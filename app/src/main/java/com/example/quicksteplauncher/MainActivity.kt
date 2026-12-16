package com.example.quicksteplauncher

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomsheet.BottomSheetBehavior
import java.text.SimpleDateFormat
import java.util.*

data class AppItem(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class MainActivity : AppCompatActivity() {

    private lateinit var allApps: List<AppItem>
    private lateinit var filteredApps: MutableList<AppItem>
    private lateinit var drawerAdapter: BaseAdapter
    private lateinit var sheetBehavior: BottomSheetBehavior<LinearLayout>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable transparent wallpaper background like Quickstep
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        allApps = loadApps()
        filteredApps = allApps.toMutableList()

        val root = FrameLayout(this)

        // 1. HOME WORKSPACE (At a Glance + Bottom Dock)
        val homeLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(56), dp(24), dp(28))
        }

        val dateText = TextView(this).apply {
            text = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setShadowLayer(4f, 0f, 2f, Color.argb(140, 0, 0, 0))
        }

        val subText = TextView(this).apply {
            text = "Swipe up for all apps"
            textSize = 14f
            setTextColor(Color.argb(220, 255, 255, 255))
            setShadowLayer(3f, 0f, 1f, Color.argb(140, 0, 0, 0))
            setPadding(0, dp(4), 0, 0)
        }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
        }

        // Bottom Dock (first 5 apps)
        val dockRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        }

        allApps.take(5).forEach { app ->
            val iconView = ImageView(this).apply {
                setImageDrawable(app.icon)
                layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f)
                setOnClickListener { launchApp(app.packageName) }
            }
            dockRow.addView(iconView)
        }

        homeLayout.addView(dateText)
        homeLayout.addView(subText)
        homeLayout.addView(spacer)
        homeLayout.addView(dockRow)

        // 2. PULL-UP APP DRAWER (Quickstep Scrim + Pill Search + 4-Column Grid)
        val coordinator = androidx.coordinatorlayout.widget.CoordinatorLayout(this)
        coordinator.addView(homeLayout, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        val drawerSheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), 0)
            background = GradientDrawable().apply {
                setColor(Color.argb(238, 28, 30, 36))
                cornerRadii = floatArrayOf(dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), dp(28).toFloat(), 0f, 0f, 0f, 0f)
            }
        }

        // Drag Handle Pill
        val handle = View(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.argb(120, 255, 255, 255))
                cornerRadius = dp(4).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(14)
            }
        }

        // Quickstep Pill Search Bar
        val searchBox = EditText(this).apply {
            hint = "Search apps"
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            textSize = 15f
            isSingleLine = true
            setPadding(dp(20), dp(12), dp(20), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.argb(255, 45, 48, 56))
                cornerRadius = dp(28).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(16)
            }
        }

        val gridView = GridView(this).apply {
            numColumns = 4
            verticalSpacing = dp(18)
            horizontalSpacing = dp(8)
            isNestedScrollingEnabled = true
        }

        drawerAdapter = object : BaseAdapter() {
            override fun getCount(): Int = filteredApps.size
            override fun getItem(position: Int): AppItem = filteredApps[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val item = filteredApps[position]
                val cell = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                }
                val icon = ImageView(this@MainActivity).apply {
                    setImageDrawable(item.icon)
                    layoutParams = LinearLayout.LayoutParams(dp(50), dp(50))
                }
                val label = TextView(this@MainActivity).apply {
                    text = item.label
                    textSize = 12f
                    setTextColor(Color.WHITE)
                    maxLines = 1
                    gravity = Gravity.CENTER
                    setPadding(0, dp(6), 0, 0)
                }
                cell.addView(icon)
                cell.addView(label)
                cell.setOnClickListener { launchApp(item.packageName) }
                return cell
            }
        }
        gridView.adapter = drawerAdapter

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim().lowercase()
                filteredApps.clear()
                filteredApps.addAll(
                    if (query.isEmpty()) allApps
                    else allApps.filter { it.label.lowercase().contains(query) }
                )
                drawerAdapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        drawerSheet.addView(handle)
        drawerSheet.addView(searchBox)
        drawerSheet.addView(gridView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        val sheetParams = androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ).apply {
            behavior = BottomSheetBehavior<LinearLayout>().apply {
                peekHeight = dp(42)
                isHideable = false
                state = BottomSheetBehavior.STATE_COLLAPSED
            }
        }
        coordinator.addView(drawerSheet, sheetParams)
        sheetBehavior = BottomSheetBehavior.from(drawerSheet)

        // Tap home area to expand drawer easily
        homeLayout.setOnClickListener {
            sheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        // Pressing Back collapses the App Drawer instead of exiting the launcher
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (sheetBehavior.state == BottomSheetBehavior.STATE_EXPANDED) {
                    sheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
                    searchBox.setText("")
                }
            }
        })

        root.addView(coordinator)
        setContentView(root)
    }

    private fun loadApps(): List<AppItem> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map {
                AppItem(
                    label = it.loadLabel(packageManager).toString(),
                    packageName = it.activityInfo.packageName,
                    icon = it.loadIcon(packageManager)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun launchApp(pkg: String) {
        packageManager.getLaunchIntentForPackage(pkg)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(it)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
