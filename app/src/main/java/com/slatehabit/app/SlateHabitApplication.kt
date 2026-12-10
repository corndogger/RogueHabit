package com.slatehabit.app

import android.app.Application
import com.slatehabit.app.worker.MidnightRolloverWorker

class SlateHabitApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MidnightRolloverWorker.scheduleNextMidnightWork(this)
    }
}
