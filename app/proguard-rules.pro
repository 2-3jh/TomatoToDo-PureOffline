# Compose, Room, DataStore, and OkHttp ship consumer ProGuard rules.
# Suppress warnings for optional JVM/Conscrypt/BouncyCastle classes referenced by OkHttp.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn okhttp3.internal.platform.**
-dontwarn java.lang.invoke.StringConcatFactory
