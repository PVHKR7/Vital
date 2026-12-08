package com.mavik.vital.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** Map Firestore snapshots off the main thread, then dedupe. */
fun <T, R> Flow<T>.mapDistinctOnDefault(transform: (T) -> R): Flow<R> =
    map(transform).flowOn(Dispatchers.Default).distinctUntilChanged()
