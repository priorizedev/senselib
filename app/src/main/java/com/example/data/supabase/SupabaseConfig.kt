package com.example.data.supabase

import com.example.BuildConfig

object SupabaseConfig {
    // Read directly from BuildConfig injected by Secrets Gradle Plugin (.env / AI Studio Secrets)
    val DEFAULT_SUPABASE_URL: String
        get() = runCatching { BuildConfig::class.java.getField("SUPABASE_URL").get(null) as? String }
            .getOrNull()
            ?.trim()
            ?.removeSurrounding("\"")
            ?.removeSurrounding("'")
            ?.removeSuffix("/")
            ?.takeIf { it.startsWith("https://") }
            ?: ""

    val DEFAULT_SUPABASE_ANON_KEY: String
        get() = runCatching { BuildConfig::class.java.getField("SUPABASE_ANON_KEY").get(null) as? String }
            .getOrNull()
            ?.trim()
            ?.removeSurrounding("\"")
            ?.removeSurrounding("'")
            ?.takeIf { it.isNotBlank() && !it.contains("placeholder", ignoreCase = true) }
            ?: ""

    // Do not bundle database DDL or admin SQL inside the client APK.
    // Apply the hardened schema from /supabase_schema.sql directly in the Supabase SQL Editor.
    val SQL_SCHEMA_SCRIPT: String =
        "-- O script SQL oficial (supabase_schema.sql) foi removido do APK de produção por segurança.\n" +
        "-- Execute o arquivo supabase_schema.sql diretamente no SQL Editor do painel Supabase."
}
