package com.netpulse.monitor.util

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.unit.LayoutDirection
import com.netpulse.monitor.domain.model.AppLanguage
import java.util.Locale

object LocaleHelper {

    fun wrapContext(base: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM) return base
        val locale = Locale(language.tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun layoutDirectionFor(language: AppLanguage): LayoutDirection {
        val effectiveLocale = when (language) {
            AppLanguage.ARABIC -> Locale("ar")
            AppLanguage.ENGLISH -> Locale("en")
            AppLanguage.SYSTEM -> Locale.getDefault()
        }
        return if (effectiveLocale.language.startsWith("ar")) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }
    }
}
