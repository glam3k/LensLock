package com.fadcam.utils;

import com.fadcam.Log;
import com.fadcam.FLog;
import android.app.ActivityManager;
import android.content.Context;
import androidx.annotation.NonNull;

import java.util.List;

/**
 * Utility methods for working with Android services.
 */
public final class ServiceUtils {

    private static final String TAG = "ServiceUtils";

    private ServiceUtils() {
    }

    /**
     * Checks whether the given service class is currently running in this app process.
     *
     * <p>Note: On modern Android versions, {@link ActivityManager#getRunningServices(int)}
     * is limited but still provides information about the caller's own services.</p>
     *
     * @param context Context
     * @param serviceClass Service class to check
     * @return true if running, false otherwise
     */
    @SuppressWarnings("deprecation") // getRunningServices only returns own-app services on API 26+, which is what we check
    public static boolean isServiceRunning(@NonNull Context context, @NonNull Class<?> serviceClass) {
        return isServiceRunning(context, serviceClass.getName());
    }

    /**
     * Same as {@link #isServiceRunning(Context, Class)} but for classes that only
     * exist in the full flavor (for example screen or mic recording services), so
     * shared code can check them without a compile-time reference.
     */
    @SuppressWarnings("deprecation")
    public static boolean isServiceRunning(@NonNull Context context, @NonNull String className) {
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (activityManager == null) {
                return false;
            }

            List<ActivityManager.RunningServiceInfo> services = activityManager.getRunningServices(Integer.MAX_VALUE);
            if (services == null) {
                return false;
            }

            for (ActivityManager.RunningServiceInfo service : services) {
                if (service != null && service.service != null && className.equals(service.service.getClassName())) {
                    return true;
                }
            }

            return false;
        } catch (SecurityException e) {
            FLog.w(TAG, "SecurityException checking running services", e);
            return false;
        } catch (Exception e) {
            FLog.w(TAG, "Failed checking running services", e);
            return false;
        }
    }
}
