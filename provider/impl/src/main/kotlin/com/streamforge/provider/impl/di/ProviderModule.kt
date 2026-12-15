package com.streamforge.provider.impl.di

import com.streamforge.provider.api.EmbedExtractor
import com.streamforge.provider.api.StreamProvider
import com.streamforge.provider.impl.userlink.UserLinkProvider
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

    @Binds
    @IntoSet
    abstract fun userLinkProvider(impl: UserLinkProvider): StreamProvider
}
