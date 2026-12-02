package com.aiassistant.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;


public class PhoneBridge {
    private final Activity act;
    private final AudioManager am;
    private final CameraManager cm;
    private String camId = null;

    public PhoneBridge(Activity a) {
        act = a;
        am = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
        cm = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
    }

    @JavascriptInterface
    public String torch(boolean on) {
        try {
            if (camId == null) {
                for (String id : cm.getCameraIdList()) {
                    CameraCharacteristics c = cm.getCameraCharacteristics(id);
                    Boolean flash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                    if (Boolean.TRUE.equals(flash) && facing != null
                            && facing == CameraCharacteristics.LENS_FACING_BACK) {
                        camId = id;
                        break;
                    }
                }
            }
            if (camId == null) return "error: flash nahi mila";
            cm.setTorchMode(camId, on);
            return "ok";
        } catch (Exception e) {
            return "error: " + e.getMessage();
        }
    }

    @JavascriptInterface
    public String setVolume(int percent) {
        try {
            int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            am.setStreamVolume(AudioManager.STREAM_MUSIC,
                    Math.round(max * percent / 100f), AudioManager.FLAG_SHOW_UI);
            return "ok";
        } catch (Exception e) {
            return "error: " + e.getMessage();
        }
    }

    @JavascriptInterface
    public String adjustVolume(String dir) {
        try {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    "up".equals(dir) ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI);
            return "ok";
        } catch (Exception e) {
            return "error: " + e.getMessage();
        }
    }

    @JavascriptInterface
    public String setBrightness(final int percent) {
        act.runOnUiThread(new Runnable() {
            public void run() {
                WindowManager.LayoutParams lp = act.getWindow().getAttributes();
                lp.screenBrightness = Math.max(0.01f, Math.min(1f, percent / 100f));
                act.getWindow().setAttributes(lp);
            }
        });
        return "ok";
    }

    @JavascriptInterface
    public String keepAwake(final boolean on) {
        act.runOnUiThread(new Runnable() {
            public void run() {
                if (on) act.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else act.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        });
        return "ok";
    }

    @JavascriptInterface
    public String openPanel(String name) {
        try {
            Intent i;
            switch (name) {
                case "wifi":
                case "internet":
                    i = new Intent(Build.VERSION.SDK_INT >= 29
                            ? Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                            : Settings.ACTION_WIFI_SETTINGS);
                    break;
                case "volume":
                    i = new Intent(Build.VERSION.SDK_INT >= 29
                            ? Settings.Panel.ACTION_VOLUME
                            : Settings.ACTION_SOUND_SETTINGS);
                    break;
                case "nfc":
                    i = new Intent(Build.VERSION.SDK_INT >= 29
                            ? Settings.Panel.ACTION_NFC
                            : Settings.ACTION_NFC_SETTINGS);
                    break;
                case "bluetooth":
                    i = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);
                    break;
                case "airplane":
                    i = new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS);
                    break;
                case "hotspot":
                    i = new Intent(Settings.ACTION_WIRELESS_SETTINGS);
                    break;
                case "dnd":
                    i = new Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS);
                    break;
                default:
                    return "error: ye panel nahi pata";
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            act.startActivity(i);
            return "ok";
        } catch (Exception e) {
            return "error: " + e.getMessage();
        }
    }
}
