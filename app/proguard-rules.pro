# Keep AndroidX / Compose / Chess-SH1 entry points and ViewModel
-keep class com.voyagersquare.chess.MainActivity { *; }
-keep class com.voyagersquare.chess.viewmodel.ChessViewModel { *; }
-keep class com.voyagersquare.chess.viewmodel.OnlineViewModel { *; }
-keep class org.json.** { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application);
}

# Keep enum names used by SharedPreferences persistence (PreferencesManager)
-keepclassmembers enum com.voyagersquare.chess.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Suppress harmless warnings from Compose/Kotlin
-dontwarn androidx.compose.**
-dontwarn kotlin.**
