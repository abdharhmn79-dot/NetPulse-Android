# Keep Room entities & DAOs
-keep class com.netpulse.monitor.data.local.db.** { *; }
-keep class com.netpulse.monitor.domain.model.** { *; }

# Keep WorkManager workers
-keep class com.netpulse.monitor.worker.** { *; }

# Keep Kotlin coroutines metadata
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
