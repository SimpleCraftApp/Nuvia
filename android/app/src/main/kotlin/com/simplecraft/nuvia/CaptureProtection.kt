package com.simplecraft.nuvia

import android.app.Activity
import android.view.Window
import android.view.WindowManager.LayoutParams.FLAG_SECURE

/** Window-local capture requirements. All callers transition on the main thread. */
internal class CaptureProtection private constructor(
    private val activity: Activity,
    private val window: Window,
    private var inheritedRequirement: Boolean,
) {
    private val owners = mutableSetOf<Any>()
    private var hadSecureFlag = false

    fun require(owner: Any, protect: Boolean) {
        if (activity.window !== window || window.decorView.getTag(R.id.nuvia_capture_protection) !== this) return
        if (protect) {
            if (owners.isEmpty()) {
                hadSecureFlag = !inheritedRequirement && window.attributes.flags and FLAG_SECURE != 0
            }
            inheritedRequirement = false
            owners.add(owner)
            window.addFlags(FLAG_SECURE)
        } else if (owners.remove(owner) || inheritedRequirement) {
            inheritedRequirement = false
            if (owners.isNotEmpty() || hadSecureFlag) window.addFlags(FLAG_SECURE)
            else window.clearFlags(FLAG_SECURE)
        }
    }

    companion object {
        fun of(activity: Activity): CaptureProtection {
            val window = activity.window
            val decor = window.decorView
            val previous = decor.getTag(R.id.nuvia_capture_protection) as? CaptureProtection
            if (previous?.activity === activity && previous.window === window) return previous
            // Android may keep the decor across recreation. Old owners belong to the old Activity.
            val inherited = previous != null && (previous.inheritedRequirement ||
                (previous.owners.isNotEmpty() && !previous.hadSecureFlag))
            return CaptureProtection(activity, window, inherited).also {
                decor.setTag(R.id.nuvia_capture_protection, it)
            }
        }
    }
}
