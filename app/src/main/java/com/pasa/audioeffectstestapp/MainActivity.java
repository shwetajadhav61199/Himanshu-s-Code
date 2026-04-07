package com.pasa.audioeffectstestapp;

import static com.pasa.audioeffectstestapp.AudioAppConstants.BALANCE_FADE_CENTER;
import static com.pasa.audioeffectstestapp.AudioAppConstants.BALANCE_FADE_SEEK_MAX;
import static com.pasa.audioeffectstestapp.AudioAppConstants.SVC_HIGH;
import static com.pasa.audioeffectstestapp.AudioAppConstants.SVC_LOW;
import static com.pasa.audioeffectstestapp.AudioAppConstants.SVC_MID;
import static com.pasa.audioeffectstestapp.AudioAppConstants.SVC_OFF;
import static com.pasa.audioeffectstestapp.AudioAppConstants.TAG_Main;
import static com.pasa.audioeffectstestapp.AudioAppConstants.TAG_VOLUME;
import static com.pasa.audioeffectstestapp.AudioAppConstants.TAG_ZONE;
import static com.pasa.audioeffectstestapp.AudioAppConstants.ZONE_DRIVER;
import static com.pasa.audioeffectstestapp.AudioAppConstants.ZONE_FRONT_PASS;
import static com.pasa.audioeffectstestapp.AudioAppConstants.ZONE_REAR_FOUR;
import static com.pasa.audioeffectstestapp.AudioAppConstants.ZONE_REAR_ONE;
import static com.pasa.audioeffectstestapp.AudioAppConstants.ZONE_REAR_THREE;
import static com.pasa.audioeffectstestapp.AudioAppConstants.ZONE_REAR_TWO;

import android.content.Intent;
import android.media.AudioManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.tabs.TabLayout;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements CarAudioSyncManager.AudioChangeListener {
    private AudioManager audioManager;
    private Button equalizer;
    private SwitchCompat switchDjx;
    private Button svcOffBtn;
    private Button svcLowBtn;
    private Button svcMidBtn;
    private Button svcHighBtn;
    private Button stereoBtn;
    private Button dolbyBtn;
    private SeekBar seekBarVolume;
    private TabLayout tabLayoutZone;

    private CarAudioSyncManager syncManager;

    private AudioPreferenceUtil audioPreferenceUtil;

    // Tracks current selected zone
    private static String currentZone = ZONE_DRIVER;
    private TextView tvVolumeZoneLabel;
    private TextView tvVolumeValue;
    private final Map<String, Integer> zoneVolumeMap = new HashMap<>();
    private SeekBar seekBarBalance;
    private SeekBar seekBarFade;

    private static boolean valueChangedApk = false;

    private TextView tvBalanceValue;
    private TextView tvFadeValue;

    private ScrollView layoutDriverOnlyFeatures;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audio_settings);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        switchDjx = findViewById(R.id.switchDjx);
        svcOffBtn = findViewById(R.id.btnSvcOff);
        svcLowBtn = findViewById(R.id.btnSvcLow);
        svcMidBtn = findViewById(R.id.btnSvcMedium);
        svcHighBtn = findViewById(R.id.btnSvcHigh);
        stereoBtn = findViewById(R.id.btnStereo);
        dolbyBtn = findViewById(R.id.btnDolby);
        seekBarVolume = findViewById(R.id.seekBarVolume);
        tabLayoutZone = findViewById(R.id.tabLayoutZone);
        tvVolumeZoneLabel = findViewById(R.id.tvVolumeZoneLabel);
        tvVolumeValue = findViewById(R.id.tvVolumeValue);
        seekBarBalance = findViewById(R.id.seekBarBalance);
        seekBarFade = findViewById(R.id.seekBarFade);
        tvBalanceValue = findViewById(R.id.tvBalanceValue);
        tvFadeValue = findViewById(R.id.tvFadeValue);
        equalizer = findViewById(R.id.btnEqualizer);
        layoutDriverOnlyFeatures = findViewById(R.id.layoutDriverOnlyFeatures);
        syncManager = new CarAudioSyncManager();
        syncManager.init(this, this);
        audioPreferenceUtil = new AudioPreferenceUtil(this);
        setupTabs();
        setupSwitches();
        setupVolumeSeekBar();
        setupBalanceSeekBar();
        setupFadeSeekBar();
        setupButtons();
        loadDefaultValues();
        updateZoneVisibility(currentZone);

        equalizer.setOnClickListener(v -> {
            Log.d(TAG_Main, "Opening Equalizer Activity");
            Intent intent = new Intent(MainActivity.this, EqualizerSettingsActivity.class);
            //Intent intent = new Intent(MainActivity.this, EqualizerActivity.class);
            MainActivity.this.startActivity(intent);
        });
    }

    private void setupFadeSeekBar() {
        if (seekBarFade == null) return;
        seekBarFade.setMax(BALANCE_FADE_SEEK_MAX);
        seekBarFade.setProgress(BALANCE_FADE_CENTER);
        if (tvFadeValue != null) tvFadeValue.setText(
                String.valueOf(BALANCE_FADE_CENTER));
        seekBarFade.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress,
                                          boolean fromUser) {
                // Update label live while dragging
                if (tvFadeValue != null) {
                    tvFadeValue.setText(String.valueOf(progress));
                }
                if (fromUser) {
                    try {
                        audioManager.setParameters("reg6=" + progress);
                    } catch (Exception e) {
                        Log.e(TAG_Main, "setupFadeSeekBar : FADE setParameters failed: "
                                + e.getMessage());
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { /* no-op */ }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                onFadeChanged(seekBar.getProgress());
            }
        });
    }

    // Fade: 0=full rear, 10=center, 20=full front
    private void onFadeChanged(int progress) {
        try {
            audioManager.setParameters("reg6=" + progress);
            audioPreferenceUtil.saveAudioIndexParameter(6, progress);
            Log.d(TAG_Main, "onFadeChanged : Fade → " + progress
                    + (progress < BALANCE_FADE_CENTER ? " (Rear)"
                    : progress > BALANCE_FADE_CENTER ? " (Front)"
                    : " (Center)"));
        } catch (Exception e) {
            Log.e(TAG_Main, "onFadeChanged : Failed to set Fade: " + e.getMessage());
        }
    }

    private void setupBalanceSeekBar() {
        if (seekBarBalance == null) return;
        seekBarBalance.setMax(BALANCE_FADE_SEEK_MAX);
        seekBarBalance.setProgress(BALANCE_FADE_CENTER);
        if (tvBalanceValue != null) tvBalanceValue.setText(
                String.valueOf(BALANCE_FADE_CENTER));
        seekBarBalance.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress,
                                          boolean fromUser) {
                // Update label live while dragging
                if (tvBalanceValue != null) {
                    tvBalanceValue.setText(String.valueOf(progress));
                }
                if (fromUser) {
                    try {
                        audioManager.setParameters("reg5=" + progress);
                    } catch (Exception e) {
                        Log.e(TAG_Main, "setupBalanceSeekBar : balance setParameters failed: "
                                + e.getMessage());
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { /* no-op */ }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                onBalanceChanged(seekBar.getProgress());
            }
        });
    }

    // Balance: 0=full left, 10=center, 20=full right
    private void onBalanceChanged(int progress) {
        try {
            audioManager.setParameters("reg5=" + progress);
            audioPreferenceUtil.saveAudioIndexParameter(5, progress);
            Log.d(TAG_Main, "onBalanceChanged : Balance → " + progress
                    + (progress < BALANCE_FADE_CENTER ? " (Left)"
                    : progress > BALANCE_FADE_CENTER ? " (Right)"
                    : " (Center)"));
        } catch (Exception e) {
            Log.e(TAG_Main, "onBalanceChanged : Failed to set balance: " + e.getMessage());
        }
    }

    @Override
    public void onVolumeChangedFromOS(int updatedZoneId, int newVolume) {
        runOnUiThread(() -> {
            // Only move the slider if the hardware knob turned for the seat we are currently looking at
            int currentVisibleZoneId = getZoneIdFromString(currentZone);
            int maxVol = syncManager.getMaxVolume(updatedZoneId);
            seekBarVolume.setMax(maxVol);
            switch (currentZone) {
                case ZONE_DRIVER:
                    try {
                        if(!valueChangedApk) {
                            int dspVol = mapCarVolumeToParam(newVolume);
                            audioManager.setParameters("reg2=" + dspVol);
                            audioManager.setParameters("reg7=" + dspVol);
                        } else {
                            valueChangedApk = false;
                        }
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_DRIVER : from os setParameters zone1=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_DRIVER : from os setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_FRONT_PASS:
                    try {
                        if(!valueChangedApk) {
                            int dspVol = mapZoneVolumeToParam(newVolume);
                            audioManager.setParameters("reg8=" + dspVol);
                        } else {
                            valueChangedApk = false;
                        }
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_FRONT_PASS : from os setParameters zone2=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_FRONT_PASS : from os setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_REAR_FOUR:
                    try {
                        if(!valueChangedApk) {
                            int dspVol = mapZoneVolumeToParam(newVolume);
                            audioManager.setParameters("reg12=" + dspVol);
                        } else {
                            valueChangedApk = false;
                        }
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_REAR_FOUR : from os setParameters zone3=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_REAR_FOUR : from os setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_REAR_THREE:
                    try {
                        if(!valueChangedApk) {
                            int dspVol = mapZoneVolumeToParam(newVolume);
                            audioManager.setParameters("reg11=" + dspVol);
                        } else {
                            valueChangedApk=false;
                        }
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_REAR_THREE : from os setParameters zone4=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_REAR_THREE : from os setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_REAR_TWO:
                    try {
                        if(!valueChangedApk) {
                            int dspVol = mapZoneVolumeToParam(newVolume);
                            audioManager.setParameters("reg10=" + dspVol);
                        } else {
                            valueChangedApk=false;
                        }
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_REAR_TWO : from os setParameters zone5=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_REAR_TWO : from os setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_REAR_ONE:
                    try {
                        if(!valueChangedApk) {
                            int dspVol = mapZoneVolumeToParam(newVolume);
                            audioManager.setParameters("reg9=" + dspVol);
                        } else {
                            valueChangedApk = false;
                        }
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_REAR_TWO : from os setParameters zone6=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_REAR_TWO :from os setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
            }
                seekBarVolume.setProgress(newVolume);
                tvVolumeValue.setText(String.valueOf(newVolume));
        });
    }

    private int getZoneIdFromString(String zoneString) {
        switch (zoneString) {
            case ZONE_DRIVER:      return 0; // Primary Zone
            case ZONE_FRONT_PASS:  return 1;
            case ZONE_REAR_ONE:    return 2;
            case ZONE_REAR_TWO:    return 3;
            case ZONE_REAR_THREE:  return 4;
            case ZONE_REAR_FOUR:   return 5;
            default:               return 0; // Fallback safely to primary zone
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        syncManager.disconnect();
    }


    private void setupTabs() {
        if (tabLayoutZone == null) return;
        tabLayoutZone.removeAllTabs();
        tabLayoutZone.addTab(tabLayoutZone.newTab().setText(ZONE_DRIVER));
        tabLayoutZone.addTab(tabLayoutZone.newTab().setText(ZONE_FRONT_PASS));
        tabLayoutZone.addTab(tabLayoutZone.newTab().setText(ZONE_REAR_ONE));
        tabLayoutZone.addTab(tabLayoutZone.newTab().setText(ZONE_REAR_TWO));
        tabLayoutZone.addTab(tabLayoutZone.newTab().setText(ZONE_REAR_THREE));
        tabLayoutZone.addTab(tabLayoutZone.newTab().setText(ZONE_REAR_FOUR));
        // Initialize default volume for each zone
        loadAllZoneVolumes();

        tabLayoutZone.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        currentZone = ZONE_DRIVER;
                        try {
                            //audioManager.setParameters("reg7=1");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabSelected : setParameters zone7=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 1:
                        currentZone = ZONE_FRONT_PASS;
                        try {
                        //    audioManager.setParameters("reg8=1");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabSelected : setParameters zone8=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 2:
                        currentZone = ZONE_REAR_ONE;
                        try {
                        //    audioManager.setParameters("reg9=1");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabSelected : setParameters zone9=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 3:
                        currentZone = ZONE_REAR_TWO;
                        try {
                        //    audioManager.setParameters("reg10=1");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabSelected : setParameters zone=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 4:
                        currentZone = ZONE_REAR_THREE;
                        try {
                          //  audioManager.setParameters("reg11=1");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabSelected : setParameters zone10=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 5:
                        currentZone = ZONE_REAR_FOUR;
                        try {
                            //audioManager.setParameters("reg12=1");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabSelected : setParameters zone12=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                }
                Log.d(TAG_ZONE, "onTabSelected : Zone selected: " + currentZone);
                onZoneChanged(currentZone);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        try {
                            //audioManager.setParameters("reg7=0");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabUnSelected : setParameters zone7=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabUnSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 1:

                        try {
                        //    audioManager.setParameters("reg8=0");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabUnSelected : setParameters zone8=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabUnSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 2:

                        try {
                    //        audioManager.setParameters("reg9=0");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabUnSelected : setParameters zone9=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabUnSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 3:
                        try {
                      //      audioManager.setParameters("reg10=0");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabUnSelected : setParameters zone=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabUnSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 4:
                        try {
                        //    audioManager.setParameters("reg11=0");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabUnSelected : setParameters zone10=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabUnSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                    case 5:
                        try {
                        //    audioManager.setParameters("reg12=0");
                            // Notify hardware of zone switch
                            Log.d(TAG_ZONE, " onTabUnSelected : setParameters zone12=" + currentZone);
                        } catch (Exception e) {
                            Log.d(TAG_ZONE, "onTabUnSelected : setParameters zone Failed due to " + e.getMessage());
                            throw new RuntimeException(e);
                        }
                        break;
                }
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { /* no-op */ }
        });
    }

    private void loadAllZoneVolumes() {
        Log.d(TAG_VOLUME, "─");
        Log.d(TAG_VOLUME, "loadAllZoneVolumes() — fetching per zone");
        String[] zones = {
                ZONE_DRIVER,
                ZONE_FRONT_PASS,
                ZONE_REAR_ONE,
                ZONE_REAR_TWO,
                ZONE_REAR_THREE,
                ZONE_REAR_FOUR
        };
        for (String zone : zones) {
            try {
                //Switch HAL to this zone temporarily to read its volume
                //String result = audioManager.getParameters("reg2");
                /*int volume = parseIntParam(result, "reg2", getDefaultVolumeForZone(zone));
                zoneVolumeMap.put(zone, volume);*/
               int volume = audioPreferenceUtil.hasAudioParameter(zone) ?
                        audioPreferenceUtil.getAudioParameter(zone):getDefaultVolumeForZone(zone);
                Log.d(TAG_VOLUME, "loadAllZoneVolumes :  zone=" + zone + " → volume=" + volume);
            } catch (Exception e) {
                // HAL read failed — use zone-specific default
                int fallback = getDefaultVolumeForZone(zone);
                Log.e(TAG_VOLUME, "loadAllZoneVolumes :  zone=" + zone + " → HAL failed, using default=" + fallback);
            }
        }
        // Restore HAL back to current active zone
        try {
            Log.d(TAG_VOLUME, "loadAllZoneVolumes :  HAL restored to currentZone=" + currentZone);
        } catch (Exception e) {
            Log.e(TAG_VOLUME, "loadAllZoneVolumes :  Failed to restore zone: " + e.getMessage());
        }
        // Apply current zone's loaded volume to seekbar
       /* int currentVolume = zoneVolumeMap.containsKey(currentZone)
                ? zoneVolumeMap.get(currentZone)
                : getDefaultVolumeForZone(currentZone);*/
        int currentVolume = audioPreferenceUtil.hasAudioParameter(currentZone) ?
                audioPreferenceUtil.getAudioParameter(currentZone):getDefaultVolumeForZone(currentZone);
        if (seekBarVolume != null) {
            seekBarVolume.setOnSeekBarChangeListener(null);
            seekBarVolume.setProgress(currentVolume);
            setupVolumeSeekBar();
        }
        if (tvVolumeValue != null) {
            tvVolumeValue.setText(String.valueOf(currentVolume));
        }
        Log.d(TAG_VOLUME, "loadAllZoneVolumes() complete");
        //Log.d(TAG_VOLUME, "loadAllZoneVolumes :  zoneVolumeMap=" + zoneVolumeMap);
        Log.d(TAG_VOLUME, "─");
    }

    private int getDefaultVolumeForZone(String zone) {
        // Customize these fallback values per zone as needed
        Log.d(TAG_VOLUME, "getDefaultVolumeForZone"+zone);
        switch (zone) {
            case ZONE_DRIVER:
                try {
                    audioManager.setParameters("reg2=20");
                    audioManager.setParameters("reg7=20");
                    audioPreferenceUtil.saveAudioParameter(zone, 20);
                } catch (Exception e) {
                    Log.d(TAG_ZONE, "DriverZone : setParameters zone Failed due to " + e.getMessage());
                    throw new RuntimeException(e);
                }
                return 20;
            case ZONE_FRONT_PASS:
                try {
                    audioManager.setParameters("reg8=18");
                    audioPreferenceUtil.saveAudioParameter(zone, 18);
                } catch (Exception e) {
                    Log.d(TAG_ZONE, "ZONE_FRONT_PASS : setParameters zone Failed due to " + e.getMessage());
                    throw new RuntimeException(e);
                }
                return 18;
            case ZONE_REAR_ONE:
                try {
                    audioManager.setParameters("reg9=15");
                    audioPreferenceUtil.saveAudioParameter(zone, 15);
                } catch (Exception e) {
                    Log.d(TAG_ZONE, "ZONE_REAR_ONE : setParameters zone Failed due to " + e.getMessage());
                    throw new RuntimeException(e);
                }
                return 15;
            case ZONE_REAR_TWO:
                try {
                    audioManager.setParameters("reg10=10");
                    audioPreferenceUtil.saveAudioParameter(zone, 10);
                } catch (Exception e) {
                    Log.d(TAG_ZONE, "ZONE_REAR_TWO : setParameters zone Failed due to " + e.getMessage());
                    throw new RuntimeException(e);
                }
                return 10;
            case ZONE_REAR_THREE:
                try {
                    audioManager.setParameters("reg11=25");
                    audioPreferenceUtil.saveAudioParameter(zone, 25);
                } catch (Exception e) {
                    Log.d(TAG_ZONE, "ZONE_REAR_THREE : setParameters zone Failed due to " + e.getMessage());
                    throw new RuntimeException(e);
                }
                return 25;
            case ZONE_REAR_FOUR:
                try {
                    audioManager.setParameters("reg12=30");
                    audioPreferenceUtil.saveAudioParameter(zone, 30);
                } catch (Exception e) {
                    Log.d(TAG_ZONE, "ZONE_REAR_FOUR : setParameters zone Failed due to " + e.getMessage());
                    throw new RuntimeException(e);
                }
                return 30;
            default:
                return 20;
        }
    }

    //Volume change when Zone changed
    private void onZoneChanged(String zone) {
        updateZoneVisibility(zone);
        // Update zone label above seekbar
        if (tvVolumeZoneLabel != null) {
            String label;
            switch (zone) {
                case ZONE_DRIVER:
                    label = ZONE_DRIVER;
                    break;
                case ZONE_FRONT_PASS:
                    label = ZONE_FRONT_PASS;
                    break;
                case ZONE_REAR_ONE:
                    label = ZONE_REAR_ONE;
                    break;
                case ZONE_REAR_TWO:
                    label = ZONE_REAR_TWO;
                    break;
                case ZONE_REAR_THREE:
                    label = ZONE_REAR_THREE;
                    break;
                case ZONE_REAR_FOUR:
                    label = ZONE_REAR_FOUR;
                    break;
                default:
                    label = ZONE_DRIVER;
                    break;
            }
            tvVolumeZoneLabel.setText(label);
        }
        // Restore this zone's saved volume on the seekbar
        //int savedVolume = zoneVolumeMap.getOrDefault(zone, 20);
        int savedVolume = audioPreferenceUtil.hasAudioParameter(zone) ?
                audioPreferenceUtil.getAudioParameter(zone):getDefaultVolumeForZone(zone);
        if (seekBarVolume != null) {
            seekBarVolume.setOnSeekBarChangeListener(null); // detach to avoid firing setParameters
            seekBarVolume.setProgress(savedVolume);
            setupVolumeSeekBar(); // re-attach listener
        }
        if (tvVolumeValue != null) {
            tvVolumeValue.setText(String.valueOf(savedVolume));
        }
        // Reload all settings for this zone from HAL
        loadDefaultValues();
    }

    /**
     * Controls visibility of driver-only audio features based on
     * the selected zone. Only the Driver zone shows all features.
     * All other zones (Front Passenger, Rear Left, Rear Right,
     * All Seats) show only Volume, Balance and Fade controls.
     *
     * @param zone Currently selected zone constant string
     */
    private void updateZoneVisibility(String zone) {
        if (layoutDriverOnlyFeatures == null) {
            Log.e(TAG_ZONE, "updateZoneVisibility : layoutDriverOnlyFeatures is NULL");
            return;
        }
        Log.d(TAG_ZONE, "updateZoneVisibility() called with zone='" + zone + "'");
        if (zone.equals(ZONE_DRIVER)) {
            layoutDriverOnlyFeatures.setVisibility(View.VISIBLE);
            Log.d(TAG_Main, "update zone visibility setparameter called");
        } else {
            layoutDriverOnlyFeatures.setVisibility(View.GONE);
        }
    }

    // Highlights the active SVC button, dims the rest
    private void updateSvcButtons(int activeLevel) {
        Button[] svcButtons = {svcOffBtn, svcLowBtn, svcMidBtn, svcHighBtn};
        int[] levels = {SVC_OFF, SVC_LOW, SVC_MID, SVC_HIGH};
        for (int i = 0; i < svcButtons.length; i++) {
            if (svcButtons[i] == null) continue;
            svcButtons[i].setSelected(levels[i] == activeLevel);
        }
    }

    private void loadDefaultValues() {
        //  Volume 
      /*  int savedVolume = zoneVolumeMap.containsKey(currentZone)
                ? zoneVolumeMap.get(currentZone)
                : getDefaultVolumeForZone(currentZone);*/
       int savedVolume = audioPreferenceUtil.hasAudioParameter(currentZone) ?
                audioPreferenceUtil.getAudioParameter(currentZone):getDefaultVolumeForZone(currentZone);
        if (seekBarVolume != null) {
            seekBarVolume.setOnSeekBarChangeListener(null);
            seekBarVolume.setProgress(savedVolume);
            setupVolumeSeekBar();
        }
        if (tvVolumeValue != null) {
            tvVolumeValue.setText(String.valueOf(savedVolume));
        }
        Log.d(TAG_VOLUME, "loadDefaultValues: restored volume=" + savedVolume
                + " for zone=" + currentZone);

        // Balance
        try {
            if (audioPreferenceUtil.hasIndexAudioParameter(5)) {
                int value = audioPreferenceUtil.getAudioIndexParameter(5);
                if (seekBarBalance != null) seekBarBalance.setProgress(value);
                if (tvBalanceValue != null) tvBalanceValue.setText(String.valueOf(value));
            } else {
                String result = audioManager.getParameters("reg5");
                int balance = parseIntParam(result, "reg5", BALANCE_FADE_CENTER);
                audioPreferenceUtil.saveAudioIndexParameter(5, balance);
                if (seekBarBalance != null) seekBarBalance.setProgress(balance);
                if (tvBalanceValue != null) tvBalanceValue.setText(String.valueOf(balance));
            }
        } catch (Exception e) {
            Log.e(TAG_Main, "loadDefaultValues : Failed to load balance: " + e.getMessage());
        }
        // Fade
        try {
            if (audioPreferenceUtil.hasIndexAudioParameter(6)) {
                int value = audioPreferenceUtil.getAudioIndexParameter(6);
                if (seekBarBalance != null) seekBarBalance.setProgress(value);
                if (tvBalanceValue != null) tvBalanceValue.setText(String.valueOf(value));
            } else {
                String result = audioManager.getParameters("reg6");
                int fade = parseIntParam(result, "reg6", BALANCE_FADE_CENTER);
                if (seekBarFade != null) seekBarFade.setProgress(fade);
                if (tvFadeValue != null) tvFadeValue.setText(String.valueOf(fade));
            }
        } catch (Exception e) {
            Log.e(TAG_Main, "loadDefaultValues : Failed to load fade: " + e.getMessage());
        }

        //  SVC
        try {
            String result = audioManager.getParameters("reg27");
            Log.d(TAG_Main, "loadDefaultValues : SVC getParameters reg27 : " + result);
            if(audioPreferenceUtil.hasIndexAudioParameter(27)) {
                int audioIndexParameter = audioPreferenceUtil.getAudioIndexParameter(27);
                audioPreferenceUtil.saveAudioIndexParameter(27, audioIndexParameter);
                updateSvcButtons(audioIndexParameter);
            } else {
                int svc = parseIntParam(result, "reg27", SVC_OFF);
                updateSvcButtons(svc);
            }
        } catch (Exception e) {
            Log.e(TAG_Main, "loadDefaultValues : Failed to load SVC: " + e.getMessage());
        }
        //  DJX ─
        try {
            String result = audioManager.getParameters("reg4");
            Log.d(TAG_Main, "loadDefaultValues : DJX getParameters reg4 : " + result);
            if (audioPreferenceUtil.hasIndexAudioParameter(4)) {
                int audioIndexParameter = audioPreferenceUtil.getAudioIndexParameter(4);
                if (switchDjx != null) switchDjx.setChecked(audioIndexParameter == 1);
                audioPreferenceUtil.saveAudioIndexParameter(4, audioIndexParameter);
            } else {
                int djx = parseIntParam(result, "reg4", 0);
                Log.d(TAG_Main, "value done "+djx);
                if (switchDjx != null) switchDjx.setChecked(djx == 1);
                audioPreferenceUtil.saveAudioIndexParameter(4, djx);
            }

        } catch (Exception e) {
            Log.e(TAG_Main, "loadDefaultValues : Failed to load DJX: " + e.getMessage());
        }
        //  Stereo / Dolby 
        try {
            String result = audioManager.getParameters("reg1");
            Log.d(TAG_Main, "loadDefaultValues : Stereo/Dolby getParameters reg1 : " + result);
            if (audioPreferenceUtil.hasIndexAudioParameter(1)) {
                int audioIndexParameter = audioPreferenceUtil.getAudioIndexParameter(1);
                updateOutputModeButtons(audioIndexParameter == 0 ? "stereo" : "dolby");
                audioPreferenceUtil.saveAudioIndexParameter(1, audioIndexParameter);
            } else {
                int stereo = parseIntParam(result, "reg1", 0);
                audioPreferenceUtil.saveAudioIndexParameter(1, 0);
                updateOutputModeButtons(stereo == 0 ? "stereo" : "dolby");
            }
        } catch (Exception e) {
            Log.e(TAG_Main, "loadDefaultValues : Failed to load output mode: " + e.getMessage());
        }
    }

    private int parseIntParam(String result, String key, int defaultValue) {
        Log.d(TAG_Main, " parseIntParam : result = " + result);
        if (result == null || result.trim().isEmpty()) {
            Log.w(TAG_Main, "getParameters(\"" + key + "\") returned empty — using default: " + defaultValue);
            return defaultValue;
        }
        try {
            String valueStr = result.trim();
            if (valueStr.contains("=")) {
                valueStr = valueStr.substring(valueStr.indexOf("=") + 1).trim();
            } else if (valueStr.contains(":")) {
                valueStr = valueStr.substring(valueStr.indexOf(":") + 1).trim();
            }
            Log.e(TAG_Main, "parseIntParam : Parsed result = \"" + valueStr + "\" for key " + key);

            return Integer.parseInt(valueStr);
        } catch (NumberFormatException e) {
            Log.e(TAG_Main, "parseIntParam : Failed to parse \"" + result + "\" for key " + key);
            return defaultValue;
        }
    }

    private void setupButtons() {
        //  SVC ─
        if (svcOffBtn != null) svcOffBtn.setOnClickListener(v -> {
            audioManager.setParameters("reg27=" + SVC_OFF);
            audioPreferenceUtil.saveAudioIndexParameter(27, SVC_OFF);
            Log.d(TAG_Main, "setupButtons : SVC setParameters reg27 : " + SVC_OFF);

            updateSvcButtons(SVC_OFF);
            Log.d(TAG_Main, "SVC → OFF");
        });
        if (svcLowBtn != null) svcLowBtn.setOnClickListener(v -> {
            audioManager.setParameters("reg27=" + SVC_LOW);
            audioPreferenceUtil.saveAudioIndexParameter(27, SVC_LOW);
            Log.d(TAG_Main, "setupButtons :  SVC setParameters reg27 : " + SVC_LOW);

            updateSvcButtons(SVC_LOW);
            Log.d(TAG_Main, "SVC → LOW");
        });
        if (svcMidBtn != null) svcMidBtn.setOnClickListener(v -> {
            audioManager.setParameters("reg27=" + SVC_MID);
            Log.d(TAG_Main, "setupButtons :  SVC setParameters reg27 : " + SVC_MID);
            audioPreferenceUtil.saveAudioIndexParameter(27, SVC_MID);
            updateSvcButtons(SVC_MID);
            Log.d(TAG_Main, "SVC → MID");
        });
        if (svcHighBtn != null) svcHighBtn.setOnClickListener(v -> {
            audioManager.setParameters("reg27=" + SVC_HIGH);
            Log.d(TAG_Main, "setupButtons : SVC setParameters reg27 : " + SVC_HIGH);
            audioPreferenceUtil.saveAudioIndexParameter(27, SVC_HIGH);
            updateSvcButtons(SVC_HIGH);
            Log.d(TAG_Main, "SVC → HIGH");
        });
        //  Stereo / Dolby 
        if (stereoBtn != null) stereoBtn.setOnClickListener(v -> {
            audioManager.setParameters("reg1=0");
            Log.d(TAG_Main, "setupButtons : Stereo setParameters reg1 : " + 0);

            //audioManager.setParameters("dolby=0");
            updateOutputModeButtons("stereo");
            audioPreferenceUtil.saveAudioIndexParameter(1, 0);
            Log.d(TAG_Main, "Output → STEREO");
        });
        if (dolbyBtn != null) dolbyBtn.setOnClickListener(v -> {
            audioManager.setParameters("reg1=1");
            Log.d(TAG_Main, "setupButtons : Dolby setParameters reg1 : " + 1);

            //audioManager.setParameters("dolby=1");
            updateOutputModeButtons("dolby");
            audioPreferenceUtil.saveAudioIndexParameter(1, 1);
            Log.d(TAG_Main, "Output → DOLBY");
        });
    }

    private void updateOutputModeButtons(String active) {
        if (stereoBtn != null) stereoBtn.setSelected(active.equals("stereo"));
        if (dolbyBtn != null) dolbyBtn.setSelected(active.equals("dolby"));
    }

    private void setupVolumeSeekBar() {
        if (seekBarVolume == null) return;
        int zoneId = getZoneIdFromString(currentZone);
        int maxVol = syncManager.getMaxVolume(zoneId);
        seekBarVolume.setMax(maxVol);
        Log.d(TAG_Main, "Max Volume " +maxVol);
        seekBarVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    // Update label live while dragging
                    if (tvVolumeValue != null) {
                        tvVolumeValue.setText(String.valueOf(progress));
                    }
                    //zoneVolumeMap.put(currentZone, progress);
                    //audioPreferenceUtil.saveAudioParameter(currentZone, progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { /* no-op */ }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                // Only sync to Android framework ONCE when user releases thumb
                onVolumeChanged(seekBar.getProgress());
            }
        });
    }

    private int mapCarVolumeToParam(int carVolume) {
        return Math.round((float)carVolume/66 * 39);
    }

    private int mapZoneVolumeToParam(int carVolume) {
        return Math.round((float)carVolume/30 * 39);
    }
    private void onVolumeChanged(int volume) {
        Log.d(TAG_VOLUME, "─");
        Log.d(TAG_VOLUME, "onVolumeChanged() called — user released seekbar");
        Log.d(TAG_VOLUME, "  volume      : " + volume);
        Log.d(TAG_VOLUME, "  currentZone : " + currentZone);
        audioPreferenceUtil.saveAudioParameter(currentZone, volume);
        if (tvVolumeValue != null) {
            tvVolumeValue.setText(String.valueOf(volume));
        }
        Log.d(TAG_VOLUME, "  → Calling syncToAndroidVolumeFramework(" + volume + ")");
        Log.d(TAG_VOLUME, "─");
        syncToAndroidVolumeFramework(volume);
    }

    private void syncToAndroidVolumeFramework(int halVolume) {
        Log.d(TAG_VOLUME, "─");
        Log.d(TAG_VOLUME, "syncToAndroidVolumeFramework() called");
        Log.d(TAG_VOLUME, "  halVolume       : " + halVolume);
        valueChangedApk = true;
        try {
            int zoneId = getZoneIdFromString(currentZone);
            syncManager.setVolumeFromApp(zoneId, halVolume);
        } catch (Exception e) {
            Log.e(TAG_VOLUME, "  Failed to sync Android volume: " + e.getMessage());
            //Log.e(TAG, "Failed to sync Android volume: " + e.getMessage());
        }
        switch (currentZone) {
            case ZONE_DRIVER:
                try {
                    int dspVol = mapCarVolumeToParam(halVolume);
                    audioManager.setParameters("reg2=" + dspVol);
                    audioManager.setParameters("reg7=" + dspVol);
                    // Notify hardware of zone switch
                    Log.d(TAG_ZONE, " ZONE_DRIVER : setParameters zone1=" + currentZone);
                } catch (Exception e) {
                    Log.d(TAG_ZONE, "ZONE_DRIVER : setParameters zone Failed due to " + e.getMessage());
                    throw new RuntimeException(e);
                }
                break;
                case ZONE_FRONT_PASS:
                    try {
                        int dspVol = mapZoneVolumeToParam(halVolume);
                        audioManager.setParameters("reg8=" + dspVol);
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_FRONT_PASS : setParameters zone2=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_FRONT_PASS : setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_REAR_FOUR:
                    try {
                        int dspVol = mapZoneVolumeToParam(halVolume);
                        audioManager.setParameters("reg12=" + dspVol);
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_REAR_FOUR : setParameters zone3=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_REAR_FOUR : setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_REAR_THREE:
                    try {
                        int dspVol = mapZoneVolumeToParam(halVolume);
                        audioManager.setParameters("reg11=" + dspVol);
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_REAR_THREE : setParameters zone4=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_REAR_THREE : setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_REAR_TWO:
                    try {
                        int dspVol = mapZoneVolumeToParam(halVolume);
                        audioManager.setParameters("reg10=" + dspVol);
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_REAR_TWO : setParameters zone5=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_REAR_TWO : setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
                case ZONE_REAR_ONE:
                    try {
                        int dspVol = mapZoneVolumeToParam(halVolume);
                        audioManager.setParameters("reg9=" + dspVol);
                        // Notify hardware of zone switch
                        Log.d(TAG_ZONE, " ZONE_REAR_TWO : setParameters zone6=" + currentZone);
                    } catch (Exception e) {
                        Log.d(TAG_ZONE, "ZONE_REAR_TWO : setParameters zone Failed due to " + e.getMessage());
                        throw new RuntimeException(e);
                    }
                    break;
            }
        }

    private void setupSwitches() {
        setupSwitch(switchDjx);
    }

    private void setupSwitch(SwitchCompat sw) {
        if (sw == null) return;
        sw.setOnCheckedChangeListener((buttonView, isChecked) ->
                onSwitchChanged(sw.getId(), isChecked));
    }

    private void onSwitchChanged(int switchId, boolean isChecked) {
        int state = isChecked ? 1 : 0;

        if (audioManager == null) {
            Log.e(TAG_Main, "onSwitchChanged : AudioManager is null — cannot apply EQ params");
            return;
        }
        try {
            if (switchId == R.id.switchDjx) {
                Log.d(TAG_Main, "onSwitchChanged : DJX → " + state);
                if(state==1) {
                    switchDjx.setChecked(true);
                    audioPreferenceUtil.saveAudioIndexParameter(4, 1);
                } else {
                    switchDjx.setChecked(false);
                    audioPreferenceUtil.saveAudioIndexParameter(4, 0);
                }
                audioManager.setParameters("reg4=" + state);

                Log.d(TAG_Main, "onSwitchChanged : DJX setParameters reg4 : " + state);

            }
            Log.d(TAG_Main, "onSwitchChanged : AudioManager.setParameters() → " + state);
        } catch (Exception e) {
            Log.e(TAG_Main, "onSwitchChanged : AudioManager.setParameters() failed: " + e.getMessage());
        }

    }
}
