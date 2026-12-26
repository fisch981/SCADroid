# Add project specific ProGuard rules here.
-keep class de.fisch981.scadroid.nativebridge.** { *; }

# Keep WebView JavaScript bridge methods
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class de.fisch981.scadroid.engine.OpenScadWasmEngine$JsBridge { *; }

# Keep Sora Editor components
-keep class io.github.rosemoe.sora.** { *; }
-dontwarn io.github.rosemoe.sora.**
