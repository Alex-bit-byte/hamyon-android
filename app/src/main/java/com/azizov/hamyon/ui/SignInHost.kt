package com.azizov.hamyon.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Показывает страницы входа Google, которые просит `SignInBridge`; стоит в корне интерфейса. */
@Composable
fun SignInHost() {
    val bridge = LocalContainer.current.signInBridge
    val request by bridge.request.collectAsStateWithLifecycle()
    fun answer(result: ActivityResult) { bridge.request.value?.result?.complete(result) }
    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult(), ::answer)
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult(), ::answer)
    LaunchedEffect(request) {
        val next = request ?: return@LaunchedEffect
        if (next.launched) return@LaunchedEffect
        next.launched = true
        try {
            next.chooser?.let(chooser::launch)
            next.consent?.let { consent.launch(IntentSenderRequest.Builder(it).build()) }
        } catch (e: Exception) {
            next.result.completeExceptionally(com.azizov.hamyon.logic.CloudProblem.Other(e.message ?: e.toString()))
        }
    }
}
