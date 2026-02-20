package com.example.wifidirectnfcunifiedapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.NetworkInfo;
import android.net.wifi.p2p.*;
import android.util.Log;

public class WiFiDirectReceiver extends BroadcastReceiver {

    private WifiP2pManager manager;
    private WifiP2pManager.Channel channel;
    private MainActivity activity;

    // 🔒 connection control
    private boolean isConnecting = false;
    private boolean isConnected = false;
    private String connectedDeviceAddress = null;

    public WiFiDirectReceiver(WifiP2pManager manager,
                              WifiP2pManager.Channel channel,
                              MainActivity activity) {
        this.manager = manager;
        this.channel = channel;
        this.activity = activity;
    }

    @Override
    public void onReceive(Context context, Intent intent) {

        String action = intent.getAction();

        // 1️⃣ State changed
        if (WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION.equals(action)) {
            Log.d("WIFI_DIRECT", "Wi-Fi Direct state changed");
        }

        // 2️⃣ Peers discovered
        else if (WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION.equals(action)) {

            // 🛑 already connected or trying → STOP
            if (isConnecting || isConnected) return;

            manager.requestPeers(channel, peers -> {

                if (peers.getDeviceList().isEmpty()) return;

                WifiP2pDevice device =
                        peers.getDeviceList().iterator().next();

                // 🛑 same device already handled
                if (connectedDeviceAddress != null &&
                        connectedDeviceAddress.equals(device.deviceAddress)) {
                    return;
                }

                WifiP2pConfig config = new WifiP2pConfig();
                config.deviceAddress = device.deviceAddress;

                isConnecting = true;
                connectedDeviceAddress = device.deviceAddress;

                Log.d("WIFI_DIRECT", "Connecting to: " + device.deviceName);

                manager.connect(channel, config,
                        new WifiP2pManager.ActionListener() {
                            @Override
                            public void onSuccess() {
                                Log.d("WIFI_DIRECT",
                                        "Connect request sent");
                            }

                            @Override
                            public void onFailure(int reason) {
                                Log.d("WIFI_DIRECT",
                                        "Connect failed: " + reason);
                                isConnecting = false;
                                connectedDeviceAddress = null;
                            }
                        });
            });
        }

        // 3️⃣ Connection status
        else if (WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION.equals(action)) {

            NetworkInfo networkInfo =
                    intent.getParcelableExtra(
                            WifiP2pManager.EXTRA_NETWORK_INFO);

            if (networkInfo != null && networkInfo.isConnected()) {

                isConnecting = false;
                isConnected = true;

                manager.requestConnectionInfo(channel, info -> {

                    if (info.groupFormed && info.isGroupOwner) {

                        Log.d("WIFI_DIRECT", "I am Group Owner");
                        activity.runOnUiThread(() ->
                                activity.txtStatus.setText("I am Group Owner"));

                        // ✅ server ONLY once
                        new ServerThread().start();

                    } else if (info.groupFormed) {

                        Log.d("WIFI_DIRECT", "I am Client");
                        activity.runOnUiThread(() ->
                                activity.txtStatus.setText("I am Client"));
                    }
                });

                // 🔥 MOST IMPORTANT (loop killer for Samsung)
//                manager.removeGroup(channel, null);

            } else {
                Log.d("WIFI_DIRECT", "Disconnected");
                isConnected = false;
                isConnecting = false;
                connectedDeviceAddress = null;
            }
        }
    }
}
