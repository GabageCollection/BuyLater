package com.buylater.core.notification

import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkerWiringTest {
    @Test fun hiltCanConstructBothWorkersInTheRealApplication() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = WorkManager.getInstance(context)
        val requests = listOf(OneTimeWorkRequestBuilder<ReminderWorker>().addTag("worker_wiring_test").build(),
            OneTimeWorkRequestBuilder<RefreshProductStatusWorker>().addTag("worker_wiring_test").build())
        try {
            manager.enqueue(requests).result.get()
            requests.forEach { request ->
                val deadline = System.currentTimeMillis() + 15_000
                var state = manager.getWorkInfoById(request.id).get()!!.state
                while (!state.isFinished && System.currentTimeMillis() < deadline) {
                    Thread.sleep(100)
                    state = manager.getWorkInfoById(request.id).get()!!.state
                }
                assertEquals(WorkInfo.State.SUCCEEDED, state)
            }
        } finally {
            manager.cancelAllWorkByTag("worker_wiring_test").result.get()
        }
    }
}
