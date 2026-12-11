package kz.clockweather.widget;

import android.app.job.JobParameters;
import android.app.job.JobService;

/** Runs the weather refresh when JobScheduler fires. */
public class WeatherJobService extends JobService {

    @Override
    public boolean onStartJob(final JobParameters params) {
        new Thread(() -> {
            try {
                Refresher.refresh(getApplicationContext(), false);
            } finally {
                jobFinished(params, false);
            }
        }, "cw-refresh").start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
