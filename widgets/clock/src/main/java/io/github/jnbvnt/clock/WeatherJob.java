package io.github.jnbvnt.clock;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/** The background refresh of the weather: each 15 minutes at best, or immediately on request. The stocks module uses the job numbers 1 and 2. */
public final class WeatherJob extends JobService {
    private static final int REGULAR = 3, NOW = 4;

    static void plan(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js.getPendingJob(REGULAR) != null) return;
        js.schedule(new JobInfo.Builder(REGULAR, new ComponentName(c, WeatherJob.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15 * 60000L).setPersisted(true).build());
    }

    static void now(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        JobInfo.Builder b = new JobInfo.Builder(NOW, new ComponentName(c, WeatherJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        // Android limits expedited jobs. When the quota is used, schedule an ordinary job
        if (js.schedule(b.setExpedited(true).build()) != JobScheduler.RESULT_SUCCESS) js.schedule(b.setExpedited(false).build());
    }

    @Override public boolean onStartJob(JobParameters p) {
        Context app = getApplicationContext();
        new Thread(() -> { try { Weather.run(app); } finally { jobFinished(p, false); } }).start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters p) { return false; }
}
