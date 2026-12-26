package org.milk13.joint.android

import android.app.Application

class JointApp : Application() {

    val session: JointSession by lazy {
        JointSession(applicationContext)
    }

    override fun onTerminate() {
        session.shutdown()
        super.onTerminate()
    }
}
