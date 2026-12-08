// The images of the products of the catalog: Noto Emoji as PNG, one per distinct emoji, and the map from an emoji to its drawable.
// No code dependencies: :core:designsystem and the features get a drawable id and draw it themselves.
plugins {
    alias(libs.plugins.tavola.android.library)
}

android {
    namespace = "com.tavola.core.productimages"
}
