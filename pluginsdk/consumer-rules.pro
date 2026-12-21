# Binder interfaces and parcelables cross the process boundary between EmbyEx and plugins.
# Generated code references them directly, but keep them whole so both sides always agree.
-keep class app.deference.embyex.plugin.** implements android.os.IInterface { *; }
-keep class app.deference.embyex.plugin.** implements android.os.Parcelable { *; }
