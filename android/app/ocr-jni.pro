# Tesseract's nativeClassInit resolves this callback by name, even without a notifier.
-keepclassmembers class com.googlecode.tesseract.android.TessBaseAPI {
    protected void onProgressValues(int, int, int, int, int, int, int, int, int);
}
