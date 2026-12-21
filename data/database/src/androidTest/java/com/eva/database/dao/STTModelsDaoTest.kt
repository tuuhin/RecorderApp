package com.eva.database.dao

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.eva.database.entity.STTModelEntity
import com.eva.testing.runtime.TestTimeZoneContext
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.toLocalDateTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class STTModelsDaoTest {

	@Inject
	lateinit var dao: STTModelsDao

	@get:Rule
	val hiltRule = HiltAndroidRule(this)

	// the date column stores milliseconds, so the fixture is truncated to survive the round trip
	private val updatedAt = Instant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
        .toLocalDateTime(TestTimeZoneContext.currentTimeZone())

	private fun createModel(
		modelId: String = "model-1",
		status: STTModelEntity.ModelStatus = STTModelEntity.ModelStatus.NOT_READY,
        archiveSize: Long = 1024,
        filesManifest: String? = null,
        licenseUrl: String? = null,
	) = STTModelEntity(
		modelId = modelId,
		locale = "en-in",
		externalModelURI = "https://example.com/model.zip",
		externalModelVersion = "v1.0",
		version = 1,
		modelURI = null,
        archiveSize = archiveSize,
        filesManifest = filesManifest,
        licenseUrl = licenseUrl,
		status = status,
		updatedAt = updatedAt,
	)

	@Before
	fun setUp() = runBlocking {
		hiltRule.inject()
		dao.readAllModelData().forEach { dao.deleteModelEntity(it) }
	}

    @Test
    fun updateOrInsertEntity_preserves_files_manifest_and_license_url() = runTest {
        val entity = createModel(
            status = STTModelEntity.ModelStatus.DOWNLOADED,
            filesManifest = "{\"files\":[]}",
            licenseUrl = "https://example.com/license",
        )

        dao.updateOrInsertEntity(entity)

        val stored = dao.readModelById("model-1")
        assertThat(stored?.filesManifest).isEqualTo("{\"files\":[]}")
        assertThat(stored?.licenseUrl).isEqualTo("https://example.com/license")
    }

	@Test
	fun updateOrInsertEntity_inserts_and_reads_back() = runTest {
		val entity = createModel(status = STTModelEntity.ModelStatus.DOWNLOADED)

        dao.updateOrInsertEntity(entity)

		assertThat(dao.readModelById("model-1")).isEqualTo(entity)
	}

	@Test
	fun updateOrInsertEntity_updates_existing_model() = runTest {
        dao.updateOrInsertEntity(createModel(archiveSize = 1024))

        dao.updateOrInsertEntity(createModel(archiveSize = 2048))

		val stored = dao.readAllModelData()

		assertThat(stored).hasSize(1)
        assertThat(stored.single().archiveSize).isEqualTo(2048L)
	}

	@Test
	fun updateOrInsertModelEntities_upserts_all() = runTest {
        dao.updateOrInsertEntity(createModel(modelId = "model-1", archiveSize = 1024))

		dao.updateOrInsertModelEntities(
            listOf(createModel(modelId = "model-1", archiveSize = 2048), createModel(modelId = "model-2")),
        )

        val sizes = dao.readAllModelData().associate { it.modelId to it.archiveSize }

		assertThat(sizes).hasSize(2)
		assertThat(sizes["model-1"]).isEqualTo(2048L)
		assertThat(sizes["model-2"]).isEqualTo(1024L)
	}

	@Test
	fun readModelById_returns_null_for_unknown_id() = runTest {
		assertThat(dao.readModelById("missing")).isNull()
	}

	@Test
	fun readAllModelData_returns_all_models() = runTest {
		dao.updateOrInsertModelEntities(listOf(createModel(modelId = "model-1"), createModel(modelId = "model-2")))

		assertThat(dao.readAllModelData()).hasSize(2)
	}

	@Test
	fun readModelsAsFlow_emits_all_models() = runTest {
		dao.updateOrInsertModelEntities(listOf(createModel(modelId = "model-1"), createModel(modelId = "model-2")))

		assertThat(dao.readModelsAsFlow().first()).hasSize(2)
	}

	@Test
	fun deleteModelEntity_removes_the_model() = runTest {
		val entity = createModel(modelId = "model-1")

		dao.updateOrInsertEntity(entity)

		dao.deleteModelEntity(entity)

		assertThat(dao.readAllModelData()).isEmpty()
	}
}
