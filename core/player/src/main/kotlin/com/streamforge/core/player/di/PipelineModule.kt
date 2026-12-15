package com.streamforge.core.player.di

import com.streamforge.core.player.pipeline.CandidateChecker
import com.streamforge.core.player.pipeline.CandidateProbe
import com.streamforge.core.player.pipeline.HealthStore
import com.streamforge.core.player.pipeline.RoomHealthStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PipelineModule {
    @Binds
    abstract fun candidateChecker(impl: CandidateProbe): CandidateChecker

    @Binds
    abstract fun healthStore(impl: RoomHealthStore): HealthStore
}
