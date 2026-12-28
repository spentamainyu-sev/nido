package id.nido.downloader

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import id.nido.downloader.core.util.UrlValidator
import id.nido.downloader.di.NidoAppContainer
import id.nido.downloader.service.DownloadNotifications
import kotlinx.coroutines.launch
import okhttp3.Interceptor
import okhttp3.OkHttpClient

class NidoApplication : Application(), ImageLoaderFactory {
    lateinit var container: NidoAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = NidoAppContainer(this)
        DownloadNotifications.ensureChannels(this)

        // Lazy initialization in background to keep cold start < 1 second per PRD.
        container.appScope.launch {
            container.mediaEngine.initialize().onSuccess {
                val version = container.mediaEngine.getVersion()
                if (version.isNotBlank() && version != "Tidak diketahui") {
                    container.preferencesRepository.setEngineVersion(version, updatedAtEpochMs = 0L)
                }
            }
            container.queueManager.recoverInterruptedTasks()
        }
    }

    /**
     * Restricts Coil image loading to validated public HTTPS URLs only (no file://, content://, or LAN fetches).
     */
    override fun newImageLoader(): ImageLoader {
        val httpsOnlyClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(Interceptor { chain ->
                val url = chain.request().url.toString()
                if (!UrlValidator.isSafeThumbnailUrl(url)) {
                    throw SecurityException("Blocked unsafe thumbnail URL")
                }
                chain.proceed(chain.request())
            })
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(httpsOnlyClient)
            .components {
                // Reject non-HTTPS schemes before reaching fetchers.
                add(coil.intercept.Interceptor { chain ->
                    val data = chain.request.data?.toString()
                    if (!UrlValidator.isSafeThumbnailUrl(data)) {
                        return@Interceptor coil.request.ErrorResult(
                            drawable = null,
                            request = chain.request,
                            throwable = SecurityException("Blocked non-HTTPS thumbnail URI")
                        )
                    }
                    chain.proceed(chain.request)
                })
            }
            .build()
    }
}
