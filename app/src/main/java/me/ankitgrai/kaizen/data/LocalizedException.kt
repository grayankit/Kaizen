package me.ankitgrai.kaizen.data

import android.content.Context
import androidx.annotation.StringRes
import me.ankitgrai.kaizen.R

open class LocalizedException(
    @StringRes val messageRes: Int,
    vararg val messageArgs: Any,
) : Exception()

fun Throwable.localizedMessage(
    context: Context,
    @StringRes fallbackRes: Int = R.string.error_generic,
): String = when (this) {
    is LocalizedException -> context.getString(messageRes, *messageArgs)
    else -> message ?: context.getString(fallbackRes)
}
