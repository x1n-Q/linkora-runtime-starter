package dev.example.linkora.runtime.sample

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

/** User activation clears Android's post-install stopped state. */
class ProviderActivationActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "Sample runtime enabled for Linkora", Toast.LENGTH_LONG).show()
        finish()
    }
}

