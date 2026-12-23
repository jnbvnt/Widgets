package io.github.jnbvnt.stocks;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.PersistableBundle;

/** The background refresh: each 15 minutes at best (the Android minimum), or immediately on request. */
public final class RefreshJob extends JobService {
    private static final int REGULAR = 1, NOW = 2;

    static void plan(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js.getPendingJob(REGULAR) != null) return;
        js.schedule(new JobInfo.Builder(REGULAR, new ComponentName(c, RefreshJob.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15 * 60000L).setPersisted(true).build());
    }

    static void now(Context c, boolean news) {
        PersistableBundle extra = new PersistableBundle();
        extra.putBoolean("news", news);
        JobScheduler js = c.getSystemService(JobScheduler.class);
        JobInfo.Builder b = new JobInfo.Builder(NOW, new ComponentName(c, RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setExtras(extra);
        // Android limits expedited jobs. When the quota is used, schedule an ordinary job
        if (js.schedule(b.setExpedited(true).build()) != JobScheduler.RESULT_SUCCESS) js.schedule(b.setExpedited(false).build());
    }

    @Override public boolean onStartJob(JobParameters p) {
        Context app = getApplicationContext();
        boolean news = p.getExtras().getBoolean("news", false);
        new Thread(() -> {
            try { Refresher.run(app, news); } finally { jobFinished(p, false); }
        }).start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters p) { return false; }
}
