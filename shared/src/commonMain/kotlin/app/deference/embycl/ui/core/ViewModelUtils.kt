/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl.ui.core

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

context(viewmodel: ViewModel)
fun <T> MutableStateFlow<T>.asState(onStart: suspend FlowCollector<T>.() -> Unit): StateFlow<T>{
    return this
        .onStart(onStart)
        .stateIn(viewmodel.viewModelScope, SharingStarted.WhileSubscribed(5000),this.value)
}