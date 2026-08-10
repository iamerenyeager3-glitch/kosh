package com.kosh.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.kosh.app.KoshApp
import com.kosh.app.data.KoshRepository

/** Simple accessor for the app-wide repository from any composable. */
@Composable
fun koshRepository(): KoshRepository {
    val context = LocalContext.current
    return (context.applicationContext as KoshApp).container.repository
}
