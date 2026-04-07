package com.pasa.audioeffectstestapp;

import android.car.Car;
import android.car.media.CarAudioManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.util.Log;

public class CarAudioSyncManager {

    private static final String TAG = "CarAudioSyncManager";

    private Car car;
    private CarAudioManager carAudioManager;

    // Renamed interface: Ready to handle volume, and later balance/fade
    public interface AudioChangeListener {
        void onVolumeChangedFromOS(int zoneId, int newVolume);
        // void onBalanceChangedFromOS(int newBalance); // For future use
    }
    private AudioChangeListener uiListener;

    public void init(Context context, AudioChangeListener listener) {
        this.uiListener = listener;

        // Connect to the native AAOS Car Service
        car = Car.createCar(context);

        // Initialize the Audio Manager (Volume & Mute)
        carAudioManager = (CarAudioManager) car.getCarManager(Car.AUDIO_SERVICE);

        // carPropertyManager = (CarPropertyManager) car.getCarManager(Car.PROPERTY_SERVICE); // For future Balance/Fade

        if (carAudioManager != null) {
            Log.d(TAG, "Connected to CarAudioManager. Registering callbacks.");
            registerOsVolumeListener();
        } else {
            Log.e(TAG, "CarAudioManager is null! Ensure app is in priv-app with CAR_CONTROL_AUDIO_VOLUME permission.");
        }
    }


    public void setVolumeFromApp(int zoneId, int newVolume) {
        if (carAudioManager != null) {
            try {
                int groupId = carAudioManager.getVolumeGroupIdForUsage(zoneId, AudioAttributes.USAGE_MEDIA);
                // The '0' flag prevents the native Android drop-down UI from showing up over your app
                carAudioManager.setGroupVolume(zoneId, groupId, newVolume, 0);
            } catch (IllegalArgumentException e) {
                Log.e(TAG, "Failed to set volume. Zone " + zoneId + " might not exist in car_audio_configuration.xml", e);
            }
        }
    }

    private void registerOsVolumeListener() {
        carAudioManager.registerCarVolumeCallback(new CarAudioManager.CarVolumeCallback() {
            @Override
            public void onGroupVolumeChanged(int zoneId, int groupId, int flags) {
                if (carAudioManager != null && uiListener != null) {
                    try {
                        int expectedMediaGroupId = carAudioManager.getVolumeGroupIdForUsage(zoneId, AudioAttributes.USAGE_MEDIA);

                        // Only update the UI if the Media stream changed (ignore Nav/Voice command volume changes)
                        if (groupId == expectedMediaGroupId) {
                            int currentOsVolume = carAudioManager.getGroupVolume(zoneId, groupId);
                            uiListener.onVolumeChangedFromOS(zoneId, currentOsVolume);
                        }
                    } catch (IllegalArgumentException e) {
                        Log.w(TAG, "Ignored volume change for undocumented zone: " + zoneId);
                    }
                }
            }

            @Override
            public void onMasterMuteChanged(int zoneId, int flags) {
                // Handle master mute toggle here if needed later
            }
        });
    }

    public int getMaxVolume(int zoneId) {
        if (carAudioManager != null) {
            try {
                int groupId = carAudioManager.getVolumeGroupIdForUsage(zoneId, AudioAttributes.USAGE_MEDIA);
                return carAudioManager.getGroupMaxVolume(zoneId, groupId);
            } catch (IllegalArgumentException e) {
                Log.e(TAG, "Cannot get max volume for Zone: " + zoneId);
            }
        }
        return 100; // Fallback
    }

    public void disconnect() {
        if (car != null && car.isConnected()) {
            car.disconnect();
        }
    }
}