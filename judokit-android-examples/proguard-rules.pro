# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile

# Prevents crash when using Kotlin reflections on SDK 23
-keep class kotlin.Metadata { *; }

# Keep the Retrofit interface and all model classes in the data.paymentsession package
# with their original names.
-keep class com.judokit.android.examples.data.paymentsession.** { *; }

# Settings sub-screens are opened via app:fragment class names in preferences XML;
# R8 cannot see those references and would strip the fragments in release builds.
-keep class com.judokit.android.examples.feature.settings.pages.** extends androidx.preference.PreferenceFragmentCompat {
    public <init>();
}