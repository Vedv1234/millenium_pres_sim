# Keep model classes used by Gson + Firestore reflection
-keep class com.millenium.presidentsim.domain.model.** { *; }
-keepclassmembers class * { @com.google.firebase.firestore.PropertyName *; }
