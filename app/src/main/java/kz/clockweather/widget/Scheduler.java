package kz.clockweather.widget;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;

/** Background refresh: every 15 minutes (the shortest period Android allows), surviving reboots. */
final class Scheduler {

    static final int JOB_PERIODIC = 1;
    static final int JOB_ONCE = 2;
    private static final long PERIOD_MS = 15 * 60_000L;

    private Scheduler() {}

    static boolean scheduled(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        return js != null && js.getPendingJob(JOB_PERIODIC) != null;
    }

    static void ensure(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null || js.getPendingJob(JOB_PERIODIC) != null) return;
        js.schedule(new JobInfo.Builder(JOB_PERIODIC, new ComponentName(c, WeatherJobService.class))
                .setPeriodic(PERIOD_MS)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build());
    }

    /** One extra refresh soon, for when the cache is found stale. */
    static void kick(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js == null || js.getPendingJob(JOB_ONCE) != null) return;
        js.schedule(new JobInfo.Builder(JOB_ONCE, new ComponentName(c, WeatherJobService.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setMinimumLatency(1_000L)
                .setOverrideDeadline(60_000L)
                .build());
    }

    static void cancel(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js != null) js.cancelAll();
    }
}
