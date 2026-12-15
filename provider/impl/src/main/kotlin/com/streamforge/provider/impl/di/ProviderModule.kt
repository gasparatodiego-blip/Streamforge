package com.streamforge.provider.impl.di

import com.streamforge.provider.api.EmbedExtractor
import com.streamforge.provider.api.StreamProvider
import com.streamforge.provider.impl.dev.DevSampleProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class ProviderModule {
    @Multibinds
    abstract fun streamProviders(): Set<StreamProvider>

    @Multibinds
    abstract fun embedExtractors(): Set<EmbedExtractor>

    // Fase 3: provider di test. Fase 4: sostituito/affiancato dal primo provider reale.
    @Binds
    @IntoSet
    abstract fun devSampleProvider(impl: DevSampleProvider): StreamProvider
}
