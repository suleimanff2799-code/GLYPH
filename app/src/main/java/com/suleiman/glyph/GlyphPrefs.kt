package com.suleiman.glyph

import android.content.Context

object GlyphPrefs {
    private const val FILE = "glyph_preferences"
    private fun p(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun get(context: Context, key: String, fallback: String) = p(context).getString(key, fallback) ?: fallback
    fun getInt(context: Context, key: String, fallback: Int) = p(context).getInt(key, fallback)
    fun getBoolean(context: Context, key: String, fallback: Boolean) = p(context).getBoolean(key, fallback)
    fun put(context: Context, key: String, value: String) { p(context).edit().putString(key, value).apply() }
    fun put(context: Context, key: String, value: Int) { p(context).edit().putInt(key, value).apply() }
    fun put(context: Context, key: String, value: Boolean) { p(context).edit().putBoolean(key, value).apply() }
}
