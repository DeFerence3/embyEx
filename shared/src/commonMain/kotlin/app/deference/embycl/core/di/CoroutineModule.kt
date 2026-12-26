package app.deference.embycl.core.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

/** Qualifier of the [CoroutineScope] for work that must outlive a screen. */
const val APPLICATION_SCOPE = "application"

@Module
class CoroutineModule {
    /**
     * Lives as long as the process and is never cancelled. A failing child doesn't
     * cancel its siblings. Work that blocks switches to an injected IO dispatcher.
     */
    @Single
    @Named(APPLICATION_SCOPE)
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
