package com.eva.testing.runtime

import com.eva.database.di.TimeZoneModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton
import kotlinx.datetime.TimeZoneContext

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [TimeZoneModule::class],
)
object TestTimeZoneModule {

    @Provides
    @Singleton
    fun providesTimeZoneContext(): TimeZoneContext = TestTimeZoneContext
}
