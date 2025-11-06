package com.example.coptimizer.agent

import android.content.Context

object AgentConfig {
    private const val PREFS = "agent_prefs"
    private const val KEY_SHADOW = "shadow_mode"

    fun isShadowMode(context: Context): Boolean {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return sp.getBoolean(KEY_SHADOW, true) // default: shadow ON
    }

    fun setShadowMode(context: Context, shadow: Boolean) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp.edit().putBoolean(KEY_SHADOW, shadow).apply()
    }
}


