# ProGuard / R8 keep rules for MuteAid AAC
-keepattributes *Annotation*
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(android.app.Application);
}
