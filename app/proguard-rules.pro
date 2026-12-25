# GameMale R8 / ProGuard rules

# Navigation 3 的路由是 @Serializable 的 seald interface；压缩/混淆后仍需保留类名和
# 生成的 serializer，避免恢复返回栈或深链路由时找不到序列化器。
-keep class com.gamemale.client.AppRoute { *; }
-keep class com.gamemale.client.AppRoute$* { *; }
-keepclassmembers class com.gamemale.client.AppRoute$* {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

# Jsoup 的部分可选 API 在 Android 上不存在，不因缺类警告中断 R8。
-dontwarn org.jsoup.**

# 保留以后可能新增的 WebView JS 桥方法。
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
