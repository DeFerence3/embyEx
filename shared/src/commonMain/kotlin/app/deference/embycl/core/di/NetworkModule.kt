package app.deference.embycl.core.di

import app.deference.embycl.core.networking.ImageRequestAuthorizer
import app.deference.embycl.core.networking.UserAgentProvider
import app.deference.embycl.core.networking.clientEngine
import app.deference.embycl.core.networking.configureAuth
import app.deference.embycl.core.networking.configureContentNegotiation
import app.deference.embycl.core.networking.configureDefaultRequest
import app.deference.embycl.core.networking.configureLogging
import app.deference.embycl.core.networking.configureMediaDownloads
import app.deference.embycl.core.networking.configureValidation
import app.deference.embycl.core.networking.urlInterceptor
import app.deference.embycl.core.utils.Log
import coil3.util.Logger
import io.ktor.client.HttpClient
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.plugin
import io.ktor.http.userAgent
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Module
class NetworkModule {

	@Single
	@Named("media_download")
	fun provideMediaDownloadHttpClient(): HttpClient = HttpClient(clientEngine) {
		configureMediaDownloads()
	}

	@Single
	fun āprovideHttpClient(
		userAgentProvider: UserAgentProvider
	): HttpClient {
		return HttpClient(engineFactory = clientEngine) {
			configureValidation()
			configureDefaultRequest(userAgentProvider)
			configureContentNegotiation()
			configureAuth()
			configureLogging()
		}.apply {
			urlInterceptor()
		}
	}
	
	@Single
	@Named("image_client")
	internal fun provideImageHttpClient(
		userAgentProvider: UserAgentProvider,
		authorizer: ImageRequestAuthorizer,
	): HttpClient {
		return HttpClient(engineFactory = clientEngine) {
			// ONLY the user agent here: ImageRequestAuthorizer adds the headers each account's images need.
			// Do NOT install ContentNegotiation, Auth, or your custom Loggin plugin.
			// Do NOT set accept(ContentType.Application.Json).
			install(DefaultRequest) {
				userAgent(userAgentProvider.getUserAgent())
			}
		}.apply {
			// Added after HttpRedirect, so it runs for every hop of a redirected request.
			plugin(HttpSend).intercept { request ->
				authorizer.authorize(request = request)
				execute(request)
			}
		}
	}
	
	@Single
	@Named("download")
	fun provideLightHttpClient(): HttpClient {
		/**
		 * A HttpClient configured specifically
		 * for downloading assets (with higher timeout settings).
		 */
		return HttpClient(engineFactory = clientEngine) {
			configureLogging()
			install(HttpTimeout) {
				connectTimeoutMillis = 10_000
				socketTimeoutMillis = 30_000
				// Downloads may legitimately take minutes; only stalled connections time out.
			}
		}
	}
	
	@Single
	@Named("coil-logger")
	fun provideCoilLogger(): Logger = object : Logger {
		override var minLevel: Logger.Level = Logger.Level.Debug
		override fun log(tag: String, level: Logger.Level, message: String?, throwable: Throwable?) {
			Log.i("Coil-Image") { "($level): $message" }
			throwable?.printStackTrace()
		}
	}
	
}
