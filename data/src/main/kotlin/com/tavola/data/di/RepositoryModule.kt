package com.tavola.data.di

import com.tavola.data.auth.FirebaseAuthRepository
import com.tavola.data.calendar.FirestoreCalendarRepository
import com.tavola.data.group.FirestoreGroupRepository
import com.tavola.data.recipe.FirestoreRecipeRepository
import com.tavola.data.shopping.FirestoreShoppingRepository
import com.tavola.data.time.SystemNowProvider
import com.tavola.data.time.SystemTodayProvider
import com.tavola.domain.repository.AuthRepository
import com.tavola.domain.repository.CalendarRepository
import com.tavola.domain.repository.GroupRepository
import com.tavola.domain.repository.RecipeRepository
import com.tavola.domain.repository.ShoppingRepository
import com.tavola.domain.time.NowProvider
import com.tavola.domain.time.TodayProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: FirebaseAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindCalendarRepository(impl: FirestoreCalendarRepository): CalendarRepository

    @Binds
    @Singleton
    abstract fun bindGroupRepository(impl: FirestoreGroupRepository): GroupRepository

    @Binds
    abstract fun bindRecipeRepository(impl: FirestoreRecipeRepository): RecipeRepository

    @Binds
    abstract fun bindShoppingRepository(impl: FirestoreShoppingRepository): ShoppingRepository

    @Binds
    abstract fun bindTodayProvider(impl: SystemTodayProvider): TodayProvider

    @Binds
    abstract fun bindNowProvider(impl: SystemNowProvider): NowProvider
}
