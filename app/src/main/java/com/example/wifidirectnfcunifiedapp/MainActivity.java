package com.example.wifidirectnfcunifiedapp;

import android.app.PendingIntent;
import android.content.*;
import android.net.wifi.p2p.*;
import android.nfc.*;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Parcelable;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.annotation.NonNull;



import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    // Wi-Fi Direct
    WifiP2pManager manager;
    WifiP2pManager.Channel channel;
    BroadcastReceiver receiver;
    IntentFilter intentFilter;

    // NFC
    NfcAdapter nfcAdapter;
    PendingIntent pendingIntent;

    TextView txtStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtStatus = findViewById(R.id.txtStatus);

        checkNearbyPermission();
        initWifiDirect();
        initNFC();

        findViewById(R.id.btnDiscover).setOnClickListener(v -> discoverPeers());
        findViewById(R.id.btnSendData).setOnClickListener(v ->
                new ClientThread("Hello via Wi-Fi Direct").start());

        findViewById(R.id.btnBeam).setOnClickListener(v ->
                Toast.makeText(this, "Bring devices close for Beam", Toast.LENGTH_SHORT).show());

        // 🔥 TEMP: start server to receive data
        new ServerThread().start();
    }

    private static final int NEARBY_PERMISSION_CODE = 101;

    private void checkNearbyPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { // Android 12+
            if (checkSelfPermission(android.Manifest.permission.NEARBY_WIFI_DEVICES)
                    != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{android.Manifest.permission.NEARBY_WIFI_DEVICES},
                        NEARBY_PERMISSION_CODE
                );
            }
        }
    }

    // 1️⃣ Initialize Wi-Fi Direct
    private void initWifiDirect() {
        manager = (WifiP2pManager) getSystemService(Context.WIFI_P2P_SERVICE);
        channel = manager.initialize(this, getMainLooper(), null);

        receiver = new WiFiDirectReceiver(manager, channel, this);

        intentFilter = new IntentFilter();
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION);
        intentFilter.addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION);
    }

    // 3️⃣ Discover Peers
    private void discoverPeers() {
        Log.d("WIFI_DIRECT", "Discover button clicked");

        manager.discoverPeers(channel, new WifiP2pManager.ActionListener() {
            @Override
            public void onSuccess() {
                Log.d("WIFI_DIRECT", "discoverPeers(): SUCCESS");
                txtStatus.setText("Peer discovery started");
            }

            @Override
            public void onFailure(int reason) {
                Log.d("WIFI_DIRECT", "discoverPeers(): FAILED reason=" + reason);
                txtStatus.setText("Discovery failed: " + reason);
            }
        });
    }


    // NFC Init (6 + 7)
    private void initNFC() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);

        if (nfcAdapter == null) {
            Toast.makeText(this, "NFC not supported on this device",
                    Toast.LENGTH_LONG).show();
            return;
        }

        pendingIntent = PendingIntent.getActivity(
                this, 0,
                new Intent(this, getClass()).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_MUTABLE
        );
    }


    @Override
    public void onRequestPermissionsResult(
            int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == NEARBY_PERMISSION_CODE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                Toast.makeText(this,
                        "Nearby Devices permission granted",
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this,
                        "Nearby Devices permission required for Wi-Fi Direct",
                        Toast.LENGTH_LONG).show();
            }
        }
    }


    // 11️⃣ Receive NFC

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        if (NfcAdapter.ACTION_NDEF_DISCOVERED.equals(intent.getAction())) {

            Parcelable[] rawMsgs =
                    intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES);

            if (rawMsgs != null && rawMsgs.length > 0) {
                NdefMessage msg = (NdefMessage) rawMsgs[0];
                String text =
                        new String(msg.getRecords()[0].getPayload());

                txtStatus.setText("NFC Received: " + text);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(receiver, intentFilter);

        if (nfcAdapter != null) {
            nfcAdapter.enableForegroundDispatch(
                    this, pendingIntent, null, null);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterReceiver(receiver);

        if (nfcAdapter != null) {
            nfcAdapter.disableForegroundDispatch(this);
        }
    }}

