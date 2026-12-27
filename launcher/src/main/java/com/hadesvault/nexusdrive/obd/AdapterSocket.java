package com.hadesvault.nexusdrive.obd;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.os.Build;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.UUID;

import javax.net.SocketFactory;

/** The real line to the adapter: Bluetooth serial port to a paired device, or TCP inside the local network. */
final class AdapterSocket implements Connection {
    /** The Bluetooth number of the Serial Port Profile. */
    private static final UUID SERIAL_PORT = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private static final int TCP_CONNECT_MS = 8000;

    private final BluetoothSocket bluetooth;
    private final Socket tcp;
    private final InetSocketAddress target;

    private AdapterSocket(BluetoothSocket bluetooth, Socket tcp, InetSocketAddress target) {
        this.bluetooth = bluetooth;
        this.tcp = tcp;
        this.target = target;
    }

    /** Prepares the line without connecting yet, so that it can be closed while it connects. */
    static AdapterSocket to(Context context, AdapterAddress address) throws IOException {
        switch (address.kind) {
            case BLUETOOTH:
                return bluetooth(context, address);
            case WIFI:
                InetAddress ip = InetAddress.getByAddress(address.ip());
                return new AdapterSocket(null, tcpSocket(context, ip), new InetSocketAddress(ip, address.port));
            default:
                throw new SetupException(Phase.NO_ADAPTER);
        }
    }

    static boolean mayUseBluetooth(Context context) {
        return Build.VERSION.SDK_INT < 31 || context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static AdapterSocket bluetooth(Context context, AdapterAddress address) throws IOException {
        if (!mayUseBluetooth(context)) throw new SetupException(Phase.NO_PERMISSION);
        BluetoothManager manager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter radio = manager == null ? null : manager.getAdapter();
        try {
            if (radio == null || !radio.isEnabled()) throw new SetupException(Phase.BLUETOOTH_OFF);
            BluetoothDevice device = radio.getRemoteDevice(address.mac);
            if (device.getBondState() != BluetoothDevice.BOND_BONDED) throw new SetupException(Phase.NOT_PAIRED);
            return new AdapterSocket(device.createRfcommSocketToServiceRecord(SERIAL_PORT), null, null);
        } catch (SecurityException e) {
            throw new SetupException(Phase.NO_PERMISSION);
        }
    }

    /**
     * Adapters with an own Wi-Fi have no internet, so Android would send the connection out over mobile data.
     * Carriers and VPNs use the same private numbers, so the question could even be answered by a stranger. Therefore
     * the socket is always bound to a Wi-Fi or cable network that reaches the address directly. Without one there is
     * no socket and nothing is sent.
     */
    @SuppressWarnings("deprecation")
    private static Socket tcpSocket(Context context, InetAddress ip) throws IOException {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        SocketFactory way = null;
        if (cm != null) {
            for (Network network : cm.getAllNetworks()) {
                NetworkCapabilities can = cm.getNetworkCapabilities(network);
                if (can != null && AdapterAddress.localNetwork(can.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                        can.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
                        can.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                        can.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
                        && reaches(cm.getLinkProperties(network), ip)) {
                    way = network.getSocketFactory();
                    break;
                }
            }
        }
        if (way == null) throw new SetupException(Phase.NO_LOCAL_NETWORK);
        return way.createSocket();
    }

    private static boolean reaches(LinkProperties link, InetAddress ip) {
        if (link == null) return false;
        for (RouteInfo route : link.getRoutes()) {
            if (!route.isDefaultRoute() && route.matches(ip)) return true;
        }
        return false;
    }

    @Override
    public void connect() throws IOException {
        try {
            if (bluetooth != null) {
                bluetooth.connect();
            } else {
                tcp.connect(target, TCP_CONNECT_MS);
                tcp.setTcpNoDelay(true);
            }
        } catch (SecurityException e) {
            throw new SetupException(Phase.NO_PERMISSION);
        }
    }

    @Override
    public InputStream input() throws IOException {
        return bluetooth != null ? bluetooth.getInputStream() : tcp.getInputStream();
    }

    @Override
    public ObdGate gate() throws IOException {
        return new ObdGate(bluetooth != null ? bluetooth.getOutputStream() : tcp.getOutputStream());
    }

    @Override
    public void close() {
        try {
            if (bluetooth != null) bluetooth.close();
            else tcp.close();
        } catch (IOException | RuntimeException e) {
            // Nothing more can be done; the line is given up either way.
        }
    }
}
