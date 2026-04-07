package com.pasa.audioeffectstestapp;

import static com.pasa.audioeffectstestapp.AudioAppConstants.DB_MAX;
import static com.pasa.audioeffectstestapp.AudioAppConstants.DB_MIN;
import static com.pasa.audioeffectstestapp.AudioAppConstants.TAG_EQ;
import static com.pasa.audioeffectstestapp.AudioAppConstants.eqRegStartIndex;

import android.annotation.SuppressLint;
import android.media.AudioManager;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * EqualizerActivity.java
 * Automotive 10-band EQ Settings screen.
 */
public class EqualizerSettingsActivity extends AppCompatActivity {

    private static final int[] INITIAL_DB = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    private AudioManager audioManager;
    private LinearLayout layoutEqBands;
    private final List<EqBandView> bandViews = new ArrayList<>();
    private List<EqBand>     bands;
    AudioPreferenceUtil audioPreferenceUtil;

    @SuppressLint("NotifyDataSetChanged")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_equalizer_settings);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (!bindViews()) return;
        setupEqBands();
        audioPreferenceUtil = new AudioPreferenceUtil(this);
        //setupRecyclerView();
        layoutEqBands.post(this::loadDefaultValues);
    }

    private void loadDefaultValues() {
        try {
            List<Integer> allDb = new ArrayList<>();
            for (int i = 0; i < INITIAL_DB.length; i++) {
                if(audioPreferenceUtil.hasIndexAudioParameter(eqRegStartIndex + i)) {
                    int value = audioPreferenceUtil.getAudioIndexParameter(eqRegStartIndex + i);
                    allDb.add(value);
                } else {
                    allDb.add(INITIAL_DB[i]);
                    audioPreferenceUtil.saveAudioIndexParameter(eqRegStartIndex + i, INITIAL_DB[i]);
                    Log.d(TAG_EQ, "loadDefaultValues : loading default values (getParameter null/empty)");
                }
            }

                /*String result = audioManager.getParameters("reg" +(eqRegStartIndex) + i);
                Log.d(TAG_EQ, "loadDefaultValues : FETCH AHAL_AudioExtension_QTI result → " + result);
                if (result != null && !result.trim().isEmpty()) {
                    allDb.add(parseDbFromResult(result));
                } else {
                    allDb.add(INITIAL_DB[i]);
                    Log.d(TAG_EQ, "loadDefaultValues : loading default values (getParameter null/empty)");
                }*/
            //adapter.updateAllBands(allDb);
            for (int i = 0; i < allDb.size() && i < bandViews.size(); i++) {
                int db       = allDb.get(i);
                int progress = dbToProgress(db);
                bands.get(i).setDBValue(db);
                bandViews.get(i).setProgress(progress);
            }
            Log.d(TAG_EQ, "loadDefaultValues : EQ defaults loaded: " + allDb);
        } catch (Exception e) {
            Log.e(TAG_EQ, "loadDefaultValues : Failed to load EQ defaults EXCEPTION : " + e.getMessage());
        }
    }


    /**
     * Convert dB value (-10..+10) to SeekBar progress (0..200)
     */
    // Formula: progress = ((db + 10) / 20.0) * 27
    public static int dbToProgress(int db) {
        if (db <= 0) {
            // dB -10..0 → HAL 0..14
            return Math.round(((db + 10) / 10.0f) * 14);
        } else {
            // dB 0..+10 → HAL 14..27
            return Math.round(14 + (db / 10.0f) * 13);
        }
    }

    private boolean bindViews() {
        try{
            layoutEqBands = findViewById(R.id.layoutEqBands);
            return true;
        }catch (Exception e){
            return false;
        }
    }

    private void setupEqBands() {
        bands = buildBandList();
        layoutEqBands.removeAllViews();
        bandViews.clear();
        for (int i = 0; i < bands.size(); i++) {
            final int   index = i;
            final EqBand band = bands.get(i);
            // Inflate item layout
            View bandItem = getLayoutInflater().inflate(
                    R.layout.item_eq_band, layoutEqBands, false);
            // Set equal weight so all 10 bands divide width evenly
            LinearLayout.LayoutParams params =
                    (LinearLayout.LayoutParams) bandItem.getLayoutParams();
            params.weight = 1f;
            params.width  = 0;
            bandItem.setLayoutParams(params);
            // Get view references from inflated layout
            TextView   tvDbValue   = bandItem.findViewById(R.id.tvDbValue);
            EqBandView bandView    = bandItem.findViewById(R.id.eqBandView);
            // Set initial values
            int initialProgress = dbToProgress(band.getDBValue());
            tvDbValue.setText(String.valueOf(initialProgress));
            bandView.setProgress(initialProgress);
            // Attach listener
            bandView.setOnProgressChangedListener(
                    new EqBandView.OnProgressChangedListener() {
                        @Override
                        public void onProgressChanged(EqBandView view,
                                                      int progress,
                                                      boolean fromUser) {
                            tvDbValue.setText(String.valueOf(progress));
                            int db = progressToDb(progress);
                            bands.get(index).setDBValue(db);
                            if (fromUser) {
                                onBandValueChanged(index, progress);
                            }
                        }
                        @Override
                        public void onStartTrackingTouch(EqBandView view) { }
                        @Override
                        public void onStopTrackingTouch(EqBandView view) {
                            onBandValueChanged(index, view.getProgress());
                        }
                    });
            layoutEqBands.addView(bandItem);
            bandViews.add(bandView);
        }
    }
    /**
     * Convert SeekBar progress (0..27) to dB value (-10..+10)
     */
    public static int progressToDb(int progress) {
        if (progress <= 14) {
            // HAL 0..14 --> dB -10..0
            return Math.round((progress / 14.0f) * 10) - 10;
        } else {
            // HAL 14..27 --> dB 0..+10
            return Math.round(((progress - 14) / 13.0f) * 10);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp
                * getResources().getDisplayMetrics().density);
    }

    private List<EqBand> buildBandList() {
        List<EqBand> bands = new ArrayList<>();
        for (int j : INITIAL_DB) {
            bands.add(new EqBand(j));
        }
        return bands;
    }

    private void onBandValueChanged(int updatedBandIndex, int updatedDbValue) {
        String param = "reg" + (updatedBandIndex + eqRegStartIndex) + "=" + (updatedDbValue);
        Log.d(TAG_EQ, "onBandValueChanged : band[" + (updatedBandIndex + eqRegStartIndex) + "]="
                + updatedDbValue + "dB | sending: " + param);
        audioPreferenceUtil.saveAudioIndexParameter(updatedBandIndex, updatedDbValue);
        applyEqToAudioManager(param);
    }

    // Sends the parameter string to AudioManager.
    private void applyEqToAudioManager(String params) {
        if (audioManager == null) {
            Log.e(TAG_EQ, "applyEqToAudioManager : AudioManager is null — cannot apply EQ params");
            return;
        }
        try {
            audioManager.setParameters(params);
            Log.d(TAG_EQ, "applyEqToAudioManager : AudioManager.setParameters() → " + params);
            String[] query = params.split("=");
            String result = audioManager.getParameters(query[0]);
            Log.d(TAG_EQ, "applyEqToAudioManager : FETCH AHAL_AudioExtension_QTI result → " + query[0] + "\"" + result);
        } catch (Exception e) {
            Log.e(TAG_EQ, "applyEqToAudioManager : AudioManager.setParameters() failed EXCEPTION : " + e.getMessage());
        }
    }

    private int parseDbFromResult(String result) {
        if (result == null || result.trim().isEmpty()) {
            Log.w(TAG_EQ, "parseDbFromResult : FETCH AHAL_AudioExtension_QTI getParameters returned null/empty");
            return 0;
        }
        Log.d(TAG_EQ, "parseDbFromResult : FETCH AHAL_AudioExtension_QTI getParameters raw result → \"" + result + "\"");
        try {
            String valueStr = result.trim();
            // Format: "reg0=5" or "reg0=500"
            if (valueStr.contains("=")) {
                valueStr = valueStr.substring(valueStr.indexOf("=") + 1).trim();
            }
            // Format: "reg0:-3"
            else if (valueStr.contains(":")) {
                valueStr = valueStr.substring(valueStr.indexOf(":") + 1).trim();
            }
            // else: plain value "5" or "500" — use as-is
            int rawValue = Integer.parseInt(valueStr);
            // If value is in millibels (abs value > 100), convert to dB
            // e.g. 500 millibels → 5 dB,  -300 millibels → -3 dB
            int dbValue;
            if (Math.abs(rawValue) > 100) {
                dbValue = rawValue / 100;
                Log.d(TAG_EQ, "parseDbFromResult : FETCH AHAL_AudioExtension_QTI Milli-bel value " + rawValue + " converted to " + dbValue + " dB");
            } else {
                dbValue = rawValue;
                Log.d(TAG_EQ, "parseDbFromResult : FETCH AHAL_AudioExtension_QTI Parsed dB value: " + dbValue);
            }
            // Clamp to valid EQ range
            return Math.max(DB_MIN, Math.min(DB_MAX, dbValue));
        } catch (NumberFormatException e) {
            Log.e(TAG_EQ, "parseDbFromResult : FETCH AHAL_AudioExtension_QTI Failed to parse getParameters result \"" + result + "\"EXCEPTION : " + e.getMessage());
            return 0;
        }
    }
}
