package com.hyperlicham.app;

import android.app.job.JobParameters;
import android.app.job.JobService;

public class ReminderJobService extends JobService {
    @Override public boolean onStartJob(JobParameters p){
        new Thread(()->{
            try {ReminderScheduler.reschedule(getApplicationContext());}
            finally {jobFinished(p,false);}
        },"hyper-alarms").start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p){return true;}
}
