# Glance and WorkManager instantiate these by name.
-keep class * extends androidx.work.ListenableWorker
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
-keep class * extends androidx.glance.appwidget.action.ActionCallback
