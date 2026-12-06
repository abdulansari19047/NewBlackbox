package top.niunaijun.blackboxa.view.main

import android.os.Bundle
import android.text.InputType
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.afollestad.materialdialogs.MaterialDialog
import com.afollestad.materialdialogs.input.input
import kotlinx.coroutines.launch
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackboxa.R
import top.niunaijun.blackboxa.util.AppLockUtil
import top.niunaijun.blackboxa.util.toast


class ShortcutActivity:AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pkg = intent.getStringExtra("pkg")
        val userID = intent.getIntExtra("userId",0)

        // A locked clone must ask for its PIN even when opened from a
        // home-screen shortcut, otherwise the lock could be bypassed.
        if (pkg != null && AppLockUtil.isLocked(userID, pkg)) {
            MaterialDialog(this).show {
                title(R.string.app_lock_unlock_title)
                input(hintRes = R.string.app_lock_enter_pin, inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD) { _, input ->
                    if (AppLockUtil.checkPin(userID, pkg, input.toString())) {
                        launchClone(pkg, userID)
                    } else {
                        toast(R.string.app_lock_wrong_pin)
                        finish()
                    }
                }
                positiveButton(R.string.done)
                negativeButton(R.string.cancel) { finish() }
                cancelable(false)
                cancelOnTouchOutside(false)
            }
            return
        }
        launchClone(pkg, userID)
    }

    private fun launchClone(pkg: String?, userID: Int) {
        lifecycleScope.launch {
            BlackBoxCore.get().launchApk(pkg,userID)
            finish()
        }
    }
}
