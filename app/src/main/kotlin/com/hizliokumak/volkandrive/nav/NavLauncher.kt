package com.hizliokumak.volkandrive.nav

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Navigasyon Google Haritalar'a devredilir (kendi harita/rota motorumuz yoktur).
 * Kalan km / varış saatini Haritalar gösterir; bu uygulama o değerleri OKUYAMAZ ve uydurmaz.
 */
object NavLauncher {
    private const val MAPS = "com.google.android.apps.maps"

    /** true = bir uygulama isteği aldı. Hedef metni Haritalar'a gider (Ev/İş adresleri de dahil). */
    fun navigate(context: Context, destination: String): Boolean {
        val q = Uri.encode(destination)
        val attempts = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$q&mode=d")).setPackage(MAPS),
            Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$q&mode=d")),
            Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$q")),
        )
        for (intent in attempts) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (e: ActivityNotFoundException) {
                // sıradaki yöntemi dene
            }
        }
        return false
    }
}
