package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.TrioBoxDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = TrioBoxDatabase.getInstance(context).messageDao()
                val pending = dao.getPendingMessages(System.currentTimeMillis())
                for (msg in pending) {
                    FutureMessageScheduler.scheduleMessage(context, msg)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
