package com.ip.dosecue.feature.settings.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.ip.dosecue.core.common.coroutines.Dispatcher
import com.ip.dosecue.core.common.coroutines.DoseCueDispatchers.IO
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Writes an export somewhere shareable and returns a content URI for it. An interface, so the
 * ViewModel holds no Context and can be unit-tested with a fake.
 */
interface ExportFileWriter {
    suspend fun write(json: String): Uri
}

internal class CacheExportFileWriter @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
) : ExportFileWriter {

    override suspend fun write(json: String): Uri = withContext(ioDispatcher) {
        // The cache dir is private; FileProvider grants the receiving app temporary read access.
        val file = File(context.cacheDir, FILE_NAME).apply { writeText(json) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private companion object {
        const val FILE_NAME = "dosecue_export.json"
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ExportModule {
    @Binds
    abstract fun bindExportFileWriter(impl: CacheExportFileWriter): ExportFileWriter
}
