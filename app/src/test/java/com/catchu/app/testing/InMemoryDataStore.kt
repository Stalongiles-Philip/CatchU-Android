package com.catchu.app.testing

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** A [DataStore] without a file. */
class InMemoryDataStore<T>(initial: T) : DataStore<T> {
    private val state = MutableStateFlow(initial)

    val value: T get() = state.value

    override val data: Flow<T> = state

    override suspend fun updateData(transform: suspend (t: T) -> T): T = state.updateAndGet { transform(it) }
}
