package com.example.coptimizer.rules

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.coptimizer.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class RulesActivity : AppCompatActivity() {
    private val viewModel: RulesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_rules)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Rules"

        val scrollView = findViewById<ScrollView>(R.id.content_scroll)
        val container = findViewById<LinearLayout>(R.id.content_container)
        scrollView.setBackgroundColor(ContextCompat.getColor(this@RulesActivity, R.color.surface_variant))

        val title = TextView(this).apply {
            text = "Rules"
            textSize = 24f
            setTextColor(ContextCompat.getColor(this@RulesActivity, R.color.text_primary))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        container.addView(title)

        val addQuickTemplates = MaterialButton(this).apply {
            text = "Add Quick Templates"
            setOnClickListener {
                viewModel.addBatteryBelowBrightnessRule()
                viewModel.addNightWifiOffRule()
                Snackbar.make(container, "Added sample rules", Snackbar.LENGTH_SHORT).show()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }
        container.addView(addQuickTemplates)

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        container.addView(list)

        lifecycleScope.launch {
            viewModel.rules.collectLatest { rules ->
                list.removeAllViews()
                rules.forEach { rule ->
                    val card = MaterialCardView(this@RulesActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            bottomMargin = 12
                        }
                        radius = 16f
                        cardElevation = 2f
                        setCardBackgroundColor(ContextCompat.getColor(this@RulesActivity, R.color.surface_background))
                    }
                    
                    val row = LinearLayout(this@RulesActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        setPadding(20, 20, 20, 20)
                    }

                    val nameView = TextView(this@RulesActivity).apply {
                        text = rule.name
                        textSize = 16f
                        setTextColor(ContextCompat.getColor(this@RulesActivity, R.color.text_primary))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    row.addView(nameView)

                    val toggle = SwitchMaterial(this@RulesActivity).apply {
                        isChecked = rule.enabled
                        setOnCheckedChangeListener { _, isChecked ->
                            viewModel.setEnabled(rule.id, isChecked)
                        }
                    }
                    row.addView(toggle)

                    val deleteBtn = MaterialButton(this@RulesActivity).apply {
                        text = "Delete"
                        setOnClickListener {
                            viewModel.delete(rule)
                            Snackbar.make(container, "Rule deleted", Snackbar.LENGTH_SHORT).show()
                        }
                    }
                    row.addView(deleteBtn)

                    card.addView(row)
                    list.addView(card)
                }
                if (rules.isEmpty()) {
                    val emptyCard = MaterialCardView(this@RulesActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                        radius = 16f
                        cardElevation = 2f
                        setCardBackgroundColor(ContextCompat.getColor(this@RulesActivity, R.color.surface_background))
                    }
                    
                    val empty = TextView(this@RulesActivity).apply {
                        text = "No rules yet. Tap 'Add Quick Templates' to start."
                        textSize = 14f
                        setTextColor(ContextCompat.getColor(this@RulesActivity, R.color.text_secondary))
                        setPadding(20, 20, 20, 20)
                        gravity = android.view.Gravity.CENTER
                    }
                    emptyCard.addView(empty)
                    list.addView(emptyCard)
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}


