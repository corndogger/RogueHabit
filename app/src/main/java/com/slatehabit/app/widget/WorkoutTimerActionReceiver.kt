package com.slatehabit.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WorkoutTimerActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_ADD_15S -> WorkoutSessionCommandBus.dispatch(RestTimerCommand.ADD_15_SECONDS)
            ACTION_SKIP_REST -> WorkoutSessionCommandBus.dispatch(RestTimerCommand.SKIP_REST)
        }
    }

    companion object {
        const val ACTION_ADD_15S = "com.slatehabit.app.action.ADD_15S"
        const val ACTION_SKIP_REST = "com.slatehabit.app.action.SKIP_REST"
    }
}
