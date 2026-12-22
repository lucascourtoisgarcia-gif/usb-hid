package fr.local.keyboardhid;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHidDevice;
import android.bluetooth.BluetoothHidDeviceAppQosSettings;
import android.bluetooth.BluetoothHidDeviceAppSdpSettings;
import android.bluetooth.BluetoothProfile;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

public class MainActivity extends Activity {
    private static final int REQ_BT = 41;
    private static final byte[] REPORT_DESC = new byte[] {
        (byte)0x05,(byte)0x01, (byte)0x09,(byte)0x06, (byte)0xA1,(byte)0x01,
        (byte)0x05,(byte)0x07, (byte)0x19,(byte)0xE0, (byte)0x29,(byte)0xE7,
        (byte)0x15,(byte)0x00, (byte)0x25,(byte)0x01, (byte)0x75,(byte)0x01,
        (byte)0x95,(byte)0x08, (byte)0x81,(byte)0x02, (byte)0x95,(byte)0x01,
        (byte)0x75,(byte)0x08, (byte)0x81,(byte)0x01, (byte)0x95,(byte)0x05,
        (byte)0x75,(byte)0x01, (byte)0x05,(byte)0x08, (byte)0x19,(byte)0x01,
        (byte)0x29,(byte)0x05, (byte)0x91,(byte)0x02, (byte)0x95,(byte)0x01,
        (byte)0x75,(byte)0x03, (byte)0x91,(byte)0x01, (byte)0x95,(byte)0x06,
        (byte)0x75,(byte)0x08, (byte)0x15,(byte)0x00, (byte)0x25,(byte)0x65,
        (byte)0x05,(byte)0x07, (byte)0x19,(byte)0x00, (byte)0x29,(byte)0x65,
        (byte)0x81,(byte)0x00, (byte)0xC0
    };

    private BluetoothAdapter adapter;
    private BluetoothHidDevice hid;
    private BluetoothDevice selectedDevice;
    private boolean appRegistered = false, running = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int delayMs = 1000, count = 0;
    private TextView status, counter;
    private Spinner devices;
    private EditText delayInput;
    private Button start, stop, refresh;
    private final List<BluetoothDevice> paired = new ArrayList<>();

    private final Runnable loop = new Runnable() {
        @Override public void run() {
            if (!running || hid == null || selectedDevice == null) return;
            try {
                // Ctrl+V (modifier bit 0 = left Ctrl, usage 0x19 = V)
                hid.sendReport(selectedDevice, 0, new byte[]{0x01,0x00,0x19,0,0,0,0,0});
                handler.postDelayed(() -> {
                    if (!running) return;
                    try { hid.sendReport(selectedDevice, 0, new byte[]{0,0,0,0,0,0,0,0}); } catch (Exception ignored) {}
                    handler.postDelayed(() -> {
                        if (!running) return;
                        try { hid.sendReport(selectedDevice, 0, new byte[]{0,0,0,0,0,0,0x28,0}); } catch (Exception ignored) {}
                        handler.postDelayed(() -> {
                            if (!running) return;
                            try { hid.sendReport(selectedDevice, 0, new byte[]{0,0,0,0,0,0,0,0}); } catch (Exception ignored) {}
                            count++;
                            counter.setText("RÉPÉTITIONS : " + count);
                            handler.postDelayed(this, delayMs);
                        }, 90);
                    }, 90);
                }, 90);
            } catch (Exception e) {
                stopLoop();
                status.setText("Erreur d'envoi HID");
            }
        }
    };

    private final BluetoothProfile.ServiceListener profileListener = new BluetoothProfile.ServiceListener() {
        @Override public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (profile != BluetoothProfile.HID_DEVICE) return;
            hid = (BluetoothHidDevice) proxy;
            registerHid();
        }
        @Override public void onServiceDisconnected(int profile) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hid = null; appRegistered = false; stopLoop();
                status.setText("Bluetooth HID déconnecté");
            }
        }
    };

    private final BluetoothHidDevice.Callback hidCallback = new BluetoothHidDevice.Callback() {
        @Override public void onAppStatusChanged(BluetoothDevice pluggedDevice, boolean registered) {
            appRegistered = registered;
            status.setText(registered ? "Clavier HID prêt — connecte le PC" : "Enregistrement HID indisponible");
            refreshDevices();
        }
        @Override public void onConnectionStateChanged(BluetoothDevice device, int state) {
            if (state == BluetoothProfile.STATE_CONNECTED) {
                selectedDevice = device;
                status.setText("Connecté : " + device.getName());
            } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                stopLoop();
                status.setText("PC déconnecté");
            }
        }
    };

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        buildUi();
        adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) { status.setText("Bluetooth non disponible"); return; }
        if (Build.VERSION.SDK_INT >= 31 &&
            (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED ||
             checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED)) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE}, REQ_BT);
        } else initBluetooth();
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(34, 48, 34, 28);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setBackgroundColor(Color.rgb(10,14,24));
        setContentView(page);

        TextView title = new TextView(this);
        title.setText("KEYBOARD // HID");
        title.setTextColor(Color.rgb(54,245,218));
        title.setTextSize(27); title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("LOCAL INPUT TESTER");
        subtitle.setTextColor(Color.LTGRAY); subtitle.setTextSize(12);
        subtitle.setPadding(0,8,0,32); page.addView(subtitle);

        status = label("Initialisation Bluetooth…"); page.addView(status);
        refresh = button("ACTUALISER LES PC"); page.addView(refresh);
        refresh.setOnClickListener(v -> refreshDevices());

        TextView deviceLabel = label("APPAREIL BLUETOOTH ASSOCIÉ"); page.addView(deviceLabel);
        devices = new Spinner(this); page.addView(devices);
        devices.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (pos >= 0 && pos < paired.size()) selectedDevice = paired.get(pos);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });

        TextView delayLabel = label("DÉLAI ENTRE LES CYCLES (ms)"); page.addView(delayLabel);
        delayInput = new EditText(this);
        delayInput.setSingleLine(true); delayInput.setText("1000");
        delayInput.setTextColor(Color.WHITE); delayInput.setHintTextColor(Color.GRAY);
        delayInput.setInputType(2); delayInput.setBackgroundColor(Color.rgb(29,38,53));
        delayInput.setPadding(18,12,18,12); page.addView(delayInput);

        counter = label("RÉPÉTITIONS : 0"); counter.setPadding(0,28,0,24); page.addView(counter);
        start = button("▶  START"); start.setBackgroundColor(Color.rgb(0,115,100)); page.addView(start);
        stop = button("■  STOP"); stop.setBackgroundColor(Color.rgb(135,38,58)); stop.setEnabled(false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,-2); sp.topMargin=14; page.addView(stop, sp);

        TextView hint = new TextView(this);
        hint.setText("Le PC doit être associé en Bluetooth. Utilise uniquement dans ton environnement de test local.");
        hint.setTextColor(Color.GRAY); hint.setTextSize(11); hint.setPadding(0,26,0,0); page.addView(hint);

        start.setOnClickListener(v -> startLoop());
        stop.setOnClickListener(v -> stopLoop());
    }

    private TextView label(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextColor(Color.rgb(205,220,232));
        t.setTextSize(14); t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD); t.setPadding(0,18,0,10); return t;
    }
    private Button button(String s) {
        Button b = new Button(this); b.setText(s); b.setTextColor(Color.WHITE);
        b.setTextSize(16); b.setAllCaps(false); return b;
    }

    private void initBluetooth() {
        if (!adapter.isEnabled()) { status.setText("Active le Bluetooth du téléphone"); return; }
        Executor executor = command -> runOnUiThread(command);
        adapter.getProfileProxy(this, profileListener, BluetoothProfile.HID_DEVICE);
        refreshDevices();
    }

    private void registerHid() {
        if (hid == null) return;
        BluetoothHidDeviceAppSdpSettings sdp = new BluetoothHidDeviceAppSdpSettings(
            "Local Keyboard", "Clavier de test HID", "OpenAI", (byte)0xC0, REPORT_DESC);
        try { hid.registerApp(sdp, null, null, command -> runOnUiThread(command), hidCallback); }
        catch (Exception e) { status.setText("Ce téléphone refuse le mode HID"); }
    }

    private void refreshDevices() {
        if (adapter == null || Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return;
        paired.clear();
        try { paired.addAll(adapter.getBondedDevices()); } catch (SecurityException ignored) {}
        List<String> names = new ArrayList<>();
        for (BluetoothDevice d : paired) names.add((d.getName() == null ? "Appareil Bluetooth" : d.getName()) + " — " + d.getAddress());
        if (names.isEmpty()) names.add("Associe d'abord ton PC dans les paramètres Bluetooth");
        devices.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        if (!paired.isEmpty()) selectedDevice = paired.get(0);
    }

    private void startLoop() {
        if (!appRegistered || hid == null) { status.setText("Clavier HID pas encore prêt"); return; }
        if (selectedDevice == null) { status.setText("Associe et sélectionne ton PC"); return; }
        try { delayMs = Math.max(250, Integer.parseInt(delayInput.getText().toString())); }
        catch (Exception e) { delayMs = 1000; delayInput.setText("1000"); }
        running = true; count = 0; counter.setText("RÉPÉTITIONS : 0");
        start.setEnabled(false); stop.setEnabled(true); status.setText("BOUCLE ACTIVE");
        handler.post(loop);
    }
    private void stopLoop() {
        running = false; handler.removeCallbacksAndMessages(null);
        start.setEnabled(true); stop.setEnabled(false);
        if (status != null && appRegistered) status.setText("Arrêté");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_BT) {
            boolean ok = true; for (int r : results) if (r != PackageManager.PERMISSION_GRANTED) ok = false;
            if (ok) initBluetooth(); else status.setText("Permissions Bluetooth nécessaires");
        }
    }
    @Override protected void onDestroy() {
        stopLoop();
        if (adapter != null && hid != null) {
            try { hid.unregisterApp(); adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }
}
